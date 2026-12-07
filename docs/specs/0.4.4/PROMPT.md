AuraDock 0.4.4. Work in phases, in order. After each phase, update docs/specs/0.4.4/PROGRESS.md (what's done, with proof) so the work can resume after any stop. Log every choice you make in docs/specs/0.4.4/DECISIONS.md. Use subagents for the screen groups in Phase 5. Ask Albin only when a decision can't be made from this prompt. Do not push.

A phase is done only when its "Done when" items are proven: the command you ran and its result, or the screenshot path. Don't mark anything done from reading code alone.

DO NOT
- Change the dock faces, dock templates, dock text tones or red night mode, except the two template bugs in Phase 2.
- Merge, remove or rename any template.
- Add colours outside the palette in Phase 3, or new component styles outside Phase 4.
- Commit docs/design/backgrounds/auradock_bg_dotmatrix_blue.png (add it to .gitignore, like docs/design/reference/).
- Delete feature code; hide it behind flags where told.

READ FIRST
docs/specs/0.4.3/ (UI_RULES.md, DECISIONS.md, TEMPLATES.md, PROGRESS.md), ui/theme/Color.kt, ui/theme/Motion.kt, docs/design/MOTION_STUDY.md, docs/design/screens/*.jpg, docs/design/backgrounds/, docs/design/icon/blue/.
The images in docs/design/screens/ are AI-made mockups: follow their layout, hierarchy and feel. Where an image and this prompt disagree on a size, colour or text, THIS PROMPT WINS. Ignore status bars and misspelt text in them. If an image is missing, build from this prompt.

PHASE 1: Save 0.4.3
- Commit the current 0.4.3 work as one local commit: "0.4.3: frosted app UI (coral), template inventory". Include docs/design/icon/blue/ and docs/design/backgrounds/ (except the dotmatrix_blue file, which goes in .gitignore).
Done when: git log shows the commit; git status is clean apart from ignored files.

PHASE 2: Two template bugs (dock code, nothing else)
- Minimal is nearly invisible in red night mode: make its text use the red night-mode tones the other templates use. Compare with Bold in red night mode.
- Analog and Solar ignore the accent colour in the evening: find why (likely a night/evening branch overriding the accent) and fix it so the chosen accent shows at all times, dimmed only by night mode as the other templates are.
Done when: screenshots of Minimal in red night mode, and Analog and Solar with two different accents in evening time, in docs/specs/0.4.4/templates/. Set the emulator's clock with `adb shell date` or the app's debug time override if one exists; log how.

PHASE 3: Blue palette
Replace the coral / warm-charcoal AuraDockUi palette in Color.kt:
- Blue scale: #020A24, #03195b, #0b2cb1, #1951fc, #3781fc, #6fb6fd, #cbe9fd.
- SurfaceBase #03060F, SurfaceRaised #0A1224.
- Text primary #EEF5FF, secondary #C9D6EA, tertiary #93A3BD.
- Accent #3781fc, AccentLight #6fb6fd, OnAccent #020A24.
- Error / destructive / live states only: #FF5A4E.
Then grep for every old coral, warm charcoal and #121212-style value outside ui/theme/ and replace it with a token. Update UI_RULES.md with new contrast ratios (AA for all text on glass).
Done when: the grep returns nothing outside ui/theme/ (paste the command and output in PROGRESS.md); the app builds.

PHASE 4: App icon (blue)
- The new 1024 px layers are in docs/design/icon/blue/: ic_background.png, ic_foreground.png, ic_monochrome.png, playstore_512.png. Each maps 1:1 onto the 108 dp layer, as before.
- Replace ic_launcher_background, ic_launcher_foreground and ic_launcher_monochrome in every mipmap density. Keep the adaptive-icon XML. Regenerate the legacy square and round icons for API 25 and below from the composite.
- Move the old coral icon files from docs/design/icon/ (not the blue/ folder) into docs/design/icon/coral/. Don't delete them.
- Splash screen background #020A24. Notification small icon: the monochrome shape.
- Play icon: docs/store/ uses playstore_512.png.
Done when: emulator screenshots in docs/specs/0.4.4/icon/ of the launcher (normal and themed icons on), the cold-start splash and a reminder notification.

PHASE 5: Shared components (build these before any screen)
- ScreenBackground: auradock_bg_hero_blue.png at the top of a screen, fading into SurfaceBase by about 35% of the height; auradock_bg_sweep_blue.png full-bleed for onboarding. Convert to WebP, size per density, decode once and cache. Add two large, soft, static glows (#1951fc and #3781fc, low alpha) behind where the main cards sit, so the glass has something behind it.
- GlassCard: real backdrop blur of what's behind it. Use the Haze library (dev.chrisbanes.haze) if it works with minSdk 26 and gives a no-blur fallback; otherwise draw a pre-blurred copy of the background clipped to the card. API 26-30: translucent fill, no blur. Fill: white 8% at the top to 3% at the bottom. Border: 1 dp, brighter top and left (#cbe9fd at about 35%), fading to almost nothing at the bottom right. Radius 28 dp. No shadows. Never blur scrolling content or an animating layer.
- GlassNav: floating bottom nav, same glass, 64 dp tall, 16 dp above the gesture bar. Items: Home, Templates, Focus, Tasks, Settings. Active: icon and label #6fb6fd with a small soft glass pill behind, not a solid circle.
- PrimaryButton: pill, 48 dp, gradient #3781fc to #1951fc, thin lighter top edge, soft blue glow under it, label #EEF5FF 15 sp medium. SecondaryButton: text only, #6fb6fd.
- GlassSheet (bottom sheet), GlassTextField, Chip (selected: #3781fc fill, #020A24 label), ListRow (icon, label, value / toggle / chevron, 8% white hairline).
- Sizes everywhere (dp/sp): greeting and screen titles 26 semibold; card titles 17 medium; body 15; captions 11 (uppercase, letter-spaced where shown); nav labels 11. Margins 20, card padding 16, 24 between sections. Thin line icons, 22 dp.
- Motion: tokens from Motion.kt only. No bounce.
Done when: a components preview screen (debug only) and its screenshot in docs/specs/0.4.4/ui/components.jpg, with and without blur.

PHASE 6: Screens (one subagent per group, all using Phase 5 components only)

6a. Home (match docs/design/screens/00-home.png)
- Header: "Good morning / afternoon / evening, <name>" by time of day and the date. No name set: "Good evening". No header buttons.
- Dock card: the live preview of the current template at the top, flush to the card's top and sides, sharing its rounded top corners, fading into the glass. Then "YOUR DOCK", the template name, a "Change" link (opens Templates) and a full-width "Dock now" PrimaryButton inside the card. Nothing clipped.
- Today card: next 2 events (3 dp blue bar, title, time), top task (round checkbox), "See all" opens Tasks.
- Remove from Home: filter chips, search, settings button, the four tiles, the avatar.

6b. Dock now sheet
- Dock now with no focus running opens a GlassSheet: "Start a focus session?" / "Do Not Disturb turns on, and your VIPs still get through." Chips 25 / 50 / 90 min (default = last used). PrimaryButton "Start focus · 50 min" (docks and starts focus), SecondaryButton "Just dock". Checkbox "Don't ask again", off by default.
- The choice is saved and shown in Settings → Focus as "When I dock: Ask / Always focus / Just dock".
- If focus is already running, Dock now docks at once and the session continues. One session, never two: add a unit test.

6c. Templates: title, GlassTextField search, chips All / Clocks / Widgets / Focus / Photos, 2-column grid of GlassCards (live landscape preview, name, one line, "In use" badge). Tap opens template detail (match 03-template-detail.png if present).

6d. Focus: segmented switch Focus / Timer. Focus: big GlassCard with ring "50:00" and chips 25 / 50 / 90 / Custom; "Who can reach you" (VIP initial circles + Add); "Allowed apps · N"; PrimaryButton "Start focus"; tertiary line "Do Not Disturb turns on while you focus." Timer: same layout, time wheel, "Start timer". Running session: match 05-focus-session.png if present, on the hero background.
- Put morning intention, evening shutdown, the resume prompt and session history behind one flag, FEATURE_RITUALS, off by default. Keep the code.

6e. Tasks: match 04-today.png if present: "Today", day selector, GlassCard "Today's plan" with "3 of 5 done" and a progress bar, task timeline with round checkboxes, floating + button. Restyle the existing add/edit task sheet.

6f. Onboarding (sweep background, page dots, back arrow from screen 2):
1. Welcome (match 02-welcome.png if present): logo, "AuraDock", "Your phone, docked for deep work.", "Get started".
2. "Dock it. Focus.": rows with a line icon in a small glass circle: "Charge it sideways" / "Your phone becomes a clock and widget display."; "Focus while docked" / "Silence everything except the people who matter."; "Glance, don't scroll" / "Your next event and top task, always in view." "Continue".
3. "What should we call you?": GlassTextField "First name", marked "Optional". "Pick your first dock": 2 x 2 live previews (Bold clock selected by default, Split widgets, World, Focus). "Continue".
4. "Stay in the loop.": large glass circle with a bell. "AuraDock shows your reminders and timer on the dock. We'll ask for other permissions only when you use those features." "Allow notifications" / "Not now".
Onboarding asks for notifications only.

6g. Permissions when first needed: a GlassSheet before each system prompt with one icon, title, line, "Continue" / "Not now". Exact text:
- Do Not Disturb (first focus): "Let AuraDock silence your phone" / "Only while you focus. Your VIPs still get through."
- Exact alarms (first timer or reminder): "Ring on time" / "So your timer and reminders ring at the exact minute."
- Battery (first dock, if restricted): "Keep the dock running" / "Stops Android from closing AuraDock while it's docked."
- Display over other apps (first time the dock pill is turned on): "Dock from any app" / "Shows a small Dock button when you plug in."
- Photos: photo picker, no sheet.
If refused: the feature shows a ListRow "Turn on <permission> to use this" with "Turn on", opening the right system screen. Never a blocking dialog.

6h. Empty and error states (small line icon, secondary text, centred in its card, never a blank card):
- No events: "Nothing on your calendar today."
- No tasks: "No tasks yet. Add one with +."
- No VIPs: "No one yet. Add people who can always reach you."
- Calendar not allowed: "Connect your calendar to see what's next." + "Connect".
- Weather failed: last value with "Updated <time>"; none: hide the line.

6i. Settings and the rest: Settings and its sub-pages (Dock, Focus, Notifications, Photos, About), VIP picker, app picker, widget add sheet: GlassCard sections of ListRows only.

Done when: before/after screenshots of every screen and sheet above in docs/specs/0.4.4/ui/, at default font and 1.3x, plus the no-blur fallback for Home, Templates and Focus. Include the screens 0.4.3 missed: Photos albums, the permission sheets, all onboarding pages.

PHASE 7: Checks
- Text: no clipping at 1.3x, with "Good evening, Alexandria" and a 60-character task title. Fix and re-screenshot.
- Contrast: AA on glass, ratios in UI_RULES.md.
- Performance: `dumpsys gfxinfo` reset, then scroll Home and open the Dock now sheet; report janky frames % and 90th percentile.
- Store: list every file in docs/store/ (feature graphic, screenshots) that shows the old coral icon or UI. Don't redo them yet.
- Version 0.4.4 (21). Unit tests, lint and the signed release bundle with R8 pass.
- Commit as one local commit "0.4.4: blue palette and icon, glass UI, new Home, Dock now focus question, onboarding". Don't push.

REPORT (short)
- Each phase: done or not, with the proof paths.
- Per screen: what changed. Anything that didn't match the reference images, and why.
- Contrast and performance numbers.
- Store files to redo.
- Decisions that need Albin.
