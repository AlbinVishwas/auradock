# 03 Demand test: "Coming soon" cards

Paths are under `app/src/main/java/com/auradock/` unless they start with `app/` or `docs/`. Read [00-overview.md](00-overview.md) first.

## 1. Goal and what done looks like
- [ ] The Templates gallery (Dashboard -> Templates) has two more cards after the last real template: **GitHub** ("Your contribution year") and
      **Claude usage** ("Your token year"), each with an outlined "Coming soon" badge (`Badge("Coming soon")`, `ui/components/Controls.kt:185`).
- [ ] Same card size and shape as the others (`AuraDockGallery.cardWidth` x `cardHeight`, `AuraDockRadii.templateCard`), flat, same border rule.
- [ ] A tap shows "Coming soon. Thanks, we've noted your interest." and sends `template_interest` with `template` = `github` or `claude_usage`, on every tap.
- [ ] They cannot be applied as the dock, never appear in onboarding's "Pick your dock", are not `DockTemplate` values, and nothing stored can point at them.
- [ ] The event passes `AnalyticsScrubber` (allow-listed, with tests), honours "Share usage analytics" (it goes through `Analytics.capture`, which PostHog's
      `optOut` silences), and is documented in `docs/privacy/ANALYTICS.md` and `AnalyticsEvents`.
- [ ] `template_changed` still accepts only real templates.

## 2. How it works today
- `ui/screens/TemplateGalleryScreen.kt:67` `TemplateGalleryUiState(selected, dockState, templates = DockTemplate.available)`; `:95` pager over `templates`;
  `:154-159` name, badge ("In use" with check / "Default"), description; `:188-189` facts card; `:192-199` `PrimaryPill("Use this dock")` -> `onApply(shown)`;
  `:258` `TemplateCard` draws a scaled `DockContent`.
- Gallery route: `ui/routes/Routes.kt:127-155` (`rememberGalleryState`, `TemplateGalleryRoute`). Onboarding uses the same screen with a `footer`
  (`ui/onboarding/OnboardingScreen.kt:130-139`) and its own `state.gallery`.
- Events: `analytics/AnalyticsEvents.kt` (constants), `analytics/AnalyticsScrubber.kt` (`CODES` per key `:30`, `EVENT_PROPERTIES` `:48`, `clean` `:82`,
  `fromLocalEvent` `:95`), `analytics/EventLog.kt:21` `log(name, detail)` (local row + `Analytics.capture`). `StandbyViewModel` already has `events: EventLog`
  (`ui/viewmodel/StandbyViewModel.kt:74`), used e.g. by `setTemplate` (`:591-594`).
- `CODES` is per property key, not per event: adding `github` to `CODES["template"]` would also let `template_changed` carry it, and it breaks
  `AnalyticsScrubberTest.the template and widget codes are exactly the app's enums` (`:115-118`).
- There is no toast/snackbar pattern; the nearest transient UI is the fading `UndoFocusPill` (`dock/UndoFocusPill.kt`), which item 02 deletes.
- `Analytics.kt` and the new `SentCounter.kt` are being changed by another engineer; do not edit them.

## 3. Files to touch

### New `ui/screens/ComingSoon.kt`
```kotlin
/** Templates that do not exist yet, shown at the end of the gallery to measure interest. Not DockTemplate values: nothing can select or store them. */
enum class ComingSoonTemplate(val code: String, val title: String, val description: String) {
    GITHUB("github", "GitHub", "Your contribution year"),
    CLAUDE_USAGE("claude_usage", "Claude usage", "Your token year")
}
/** One page of the gallery's pager. */
sealed interface GalleryPage {
    data class Real(val template: DockTemplate) : GalleryPage
    data class Soon(val card: ComingSoonTemplate) : GalleryPage
}
fun galleryPages(templates: List<DockTemplate>, comingSoon: List<ComingSoonTemplate>): List<GalleryPage> // templates first, then comingSoon
```

### `ui/screens/TemplateGalleryScreen.kt` (`XScreen`, layout only)
- `TemplateGalleryUiState`: add `comingSoon: List<ComingSoonTemplate> = emptyList()` and `interestMessage: Boolean = false`. The default keeps onboarding
  unchanged (its `state.gallery` never sets them).
- New parameter `onInterest: (ComingSoonTemplate) -> Unit = {}`.
- Pager over `galleryPages(state.templates, if (walkthrough) emptyList() else state.comingSoon)`; `initialPage` still from `templates.indexOf(selected)`.
  `shown` becomes a `GalleryPage`; Bold palette dots and World cities rows check `(shown as? Real)?.template`.
- `ComingSoonCard(card, current, onClick)`: the same `Box(size(cardWidth, cardHeight)).clip(templateCard).background(Background).border(...)` as `TemplateCard`
  (`:258-266`), content: `card.title` centred, `AuraDockTypography.Section`, `OnSurfaceVariant` (see Q1); `clickable(role = Role.Button) { onClick() }`.
- Below the carousel for a `Soon` page: `Text(card.title, TemplateName)` + `Badge("Coming soon")`, then `card.description` in `Secondary`/`OnSurfaceVariant`.
  When `state.interestMessage` is true, the description line is replaced by "Coming soon. Thanks, we've noted your interest." (same style), entering with
  `BlurIn` (Q2). The facts card is hidden for `Soon` pages; `PagerDots` count covers all pages.
- "Use this dock" on a `Soon` page: see Q3 (recommended: same pill, calls `onInterest(card)` instead of `onApply`).
- Haptic on tap: the existing `haptic.performHapticFeedback(LongPress)` pattern is for applying; use none for interest.

### `ui/routes/Routes.kt`
`rememberGalleryState` adds `comingSoon = ComingSoonTemplate.entries` and `interestMessage = viewModel.interestMessage.collectAsState().value`;
`TemplateGalleryRoute` passes `onInterest = viewModel::templateInterest`. Onboarding is not touched.

### `ui/viewmodel/StandbyViewModel.kt`
```kotlin
private val _interestMessage = MutableStateFlow(false)
/** True for a few seconds after a tap on a Coming soon card: the gallery shows its thank-you line. */
val interestMessage: StateFlow<Boolean> = _interestMessage.asStateFlow()
private var interestJob: Job? = null
fun templateInterest(card: ComingSoonTemplate) {
    events.log(AnalyticsEvents.TEMPLATE_INTEREST, card.code)   // every tap, no de-duplication
    _interestMessage.value = true
    interestJob?.cancel()
    interestJob = viewModelScope.launch { delay(AuraDockMotion.InterestMessage.toLong()); _interestMessage.value = false }
}
```
Leaving the gallery resets it: `_interestMessage.value = false` when the gallery is left (call from `TemplateGalleryRoute`'s `DisposableEffect` `onDispose`).

### `ui/theme/Motion.kt`
```kotlin
/** How long the gallery's "Coming soon. Thanks, we've noted your interest." line stays: three seconds. */
const val InterestMessage = 3000
```

### `analytics/AnalyticsEvents.kt`
`const val TEMPLATE_INTEREST = "template_interest"` and a KDoc table row `| template_interest | template: github, claude_usage |`.

### `analytics/AnalyticsScrubber.kt`
- Per-event code override, so `template_changed` keeps its tight list:
  ```kotlin
  /** Codes that only one event may carry under a key (they replace [CODES] for that event and key). */
  val EVENT_CODES: Map<String, Map<String, Set<String>>> = mapOf(
      AnalyticsEvents.TEMPLATE_INTEREST to mapOf("template" to setOf("github", "claude_usage"))
  )
  ```
- `EVENT_PROPERTIES += AnalyticsEvents.TEMPLATE_INTEREST to setOf("template")`.
- `clean`: for each property, `val override = EVENT_CODES[event]?.get(key)`; allowed if `override != null` -> `value is String && value in override`,
  else `isAllowedValue(key, value)` as now. `isAllowedValue` keeps its signature.
- `fromLocalEvent`: `AnalyticsEvents.TEMPLATE_INTEREST -> mapOf("template" to detail?.lowercase())`.
- The string codes must equal `ComingSoonTemplate.entries.map { it.code }` (pinned by a test, not by a reference from `analytics` to `ui`).

### `docs/privacy/ANALYTICS.md`
Events table row: `| template_interest | template: github, claude_usage | a tap on a "Coming soon" card in Templates (every tap) |`; add a dashboard item:
"Demand test (Trends, bar): `template_interest` broken down by `template`, unique users and total."

### `ui/screens/GalleryPreviews.kt`
Add `GalleryComingSoon` (pager on the GitHub page) and `GalleryInterestMessage` (`interestMessage = true`). Keep `GalleryFull` and `GalleryEmpty`.
Gallery has no permission-missing state; none to add.

## 4. Who writes what
All **Sonnet**. No dock gestures, burn-in, dream or focus/DND code.
- **Sonnet part A:** scrubber, events, tests, `docs/privacy/ANALYTICS.md`.
- **Sonnet part B:** `ComingSoon.kt`, gallery screen, route, ViewModel, Motion token, previews.
A then B, one commit for item 03 (the same engineer may do both).

## 5. Edge cases
- **Rapid taps:** each tap logs one event (by design) and restarts the 3 s message timer.
- **Swiping to a Coming soon page and back:** the message is not tied to a page; it clears on its timer. Recommended: also clear it when the page changes
  (`LaunchedEffect(pagerState.currentPage)` calling a new `onPageChanged` is overkill; acceptable to let it run out).
- **Stored template:** cannot be a Coming soon card (they never reach `setTemplate`; `parseDockTemplate` unchanged).
- **World flag off:** `DockTemplate.available` drops World; Coming soon cards still follow the last real template.
- **Analytics off** (no key, debug build without `analytics_on`, or switch off): `Analytics.capture` still records into `Analytics.sent` and logs
  `event template_interest [template]` (names only); nothing is sent. The local `app_event` row is written as for every event (no content).
- **Onboarding:** `footer != null` -> no Coming soon pages, "N of M" counts real templates only (`:162` uses `templates.size`, unchanged).
- **Rotation:** the gallery is portrait-only; the ViewModel keeps the message state.
- **API 26 to 36:** nothing API-specific; `BlurIn` has no blur below 31.

## 6. Tests
`app/src/test/java/com/auradock/analytics/AnalyticsScrubberTest.kt`, add:
- `template_interest passes with github and claude_usage`
- `template_interest rejects a real template name and free text`
- `template_changed still rejects github and claude_usage`
- `the interest codes are exactly the Coming soon cards` (`ComingSoonTemplate.entries.map { it.code }.toSet()` vs `EVENT_CODES`)
- extend `the local log maps to the same names with codes and buckets` with `TEMPLATE_INTEREST, "github"` -> `template = github`.
`app/src/test/java/com/auradock/analytics/AnalyticsPrivacyTest.kt`, extend `what is queued for the listed events has the expected shape` with a
`template_interest` capture. The existing loops over `EVENT_PROPERTIES` pick up the new event automatically; the assertion at `:52`
(`value in CODES.getValue(key)`) is only reached for accepted values, which random text never is, so it still holds (verify).
New JVM `app/src/test/java/com/auradock/ui/screens/GalleryPagesTest.kt`:
- `coming soon cards follow the last real template`
- `the walkthrough gets no coming soon pages` (call with `emptyList()` as the screen does)
- `coming soon cards are not dock templates` (`ComingSoonTemplate` names not in `DockTemplate` names)
Existing `the template and widget codes are exactly the app's enums` and `every event the app logs is allowed` stay unchanged and must pass.

## 7. What must not change
`DockTemplate`, `parseDockTemplate`, `template_changed`, onboarding's "Pick your dock", the real cards' look and order, the Bold palette dots, World cities row,
`Analytics.kt`, `SentCounter.kt`, the opt-out behaviour.

## 8. Evidence to bring back
- Test summary with the new names.
- Screenshots: the gallery on the GitHub card, on the Claude usage card, and right after a tap (message showing); onboarding's "Pick your dock" on its last page
  (no Coming soon card).
- Debug build with `adb -s emulator-5554 shell am broadcast -a com.auradock.TEST_MEDIA --es cmd analytics_on -n com.auradock/com.auradock.debug.TestMediaReceiver`
  and a restart: `adb -s emulator-5554 logcat -s Analytics` shows `event template_interest [template]` once per tap.
- With "Share usage analytics" off: the same tap logs the line but PostHog's queue does not grow (state how checked, for example the PostHog dev project's live events).

## 9. Open questions (with recommendations)
- **Q1. What the card shows.** Real cards are dock renders; there is nothing to render for these. *Recommendation:* the title centred in `Section`
  (Mona Sans Bold 22) in `OnSurfaceVariant` on the black card, nothing else; the badge and description are under the carousel like every card.
- **Q2. Transient message.** The app has no toast or snackbar. *Recommendation:* the in-screen line described above (replaces the description for 3 s,
  `BlurIn` to enter), timer in the ViewModel; no Android `Toast` (unstyled, outside the design system).
- **Q3. "Use this dock" on a Coming soon page.** The brief says "a tap" without saying where. *Recommendation:* both a tap on the card and the pill send
  the event and show the message; the pill keeps its label (a tap on it is the strongest signal of intent). Alternative: hide the pill (layout jumps).
- **Q4. Property name.** The brief fixes `template`; because `CODES` is per key, this spec adds `EVENT_CODES`. Alternative: a new key `interest`, simpler,
  but contradicts the brief. *Recommendation:* keep `template` with `EVENT_CODES`.
