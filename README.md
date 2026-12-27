# Barcelona FC — Android Home-Screen Widget Project

Ready-to-build Android Kotlin project (`minSdk 24`, `targetSdk 34`) featuring the **Barcelona FC** match widget and embedded Match Center WebView.

## What the widget does
- **Pre-match (`now < kickoff`)**: Shows opponent, competition, kickoff date & time in **IST (`Asia/Kolkata`)**, venue, and a live countdown timer using Android's battery-efficient native `Chronometer`.
  - *Note:* When kickoff is more than 24 hours away, Android's `Chronometer` counts down in `HHH:MM:SS` format automatically without needing per-second background alarms.
- **During match (`kickoff` to `kickoff + 2h`)**: Automatically switches to a `LIVE` state via `AlarmManager`.
- **24-hour post-match result hold (`kickoff + 2h` to `kickoff + 26h`)**: Displays the final score (`FT · WIN/DRAW/LOSS`) and shows how many hours remain before switching.
- **Auto-rollover (`> kickoff + 26h`)**: Automatically advances to the next upcoming fixture on the schedule.
- **Tap anywhere on the widget**: A `PendingIntent` on the root widget layout (`R.id.widget_root`) launches `MainActivity` with `barcelonafc://match?id=<matchId>`, opening `assets/barcelona_fc.html?match=<matchId>` directly to that match display.

## How to install on your Android phone
1. Open `/home/antigravity/barcelona_fc_widget` in **Android Studio** (allow Gradle to sync).
2. Connect your Android phone (USB debugging on) or click **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
3. Install the app on your phone.
4. Long-press your Android home screen → **Widgets** → **Barcelona FC** → drag onto your home screen (resizable `4×1` or `4×2`).

## Updating scores / live data automatically
Right now `app/src/main/assets/fixtures.json` contains the verified 2026–27 Barcelona FC fixture snapshot through **27 Dec 2026**. To pull live real-time scores automatically after every match:
- Add a periodic `WorkManager` job fetching a football API (e.g., `football-data.org` or `API-Football`) or your own hosted JSON endpoint, save the updated JSON to internal storage, and call `BarcelonaWidgetProvider.updateAllWidgets(context)`.
- Grant the optional *Alarms & Reminders* permission on Android 12+ if you want exact-to-the-second kickoff/FT transitions (otherwise the widget falls back safely to `setAndAllowWhileIdle`).
