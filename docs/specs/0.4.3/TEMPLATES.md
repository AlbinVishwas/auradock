# 0.4.3: template inventory (Minimal and Productivity removed)

Source: `dock/DockTemplate.kt` (the registry), the gallery (`DockTemplate.available`), `dock/DockContent.kt`. There were **10 templates** and no hidden, legacy or debug ones. World can be switched off remotely (feature flag `world_template`). The Photos page and the live activities (timer, focus, Now playing) are pages or overlays, not templates, and are not listed.

Fill in the last two columns. Screenshots were taken on 7 December 2026 on emulator-5554, all in the evening: [contact sheet](templates/CONTACT_SHEET.png). `night` is red night mode set to Always; `colour` is the Green accent.

| # | Name | Id | Screenshot | What it shows | Settings it has | Known issues noticed | Keep / Remove / Fix | Notes |
|---|---|---|---|---|---|---|---|---|
| 1 | Bold | `BOLD` | [default](templates/01-bold.png), [colour](templates/01-bold-colour.png), [night](templates/01-bold-night.png) | Giant two-tone time (Nunito Black, 1 in Fredoka), one message line, the next alarm within 12 h | Accent colour (11), minute roll | The 1 is a different font by design; was checked on the emulator at 7:13 and 7:31 | | |
| 2 | Digital | `DIGITAL` | [default](templates/02-digital.png), [colour](templates/02-digital-colour.png), [night](templates/02-digital-night.png) | Tall blue digits, date, temperature, next alarm (alarm clock icon over its time) | Accent colour (blue by default) | Near-duplicate of Minimal (same layout, Minimal is dimmed) | | |
| 3 | Analog | `ANALOG` | [default](templates/03-analog.png), [colour](templates/03-analog-colour.png), [night](templates/03-analog-night.png) | Full-height dial, sweeping second hand | Accent colour | None seen | | |
| 4 | Solar | `SOLAR` | [default](templates/04-solar.png), [colour](templates/04-solar-colour.png), [night](templates/04-solar-night.png) | A sky gradient that follows the sun, time | Accent colour | Not rechecked in 0.4.x on a device | | |
| 5 | Classic | `CLASSIC` | [default](templates/05-classic.png), [colour](templates/05-classic-colour.png), [night](templates/05-classic-night.png) | Weekday and month over a huge day number; city, large temperature, condition, high and low | Accent colour (weekday) | Right column shrinks when the "Pick up" lines are showing; the sun/cloud icon is outlined, not filled | | |
| 6 | Focus | `FOCUS` | [default](templates/06-focus.png), [colour](templates/06-focus-colour.png), [night](templates/06-focus-night.png) | Giant digits, next event, top task | Accent colour | Overlaps in purpose with Productivity (time, tasks, events) | | |
| 7 | Minimal | `MINIMAL` | [default](templates/07-minimal.png), [colour](templates/07-minimal-colour.png), [night](templates/07-minimal-night.png) | The Digital layout dimmed for OLED night use | Accent colour (blue by default) | Near-duplicate of Digital; no longer "just the time" | Removed | Removed on Albin's call, 7 December 2026; 8 templates remain |
| 8 | Productivity | `PRODUCTIVITY` | [default](templates/08-productivity.png), [colour](templates/08-productivity-colour.png), [night](templates/08-productivity-night.png) | Clock, up to 3 tasks, events, weather; ticking tasks | Accent colour | Overlaps with Focus | Removed | Removed on Albin's call, 7 December 2026; 8 templates remain |
| 9 | World | `WORLD` | [default](templates/09-world.png), [colour](templates/09-world-colour.png), [night](templates/09-world-night.png) | Dotted day/night map, home time, up to 2 more cities | Home place, extra cities, accent | Behind a remote flag | | |
| 10 | Split | `SPLIT` | [default](templates/10-split.png), [night](templates/10-split-night.png) | Two halves of widget stacks (dial, month, weather, tasks, Now playing, photos, other apps' widgets) | Per-half stacks, Smart Rotate, add and remove widgets | Not an accent face; its quiet lines are hidden by design | | |

## Suspected duplicates (nothing merged or removed)

- **Digital and Minimal:** the same layout since 0.4.2; Minimal only dims it. They differ in brightness and use, not in design.
- **Focus and Productivity:** both put the time, tasks and events on one screen; Focus shows one task and the next event in giant digits, Productivity shows several.
- **Bold and Digital:** both are "big time and little else", with different digit shapes.

## Seen in the screenshots (nothing changed)

- **Minimal in red night mode is nearly invisible** (only very faint digits, no date, temperature or alarm).
- **Analog and Solar show no visible change with the Green accent** in the evening. Analog's accent is its second hand, which is hidden at night by design.
- **No daytime captures:** the emulator's clock cannot be changed without root, so the day looks of Analog, Solar and the others are still unchecked.
- **Bold opens on the "one thing today" prompt** on a first dock of the day; the screenshot is after Skip.
