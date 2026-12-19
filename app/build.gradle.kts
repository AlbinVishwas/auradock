import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.sentry)
    alias(libs.plugins.google.services)
}

// Release signing details live in keystore.properties (gitignored, never committed). Without it the release build is
// still produced, just unsigned, so anyone cloning the repo can build.
val keystoreProperties = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

// Sentry settings live OUTSIDE the repo, in ~/.auradock-signing/sentry.properties (dsn, auth.token, org, project). Nothing from that file is ever
// committed. Without it the build still succeeds, with crash reporting off and no mapping upload. The auth token is used only by the Gradle plugin
// to upload the R8 mapping; it is never put into the app.
val sentryProperties = Properties().apply {
    val file = File(System.getProperty("user.home"), ".auradock-signing/sentry.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val sentryDsn: String = sentryProperties.getProperty("dsn", "").trim()
val sentryAuthToken: String = sentryProperties.getProperty("auth.token", "").trim()
val sentryOrg: String = sentryProperties.getProperty("org", "").trim()
val sentryProject: String = sentryProperties.getProperty("project", "").trim()
// PostHog settings also live OUTSIDE the repo, in ~/.auradock-signing/posthog.properties: `key` or `api.key` (project API key), `host` (for example
// https://eu.i.posthog.com) and optionally `dev.key` (a separate "dev" project used only by debug builds that turn analytics on). Without the file the
// build succeeds with analytics off. The key is a public ingest key, like Sentry's DSN, so it is compiled into the app.
val posthogProperties = Properties().apply {
    val file = File(System.getProperty("user.home"), ".auradock-signing/posthog.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val posthogKey: String = (posthogProperties.getProperty("key") ?: posthogProperties.getProperty("api.key") ?: "").trim()
val posthogHost: String = posthogProperties.getProperty("host", "https://us.i.posthog.com").trim()
val posthogDevKey: String = posthogProperties.getProperty("dev.key", "").trim()
val sentryCanUpload = sentryAuthToken.isNotEmpty() && sentryOrg.isNotEmpty() && sentryProject.isNotEmpty()

// A release build with a missing key would ship with crash reports or analytics silently off, so say so loudly. Debug builds (and CI, which builds
// debug only and has no key files) stay quiet. The warning never fails the build.
gradle.taskGraph.whenReady {
    val releaseBuild = allTasks.any { it.project == project && Regex("^(assemble|bundle|package)\\w*Release$").matches(it.name) }
    if (releaseBuild) {
        val missing = buildList {
            if (sentryDsn.isEmpty()) add("Sentry DSN (`dsn` in ~/.auradock-signing/sentry.properties): crash reports will be OFF")
            if (posthogKey.isEmpty()) add("PostHog key (`key` or `api.key` in ~/.auradock-signing/posthog.properties): analytics will be OFF")
        }
        missing.forEach { logger.warn("WARNING: this release build has no $it") }
    }
}

android {
    namespace  = "com.auradock"
    compileSdk = 36

    defaultConfig {
        applicationId          = "com.auradock"
        minSdk                 = 26
        targetSdk              = 36
        versionCode            = 27
        versionName            = "0.5.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // The DSN is a public identifier (it ships in every app that uses Sentry). It is empty when sentry.properties is missing: then Sentry stays off.
        buildConfigField("String", "SENTRY_DSN", "\"$sentryDsn\"")
        buildConfigField("String", "POSTHOG_KEY", "\"$posthogKey\"")
        buildConfigField("String", "POSTHOG_HOST", "\"$posthogHost\"")
        buildConfigField("String", "POSTHOG_DEV_KEY", "\"$posthogDevKey\"")

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        if (keystoreProperties.containsKey("storeFile")) {
            create("release") {
                storeFile = file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfigs.findByName("release")?.let { signingConfig = it }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        // The release build as users get it (R8, not debuggable), for timing it on the emulator: signed with the debug key so it installs over
        // a debug build, and with no Sentry or PostHog keys so test runs send nothing. Never shipped.
        create("perf") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
            buildConfigField("String", "SENTRY_DSN", "\"\"")
            buildConfigField("String", "POSTHOG_KEY", "\"\"")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }


    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
        unitTests.isIncludeAndroidResources = true // Robolectric tests can read the app's resources and manifest
    }

    // The perf build is the release build for timing: it uses the release source set too (App Check with Play Integrity).
    sourceSets.getByName("perf").java.directories.add("src/release/java")
    sourceSets.getByName("perf").kotlin.directories.add("src/release/java")

    // The exported Room schemas are test assets, so MigrationTestHelper can open a database as an older version.
    sourceSets.getByName("test").assets.srcDir("$projectDir/schemas")
}

// The Sentry Gradle plugin: uploads the R8 mapping on release builds (so crash stack traces are readable) and does nothing in debug builds.
sentry {
    org.set(sentryOrg)
    projectName.set(sentryProject)
    if (sentryAuthToken.isNotEmpty()) authToken.set(sentryAuthToken)
    includeProguardMapping.set(sentryCanUpload)
    autoUploadProguardMapping.set(sentryCanUpload)
    uploadNativeSymbols.set(false)
    includeNativeSources.set(false)
    includeSourceContext.set(false)
    // No automatic instrumentation of the app's own code: the dock's traces are written by hand (see monitoring/), so nothing else is recorded.
    tracingInstrumentation { enabled.set(false) }
    autoInstallation { enabled.set(false) }
    ignoredBuildTypes.set(setOf("debug", "perf"))
    telemetry.set(false)
}

// Room writes the database schemas here (one JSON per version). They are committed, and migration tests read them (see docs/engineering/TESTING.md).
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.core.ktx)
    implementation(libs.core.splashscreen)
    implementation(libs.sentry.android)
    implementation(libs.posthog.android)

    // Firebase AI Logic (Gemini Developer API) for Ben, with App Check so only this app can call it. No other Firebase product: no analytics.
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.ai)
    // "Hey Ben" (off by default): open-source keyword spotting on the phone (Vosk, Apache 2.0). The speech model itself is downloaded once when it is turned on.
    implementation(libs.vosk.android)
    implementation("${libs.jna.get()}@aar")
    implementation(libs.kotlinx.serialization.json) // Gemini's function-call arguments arrive as JSON elements
    implementation(libs.firebase.appcheck.playintegrity)
    debugImplementation(libs.firebase.appcheck.debug)

    implementation(libs.lifecycle.process)
    implementation(libs.appcompat)

    // Compose
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.icons.extended)
    implementation(libs.activity.compose)
    debugImplementation(libs.compose.ui.tooling)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    // Room (tasks)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // Coroutines
    implementation(libs.coroutines.android)
    implementation(libs.gson)

    // Lifecycle
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.runtime)

    // Testing
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.room.testing)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.junit)
    testImplementation(libs.mockito.kotlin)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.compose.ui.test.junit4)    // gesture routing on the dock (DockGestureTest), under Robolectric
    debugImplementation(libs.compose.ui.test.manifest) // the empty activity those tests host the dock in
}
