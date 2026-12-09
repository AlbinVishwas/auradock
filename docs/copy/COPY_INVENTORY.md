# AuraDock copy inventory (0.4.8)

Every piece of text a user can see or hear (screen readers), where it sits, and a blank column for your replacement.

- **Kind**: Title, Button, Label, Status, Number, **Description** (a sentence that explains; the ones to question first), Hint, Empty, Error, A11y (read aloud only, never drawn).
- `{n}`, `{name}`, `{time}` are filled in by the app. A trailing "↻" means the text changes with state.
- Dock = the docked screen (app and screensaver). App = the phone app.
- Leave "Your text" empty to keep the current wording. Write "—" to remove the text altogether.

---

## 1. Bottom bar (App, every tab)

| # | Place | Kind | Current text | Your text |
|---|---|---|---|---|
| 1 | Tab 1 | Label | Home | |
| 2 | Tab 2 | Label | Templates | |
| 3 | Tab 3 | Label | Focus | |
| 4 | Tab 4 | Label | Tasks | |
| 5 | Tab 5 | Label | Settings | |
| 6 | Every sub page, back arrow | A11y | Back | |

## 2. Home

| # | Place | Kind | Current text | Your text |
|---|---|---|---|---|
| 7 | Greeting, by time of day | Title | Good morning / Good afternoon / Good evening / Good night | |
| 8 | Greeting with a name | Title | {Greeting}, {name} | |
| 9 | Under greeting | Label | {Weekday}, {d} {Month} | |
| 10 | Dock card, small caps | Label | YOUR DOCK | |
| 11 | Dock card, template name | Label | {Bold / Digital / Analog / Solar / Classic / Focus / World / Split} | |
| 12 | Dock card, link | Button | Change | |
| 13 | Dock card, main button | Button | Dock now | |
| 14 | Today card title | Title | Today | |
| 15 | Today card link | Button | See all | |
| 16 | Today, no calendar permission | Description | Connect your calendar to see what's next. | |
| 17 | Today, no calendar permission, button | Button | Connect | |
| 18 | Today, event time | Number | {time} – {time} | |
| 19 | Today, all-day event | Label | All day | |
| 20 | Today, tasks finished | Status | All tasks done | |
| 21 | Today, nothing to show | Empty | Nothing planned today | |
| 22 | Today, task row, screen reader | A11y | Mark done | |
| 23 | Weekly focus line | Number | {time} focused this week | |
| 24 | Weekly focus line, screen reader | A11y | Focus time over the last seven days: {…} | |
| 25 | Focus pill (while focusing) | Status | Focus on · {n} min left | |
| 26 | Focus pill (no focus) | Button | Start focus | |

### 2a. Dock now sheet (Ask choice)

| # | Place | Kind | Current text | Your text |
|---|---|---|---|---|
| 27 | Title | Title | Start a focus session? | |
| 28 | Under title | Description | Your VIPs still get through. | |
| 29 | Length chips | Number | 25 min / 50 min / 90 min | |
| 30 | Main button | Button | Start focus · {n} min | |
| 31 | Text button | Button | Just dock | |
| 32 | Checkbox | Label | Don't ask again | |

### 2b. After undocking summary card

| # | Place | Kind | Current text | Your text |
|---|---|---|---|---|
| 33 | Card title | Title | Focus session | |
| 34 | Duration / counts | Number | {n} h {n} m · {n} held · {n} through · {n} task(s) done | |
| 35 | Question | Title | Tomorrow's top task? | |
| 36 | Field | Label | One task | |
| 37 | Time chip | Label | No time | |
| 38 | Buttons | Button | Save / Skip / Remove | |

### 2c. Screensaver check card on Home

| # | Place | Kind | Current text | Your text |
|---|---|---|---|---|
| 39 | Success | Status | ✓ AuraDock appeared on its own | |
| 40 | Success button | Button | Done | |
| 41 | Waiting | Description | The screensaver hasn't started yet. | |
| 42 | Waiting button | Button | Try again | |

## 3. Templates

| # | Place | Kind | Current text | Your text |
|---|---|---|---|---|
| 43 | Page title | Title | Templates | |
| 44 | Search | Hint | Search templates | |
| 45 | Filter chips | Label | All / Clocks / Widgets / Focus / Photos | |
| 46 | Empty photo filter | Empty | No photo template yet. Split can show a photo in a widget. | |
| 47 | Empty search | Empty | No templates match. | |
| 48 | Card badge | Status | In use | |
| 49 | Card button | Button | Open | |
| 50 | Coming-soon card | Status | Coming soon | |
| 51 | Coming-soon card, name + line | Label | GitHub – Your contribution year | |
| 52 | Coming-soon card, name + line | Label | Claude usage – Your token year | |
| 53 | After tapping interest | Description | Coming soon. Thanks, we've noted your interest. | |
| 54 | Card names | Title | Bold / Digital / Analog / Solar / Classic / Focus / World / Split | |
| 55 | Bold, one-liner | Description | A giant two-tone clock. Nothing else. | |
| 56 | Digital, one-liner | Description | Tall digits in blue, with the date, temperature and next alarm beside them. | |
| 57 | Analog, one-liner | Description | A full-height dial with a sweeping second hand. | |
| 58 | Solar, one-liner | Description | A soft gradient that follows the sun where you are. | |
| 59 | Classic, one-liner | Description | A huge date, with your city, the temperature and the high and low. | |
| 60 | Focus, one-liner | Description | Giant digits, your next event and top task. | |
| 61 | World, one-liner | Description | A dotted map with day and night, and your time. | |
| 62 | Split, one-liner | Description | Two halves, each its own stack of widgets. | |
| 63 | Card line under name (gallery) | Label | A giant clock / Tall digits, date / A sweeping dial / Follows the sun / Date and weather / Next event, task / Day and night map / Two widget stacks | |
| 64 | Template detail, preview caption | Label | LANDSCAPE PREVIEW | |
| 65 | Template detail, section | Label | Shows | |
| 66 | Template detail, section | Label | Best for | |
| 67 | "Shows" values | Description | Time, one message line / Time, date, temperature, next alarm / Time on a dial / Time, sun or moon / Date, city, temperature / Time, next event, top task / Time, map, up to two more cities / Dial, month, weather, tasks and more | |
| 68 | "Best for" values | Description | Reading across the room / The bedside / A calm desk / Feeling the time of day / A glance at the day / Working at a desk / Keeping in touch across time zones / Making the dock your own | |
| 69 | Template detail, button | Button | Use this template | |
| 70 | Template detail, badge | Status | In use | |
| 71 | Accent picker title | Label | Accent colour | |
| 72 | Accent names (screen reader) | A11y | {Red / Coral / Amber / Yellow / Green / Mint / Cyan / Blue / Violet / Pink / Mono} colour | |
| 73 | World, row | Label | More cities | |
| 74 | World, row value | Number | Add up to {n} | |
| 75 | World city sheet | Title | More cities | |
| 76 | World city sheet | Description | Up to {n} cities show on the map with their local time. | |
| 77 | World city sheet | Hint | Search cities | |
| 78 | World city sheet, chosen | Label | Picked | |
| 79 | Dock "options" row | Label | None | |
| 80 | Dock "options" row | Label | Night mode | |
| 81 | Dock "options" row | Label | Next alarm | |
| 82 | Dock "options" row | Label | Burn-in shift · On | |
| 83 | Gallery pager (first run) | Title | Pick your dock | |
| 84 | Gallery pager | Label | Default | |
| 85 | Gallery pager | Number | {n} of {n} · {names…} | |
| 86 | Gallery pager | Button | Use this dock | |

## 4. Focus tab

| # | Place | Kind | Current text | Your text |
|---|---|---|---|---|
| 87 | Page title | Title | Focus | |
| 88 | Settings link | A11y | Focus settings | |
| 89 | Running session button | Button | Open session | |
| 90 | Start button | Button | Start focus | |
| 91 | Segmented control | Label | Focus / Timer | |
| 92 | Length chips | Number | {n} / Custom | |
| 93 | Custom length sheet | Title | Custom length | |
| 94 | Custom length button | Button | Set length | |
| 95 | Section | Title | Who can reach you | |
| 96 | Empty | Empty | No one yet. | |
| 97 | Person row | Label | {name} / Contact | |
| 98 | Add person | Button | Add a person | |
| 99 | Ring-through off | Description | Turn on ring-through in Focus settings so their calls ring. | |
| 100 | Row | Label | Allowed apps | |
| 101 | Row value | Number | {n} | |
| 102 | Timer running | Status | A timer is on. | |
| 103 | Timer running, button | Button | Show timer | |
| 104 | Timer idle, button | Button | Start timer | |
| 105 | Running session screen, back | A11y | Back | |
| 106 | Running session, session name | Title | Deep work | |
| 107 | Running session, line | Description | You're doing great. | |
| 108 | Running session, length | Number | of {n} min | |
| 109 | Running session, button | Button | End focus | |
| 110 | Allowed strip | Label | Allowed: | |
| 111 | Allowed strip | Number | Apps · {n} | |
| 112 | Allowed strip, summary | Number | Allowed: {n} people · {n} apps | |

### 4a. People who ring through (VIP card)

| # | Place | Kind | Current text | Your text |
|---|---|---|---|---|
| 113 | Title | Title | People whose calls ring through | |
| 114 | Under title | Description | Up to {n}. Messages stay silent during Focus. | |
| 115 | Empty | Empty | No one yet. | |
| 116 | Add button | Button | Add a person / Remove someone to add another | |
| 117 | Count | Number | {n} of {n} | |
| 118 | Switch | Label | Let their calls ring through | |
| 119 | Under switch | Description | Adds them to your Contacts Favourites while docked, then removes them. | |
| 120 | Leftover warning | Status | Still on loan | |
| 121 | Leftover warning, button | Button | Put back | |
| 122 | Leftover warning | Description | {n} still in your Favourites because of AuraDock. | |
| 123 | Remove person | A11y | Remove {name} | |
| 124 | Confirm sheet | Title | Let their calls ring through? | |
| 125 | Confirm sheet | Description | While docked, AuraDock marks these people as Favourites in Contacts so their calls ring. Favourites can sync to your other devices. Everything is put back when you undock. | |
| 126 | Confirm sheet | Button | Turn on / Cancel | |

## 5. Tasks tab

| # | Place | Kind | Current text | Your text |
|---|---|---|---|---|
| 127 | Page title | Title | Today | |
| 128 | Under title | Label | {Weekday}, {d} {Month} | |
| 129 | Plan card title | Title | {Weekday}'s plan / Today's plan | |
| 130 | Plan progress | Number | {n} of {n} done | |
| 131 | Plan progress, finished | Status | All done | |
| 132 | One-thing label | Label | The one thing | |
| 133 | Overdue | Status | Overdue · {time} | |
| 134 | Row weekday | Label | {Mon…Sun} | |
| 135 | Row swipe | Button | Delete | |
| 136 | Add button | Button | Add task | |
| 137 | Home quick action | Button | Add Reminder | |
| 138 | Done check | A11y | Done / Not done | |

### 5a. New task / Edit task sheet

| # | Place | Kind | Current text | Your text |
|---|---|---|---|---|
| 139 | Title | Title | New task / Edit task | |
| 140 | Field | Label | Title | |
| 141 | Date chips | Label | Today / Tomorrow / {EEE d MMM} / Pick a date | |
| 142 | Time row | Label | Time | |
| 143 | Time row value | Label | Optional | |
| 144 | Time row | Button | Remove time | |
| 145 | Time wheel | A11y | Time picker, {…} / Length picker, {n} hours {n} minutes | |
| 146 | Time wheel | Label | AM / PM · {n} h · {n} min | |
| 147 | Exact alarm warning | Description | May be late. Allow exact alarms. | |
| 148 | Exact alarm warning, button | Button | Allow exact alarms | |
| 149 | Sheet buttons | Button | Save / Delete | |
| 150 | Date dialog | Button | OK / Cancel | |

## 6. Settings

| # | Place | Kind | Current text | Your text |
|---|---|---|---|---|
| 151 | Page title | Title | Settings | |
| 152 | List rows | Label | Dock / Focus / Notifications / Photos / About | |
| 153 | Row, own card | Label | Setup and permissions | |
| 154 | Row value | Number | {n} of 7 | |

### 6a. Dock

| # | Place | Kind | Current text | Your text |
|---|---|---|---|---|
| 155 | Page title | Title | Dock | |
| 156 | Switch | Label | Open Now playing when music starts | |
| 157 | Under switch | Description | Shows the song full screen when music starts. | |
| 158 | Row | Label | Screensaver test | |
| 159 | Row value | Status | Appeared on its own / Waiting for it / Not set up | |
| 160 | Row button | Button | Fix | |
| 161 | Section | Title | Weather | |
| 162 | Under weather | Label | Updated {date}, {time} | |

### 6b. Focus settings

| # | Place | Kind | Current text | Your text |
|---|---|---|---|---|
| 163 | Page title | Title | Focus | |
| 164 | Section | Title | When I dock | |
| 165 | Options | Label | Ask / Always focus / Just dock | |
| 166 | Under options | Description | Do Not Disturb turns on when you dock. | |
| 167 | Section | Title | Notifications | |
| 168 | Switch | Label | Show on dock | |
| 169 | Under switch | Description | Shown on your dock, silent during Focus. | |
| 170 | Row | Label | Choose apps | |
| 171 | Row value | Number | {n} selected | |
| 172 | Switch | Label | Show message text on dock | |
| 173 | Under switch | Description | When off, only app and sender show. | |
| 174 | Switch | Label | Red night mode | |
| 175 | Apps sheet title | Title | Choose apps | |
| 176 | Apps sheet count | Number | {n} selected | |
| 177 | Apps sheet | Hint | Search apps | |
| 178 | Apps sheet | Status | Loading apps… | |
| 179 | Apps sheet | Empty | No app matches. | |
| 180 | Apps sheet | Button | Done | |

### 6c. Notifications settings
(Same text as 6b, "Notifications" section; reached from its own row.)

### 6d. Photos

| # | Place | Kind | Current text | Your text |
|---|---|---|---|---|
| 181 | Page title | Title | Photos | |
| 182 | Section | Title | Albums | |
| 183 | Under section | Description | Photos stay on this phone. Up to {n} per album. | |
| 184 | Empty | Empty | No albums yet. | |
| 185 | Button | Button | New album | |
| 186 | Switch | Label | Show photo places | |
| 187 | Under switch | Description | Uses your phone's location service. AuraDock sends nothing. | |
| 188 | New album sheet | Title | New album | |
| 189 | New album sheet | Button | Choose photos | |
| 190 | Rename sheet | Title / Button | Rename album / Save | |
| 191 | Field | Label | Album name | |
| 192 | Delete confirm | Title | Delete "{name}"? | |
| 193 | Delete confirm | Description | Its photos are removed from AuraDock. The originals in your gallery are not touched. | |
| 194 | Delete confirm | Button | Delete / Cancel | |
| 195 | Album row | Number | 1 photo / {n} photos | |
| 196 | Album row | A11y | Add photos to {name} / Rename {name} / Delete {name} | |
| 197 | Import | Status | Bringing in your photos | |
| 198 | After import | Status | 1 photo added / {n} photos added | |
| 199 | First album name | Label | Photos / Album {n} | |

### 6e. About

| # | Place | Kind | Current text | Your text |
|---|---|---|---|---|
| 200 | Page title | Title | About | |
| 201 | Switch | Label | Share crash reports | |
| 202 | Under switch | Description | Sends crash and performance data with no personal content. | |
| 203 | Switch | Label | Share usage analytics | |
| 204 | Under switch | Description | Anonymous usage counts. Never your content. | |
| 205 | Row | Button | Replay onboarding | |
| 206 | Row | Button | Privacy policy | |
| 207 | Footer | Number | AuraDock {version} ({build}) | |

### 6f. Setup and permissions

| # | Place | Kind | Current text | Your text |
|---|---|---|---|---|
| 208 | Page title | Title | Setup and permissions | |
| 209 | Card title | Title | Calendar | |
| 210 | Card title | Title | Notification access | |
| 211 | Card title | Title | Do Not Disturb access | |
| 212 | Card title | Title | Location | |
| 213 | Card title | Title | Notifications | |
| 214 | Card title | Title | Alarms and reminders | |
| 215 | Card title | Title | Contacts | |
| 216 | Card status, on | Status | ✓ Allowed | |
| 217 | Card status, off | Status | Not allowed | |
| 218 | Card button, off | Button | Allow | |
| 219 | Card button, on | Button | Manage | |
| 220 | Count on Settings row | Number | {n} of 7 | |

## 7. Onboarding (first run, and Replay)

| # | Place | Kind | Current text | Your text |
|---|---|---|---|---|
| 221 | Page 1 title | Title | AuraDock | |
| 222 | Page 1 line | Description | Your phone, docked for deep work. | |
| 223 | Page 1 button | Button | Get started | |
| 224 | Page 2 title | Title | Dock it. Focus. | |
| 225 | Page 2 row | Title+Description | Charge it sideways — Your phone becomes a clock and widget display. | |
| 226 | Page 2 row | Title+Description | Focus while docked — Silence everything except the people who matter. | |
| 227 | Page 2 row | Title+Description | Glance, don't scroll — Your next event and top task, always in view. | |
| 228 | Page 3 title | Title | What should we call you? | |
| 229 | Page 3 field | Label | First name · Optional | |
| 230 | Page 4 title | Title | Pick your first dock | |
| 231 | Page 5 title | Title | Stay in the loop. | |
| 232 | Page 5 line | Description | For reminders and your timer. | |
| 233 | Page 5 buttons | Button | Allow notifications / Not now | |
| 234 | Footer buttons | Button | Continue / Done | |
| 235 | Dock explainer title | Title | Dock it, and AuraDock appears | |
| 236 | Dock explainer line | Description | Place your phone sideways on a charger. When the screen times out, AuraDock takes over automatically. | |
| 237 | Dock explainer line | Description | Upright or lying flat? It stays out of the way. | |
| 238 | Dock explainer steps | Label | Place it sideways on a charger / The screen times out / AuraDock appears | |
| 239 | Dock explainer status | Status | ✓ AuraDock is your screensaver | |
| 240 | Dock explainer step | Button | Choose AuraDock as screensaver | |
| 241 | Dock explainer hint | Hint | Select AuraDock in the list. | |
| 242 | Dock explainer step | Button | Set screen timeout | |
| 243 | Dock explainer hint | Hint | A shorter timeout, like 30 seconds, makes AuraDock appear faster. | |
| 244 | Screensaver test title | Title | Screensaver test | |
| 245 | Screensaver test line | Description | AuraDock opens on its own when the phone is charging, sideways on a stand, and the screen times out. | |
| 246 | Screensaver test steps | Label | Choose AuraDock as screensaver / Set screen timeout / AuraDock appeared on its own | |
| 247 | Screensaver test hint | Hint | A minute or two is enough. | |
| 248 | Screensaver test | Description | Now put your phone on the stand and wait. | |
| 249 | Screensaver test | Description | Plugged in and sideways. It starts by itself, and the app tells you when it did. | |
| 250 | Screensaver test | Button | Done | |
| 251 | Older intro | Title / Description | This is AuraDock · Your phone, calm and useful on the desk · Opens on its own · Charging, sideways on a stand, screen timed out. Three steps to see it work: | |
| 252 | Setup progress (notification) | Status | Setting up your dock / Your dock is ready | |
| 253 | "Turning on Focus" | Status | Turning on Focus | |

### 7a. Permission sheets (before Android's own prompt)

| # | Place | Kind | Current text | Your text |
|---|---|---|---|---|
| 254 | Calendar sheet | Title | See what's next | |
| 255 | Calendar sheet | Description | Today's events on Home and your dock. They stay on this phone. | |
| 256 | Notification access sheet | Title | Show messages on the dock | |
| 257 | Notification access sheet | Description | From the apps you pick. They stay on this phone. | |
| 258 | Do Not Disturb sheet | Title | Let AuraDock silence your phone | |
| 259 | Do Not Disturb sheet | Description | Only while you focus. Your VIPs still get through. | |
| 260 | Location sheet | Title | Show the local weather | |
| 261 | Location sheet | Description | Sends a rounded position to get the forecast. | |
| 262 | Notifications sheet | Title | Get your reminders | |
| 263 | Notifications sheet | Description | So your tasks and timer can notify you. | |
| 264 | Alarms sheet | Title | Ring on time | |
| 265 | Alarms sheet | Description | So your timer and reminders ring at the exact minute. | |
| 266 | Contacts sheet | Title | Choose your VIPs | |
| 267 | Contacts sheet | Description | So their calls ring through. Contacts stay on this phone. | |
| 268 | Screen saver sheet | Title | Dock on its own | |
| 269 | Screen saver sheet | Description | Choose AuraDock as your screen saver. It starts when the phone is charging, sideways, and the screen times out. | |
| 270 | Battery sheet | Title | Keep the dock running | |
| 271 | Battery sheet | Description | Stops Android from closing AuraDock while it's docked. | |
| 272 | Every sheet | Trust line | Nothing leaves this phone. / Sends a rounded position. | |
| 273 | Every sheet | Button | Continue / Not now | |
| 274 | Blocked state | Title | Turn on {permission} to use this | |
| 275 | Blocked state | Button | Turn on | |
| 276 | Skip link (walkthrough) | Button | Skip for now / Skip / Skipped | |
| 277 | Walkthrough card one-liners | Description | Today's events · Messages on the dock · Silence while docked · Local weather · Task reminders · On-time reminders · Calls that ring through · Dock on its own · Keeps the dock open | |

## 8. Dock (screensaver and app)

| # | Place | Kind | Current text | Your text |
|---|---|---|---|---|
| 278 | Bold / Digital / Solar clocks | Number | {h}:{mm} | |
| 279 | Digital date column | Number | {Mon} {d} | |
| 280 | Next alarm | Label | Next alarm · {time} | |
| 281 | Temperature | Number | {n}° | |
| 282 | Classic, high / low | Number | H:{n}° L:{n}° | |
| 283 | Split weather widget | Number | H {n}° · L {n}° | |
| 284 | Weather conditions | Label | Clear / Mostly clear / Partly cloudy / Cloudy / Fog / Drizzle / Rain / Snow / Thunderstorm | |
| 285 | Solar, icon | A11y | Sun / Moon | |
| 286 | Analog | A11y | Analog clock | |
| 287 | Date lines | Number | {Weekday}, {d} {Month} / {EEE} {MMM} | |
| 288 | Focus-style line, next event | Label | Next {time} {title} | |
| 289 | Focus-style line, task | Label | Task / Overdue | |
| 290 | Lines, meeting soon | Number | in {n} min | |
| 291 | Lines, pick up | Label | Pick up: {task} | |
| 292 | Event with no name | Label | (No title) | |
| 293 | One-time hint | Hint | Press and hold for options. | |
| 294 | After End focus | Status | Focus off for this session | |
| 295 | Session line | Number | Focus session: {n} minutes | |
| 296 | Notification strip | Number | {n} held · {n} through | |
| 297 | Notification strip | A11y | Show notification | |
| 298 | Notification strip overflow | Number | +{n} | |
| 299 | World clock, city | Label | {City} · {time} | |
| 300 | World cities (60+) | Label | Honolulu, Anchorage, Los Angeles, Vancouver, Phoenix, Denver, Chicago, Mexico City, New York, Toronto, Bogotá, Lima, Halifax, Caracas, Santiago, São Paulo, Buenos Aires, Reykjavik, Lisbon, London, Dublin, Casablanca, Lagos, Paris, Madrid, Amsterdam, Berlin, Rome, Zurich, Stockholm, Warsaw, Johannesburg, Cairo, Athens, Helsinki, Kyiv, Istanbul, Nairobi, Jerusalem, Moscow, Riyadh, Baghdad, Tehran, Dubai, Kabul, Karachi, Tashkent, Mumbai, Delhi, Bengaluru, Colombo, Kathmandu, Dhaka, Yangon, Bangkok, Ho Chi Minh City, Jakarta, Singapore, Kuala Lumpur, Hong Kong, Shanghai, Beijing, Taipei, Manila, Perth, Seoul, Tokyo, Adelaide, Brisbane, Sydney, Melbourne, Guam, Auckland, San Francisco, Seattle, Boston, Miami, Austin, Edmonton, Havana, Panama City, Montevideo, Accra, Addis Ababa, Algiers, Brussels, Vienna, Prague, Copenhagen, Oslo, Doha, Muscat, Baku, Almaty, Novosibirsk, Vladivostok, Suva | |
| 301 | Live pills | A11y | Open timer / Open focus session / Open now playing | |
| 302 | Live pills (bar) | Label | FOCUS / PLAYING | |
| 303 | Timer bar | Label | Timer | |
| 304 | Timer bar | A11y | Resume timer / Pause timer / Stop alarm / Cancel timer | |
| 305 | Focus bar | Label / A11y | Focus · Remove focus from the dock | |
| 306 | Now playing | A11y | Previous track / Pause / Play / Next track | |
| 307 | Photos page, empty | Empty | No photos yet | |
| 308 | Photos page, empty, button | Button | Choose photos | |
| 309 | Photos page, screensaver | Description | Add photos in the AuraDock app | |
| 310 | Photo caption | Label | {EEE d MMM} · {PLACE} | |
| 311 | Photo album | Label | Album | |

### 8a. Dock edit menu (long press)

| # | Place | Kind | Current text | Your text |
|---|---|---|---|---|
| 312 | Actions | Button | Exit dock / Start focus / End focus / Edit widgets / Timer | |
| 313 | Timer presets | Number | {n} min | |
| 314 | Timer presets note | Description | May ring a little late | |
| 315 | Back | Button | Back | |
| 316 | Top | Button | Done / Cancel | |
| 317 | Photos edit | Title | Photos | |
| 318 | Voice button | A11y | Ask the assistant | |

### 8b. Split dock (widgets)

| # | Place | Kind | Current text | Your text |
|---|---|---|---|---|
| 319 | Edit, stacks | Label | Left stack / Right stack | |
| 320 | Edit | Button | Add widget / Done | |
| 321 | Edit | Label | Showing now | |
| 322 | Edit | A11y | Drag to reorder {widget} / Remove {widget} | |
| 323 | Edit | Label | Smart Rotate | |
| 324 | Edit, picker | Title | Add widget · to the {left/right} stack | |
| 325 | Edit, picker | Status | Added | |
| 326 | Widget groups | Label | Time / Date / Info / Apps | |
| 327 | Widget names | Label | Dial / Bold time / Digital / Month / Big date / Up next / Weather / Now playing / Photo / Tasks / Focus / App widget | |
| 328 | Widget one-liners | Description | Analog clock / Giant two-tone digits / Time and date / This month at a glance / Today's date, large / Calendar / Now and today's range / Hides when nothing plays / A photo from your album / What is left today / This session, and what was held / Another app's widget | |
| 329 | Up next widget | Label | Up next / Nothing else today / in {n} min / in {n} h {n} min | |
| 330 | Tasks widget | Label | Today / All done / {n} left / Overdue · | |
| 331 | Tasks widget | A11y | Mark {task} as done | |
| 332 | Focus widget | Number | {n} held | |
| 333 | Stack dots | Label | Smart | |
| 334 | App widgets | Description | Open AuraDock to see this widget / This widget is no longer available / Open AuraDock to add app widgets / No app widgets on this phone | |
| 335 | Open another app | Button | Open | |

## 9. Notification capsule and call screen (Dock)

| # | Place | Kind | Current text | Your text |
|---|---|---|---|---|
| 336 | Capsule | Label | {App icon} {Sender} · {message text} · {time} | |
| 337 | Capsule, details view | Button | Open | |
| 338 | Ringing, subtitle | Label | Incoming call (hidden when that is all the phone app says) / what the phone app wrote | |
| 339 | Ringing, buttons | Button | Decline / Answer | |
| 340 | On a call, subtitle | Number | {m}:{ss} | |
| 341 | On a call, buttons | Button | Mute / Unmute / Speaker / End call | |
| 342 | Minimised call pill | A11y | Show call | |
| 343 | No-photo caller | Label | {initial} | |

## 10. System notifications (shade, outside the app)

| # | Place | Kind | Current text | Your text |
|---|---|---|---|---|
| 344 | Channel name | Label | Task reminders | |
| 345 | Channel description | Description | Tells you when a task with a time is due | |
| 346 | Task reminder | Title | Due {time} / Due now | |
| 347 | Channel name | Label | Focus | |
| 348 | Channel description | Description | Shows a running focus session, so you can end it from anywhere | |
| 349 | Focus notification | Title | Focus on · {n} min left | |
| 350 | Focus notification | Button | End focus | |
| 351 | Channel name | Label | Timer | |
| 352 | Channel description | Description | Shows a running timer, so you can pause or cancel it from anywhere | |
| 353 | Channel name | Label | Timer done | |
| 354 | Channel description | Description | Rings when a timer ends | |
| 355 | Timer notification | Title | Timer · {n} min timer | |
| 356 | Timer notification | Status | Paused · {time} left | |
| 357 | Timer notification | Button | Pause / Resume / Cancel | |
| 358 | Timer done | Title / Button | Timer done · Dismiss | |
| 359 | Old keep-alive channel (legacy strings, unused in 0.4.8) | Label | AuraDock Active · AuraDock is running · Dock mode is active | |

## 11. Other

| # | Place | Kind | Current text | Your text |
|---|---|---|---|---|
| 360 | Survey sheet (after 7 days, Home only) | Hint | Anything at all | |
| 361 | Survey sheet | Button | Not now | |
| 362 | Generic | Button | Continue (main activity) | |
| 363 | Voice / debug pages | — | Hidden debug page only; not for users | |

---

## How I'd read this table (not a decision, just where the weight is)

- **Descriptions** (about 100 rows) are where the app talks most. The densest are Settings (switch captions), permission sheets, onboarding, template cards, and the dock explainer.
- **Status words** such as Allowed / Not allowed / In use / Loading apps… repeat in many places and could share one wording.
- **Numbers** (n of 7, n selected, n held · n through, n min) are the part of the copy people glance at; the format is worth choosing once and reusing.
