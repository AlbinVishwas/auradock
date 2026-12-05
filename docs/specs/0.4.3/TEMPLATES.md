# 0.4.3: template inventory (no template was changed)

Source: `dock/DockTemplate.kt` (the registry), the gallery (`DockTemplate.available`), `dock/DockContent.kt`. There are **10 templates** and no hidden, legacy or debug ones. World can be switched off remotely (feature flag `world_template`). The Photos page and the live activities (timer, focus, Now playing) are pages or overlays, not templates, and are not listed.

Fill in the last two columns. Screenshots are added with the capture pass (see `PROGRESS.md`); until then the link is empty.

| # | Name | Id | Screenshot | What it shows | Settings it has | Known issues noticed | Keep / Remove / Fix | Notes |
|---|---|---|---|---|---|---|---|---|
| 1 | Bold | `BOLD` | | Giant two-tone time (Nunito Black, 1 in Fredoka), one message line, the next alarm within 12 h | Accent colour (11), minute roll | The 1 is a different font by design; was checked on the emulator at 7:13 and 7:31 | | |
| 2 | Digital | `DIGITAL` | | Tall blue digits, date, temperature, next alarm (alarm clock icon over its time) | Accent colour (blue by default) | Near-duplicate of Minimal (same layout, Minimal is dimmed) | | |
| 3 | Analog | `ANALOG` | | Full-height dial, sweeping second hand | Accent colour | None seen | | |
| 4 | Solar | `SOLAR` | | A sky gradient that follows the sun, time | Accent colour | Not rechecked in 0.4.x on a device | | |
| 5 | Classic | `CLASSIC` | | Weekday and month over a huge day number; city, large temperature, condition, high and low | Accent colour (weekday) | Right column shrinks when the "Pick up" lines are showing; the sun/cloud icon is outlined, not filled | | |
| 6 | Focus | `FOCUS` | | Giant digits, next event, top task | Accent colour | Overlaps in purpose with Productivity (time, tasks, events) | | |
| 7 | Minimal | `MINIMAL` | | The Digital layout dimmed for OLED night use | Accent colour (blue by default) | Near-duplicate of Digital; no longer "just the time" | | |
| 8 | Productivity | `PRODUCTIVITY` | | Clock, up to 3 tasks, events, weather; ticking tasks | Accent colour | Overlaps with Focus | | |
| 9 | World | `WORLD` | | Dotted day/night map, home time, up to 2 more cities | Home place, extra cities, accent | Behind a remote flag | | |
| 10 | Split | `SPLIT` | | Two halves of widget stacks (dial, month, weather, tasks, Now playing, photos, other apps' widgets) | Per-half stacks, Smart Rotate, add and remove widgets | Not an accent face; its quiet lines are hidden by design | | |

## Suspected duplicates (nothing merged or removed)

- **Digital and Minimal:** the same layout since 0.4.2; Minimal only dims it. They differ in brightness and use, not in design.
- **Focus and Productivity:** both put the time, tasks and events on one screen; Focus shows one task and the next event in giant digits, Productivity shows several.
- **Bold and Digital:** both are "big time and little else", with different digit shapes.
