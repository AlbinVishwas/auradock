# 0.4.7 (24): progress

## 1. "Ask" by default: done
`WhenIDockMigrationTest` (new install, never touched, actively on, actively off, and both 0.4.5 merge results) and `WhenIDockMergeTest`.

## 2. Focus notification: done
- `FocusEndTest`: silent ongoing notification, "End focus" action, minute redraw, gone after the end alarm, "Just dock" and End.
- Emulator, debug build, Split dock with the Focus widget: [flows/focus-notification.mp4](flows/focus-notification.mp4) (start, notification, "End focus" in the notification, dock timer at 0:00); [flows/focus-notification-zen.txt](flows/focus-notification-zen.txt): zen_mode 0, then 1 while focusing, 0 after End focus and 15 s later. Other apps' old test notifications were snoozed first.
- Screens: `ui/notification.jpg`, `ui/notification-1.3x.jpg`.

## 3. "End focus" label: done
`ui/dock-menu.jpg`, `ui/dock-menu-1.3x.jpg`, and the button in `ui/vip-row*.jpg`.

## 4. VIP row: done
Five made-up people: `ui/vip-row.jpg`, `ui/vip-row-1.3x.jpg`.

## Checks
845 unit tests, 0 failures. `lintDebug`: 0 errors. `bundleRelease` (24, 0.4.7): `jarsigner` says "jar verified"; the R8 mapping was uploaded to Sentry. Nothing pushed.
