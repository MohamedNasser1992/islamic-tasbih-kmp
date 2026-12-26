# مسبحة و عبادة — Tasbih & Worship (Android)

An accessibility-first, privacy-respecting Islamic Tasbih, Adhkar, Prayer Times, Adhan Notifications, Qibla Compass, and Hijri Calendar Android application built with Kotlin, Jetpack Compose, and Material 3.

## Features

1. **Tasbih Counter (`التسبيح`)**:
   - Large circular tap target (`160dp–260dp` diameter) with animated progress ring (animations disabled cleanly in Enhanced Accessibility Mode).
   - Haptic feedback (`HapticFeedbackType.LongPress`, or stronger `VibrationEffect` pulse in Enhanced Accessibility Mode) on each tap and double-pulse celebration on goal completion without blocking further counting — toggleable in Settings (`الاهتزاز عند التسبيح` / `HAPTICS_ENABLED`), with zero haptic/vibrator invocations when OFF while `LiveRegionMode.Polite` count announcements stay active.
   - Optional low-latency `SoundPool` click sound (`res/raw/tasbih_click.wav`), toggleable from the top bar or Settings.
   - Daily goal configurable from `1` to `999`, persisted across restarts via Room (`tasbih_state`).
   - Confirmation dialog before resetting when count > 0, plus a custom TalkBack accessibility action (`إعادة تعيين`).

2. **Welcome Screen (`شاشة الترحيب`)**:
   - Shown on launch before the Tasbih screen with splash-safe state loading (no flicker), displaying the app crest logo, name, greeting (`بسم الله الرحمن الرحيم`), `ابدأ` (Start), `الإعدادات` (Settings), and a `"لا تُظهر هذه الشاشة مرة أخرى"` checkbox persisted via DataStore (`welcome_shown_permanently`).
   - Re-enableable at any time via **Settings → إمكانية الوصول → إظهار شاشة الترحيب**.

3. **TalkBack & Accessibility Controls (`إمكانية الوصول`)**:
   - **Live TalkBack Status Detection**: Automatically detects active system TalkBack (`AccessibilityManager.isTouchExplorationEnabled`) and displays a non-dismissible status banner (`"TalkBack مفعّل حالياً في النظام"`) when enabled.
   - **Enhanced Accessibility Mode (`accessibility_mode`)**: Defaults to ON when TalkBack is active and can be toggled manually in Settings; scales minimum touch targets from `48.dp` to `64.dp`, disables non-essential animations, strengthens tap haptics (when haptics are enabled), adds remaining-count descriptions on the Tasbih counter, and adds confirmation dialogs before destructive Adhkar deletes/resets.
   - **System TalkBack Shortcut & Guide**: Includes a button launching Android's Accessibility Settings (`Settings.ACTION_ACCESSIBILITY_SETTINGS`) with an explanatory note, plus a step-by-step TalkBack setup instructions dialog (respecting Google Play policy without attempting to toggle system TalkBack programmatically).

4. **User-Defined & Built-in Adhkar (`الأذكار`)**:
   - Pre-populated authentic morning, evening, and general adhkar (`BuiltInAdhkar.kt`).
   - Create, edit (long-press or overflow menu), reset progress, and delete (swipe-to-dismiss or overflow menu with immediate Undo snackbar; extra confirmation dialogs in Enhanced Accessibility Mode).
   - Selecting any dhikr sets it as active on the Tasbih screen with independent persisted progress.

5. **Prayer Times & 5-Prayer Tracking (`مواقيت الصلاة والتتبع`)**:
   - Powered by the free [AlAdhan API](https://api.aladhan.com) (`v1/timings` and `v1/timingsByCity`) via Retrofit + OkHttp.
   - Displays Fajr, Sunrise, Dhuhr, Asr, Maghrib, and Isha with next-prayer highlighting and live minute-by-minute countdown (including after-Isha rollover to tomorrow's Fajr).
   - Calculation method selector: Auto (by location), Umm al-Qura (Makkah), Muslim World League, Egyptian General Authority, Karachi, and ISNA.
   - Offline caching in Room (`cached_prayer_times`) showing `"آخر تحديث"` and a retry banner when offline, plus a built-in searchable city picker fallback when location is denied or unavailable.
   - **Daily 5-Prayer Tracker**: Today card (`"صلاتك اليوم X / 5"` + `"< التقرير"` shortcut + location & calculation method subtitle + 5 horizontal circular indicators for الفجر، الظهر، العصر، المغرب، العشاء) stored in Room (`prayer_logs`). Tapping any circle highlights it in gold and reveals `"✓ صليت"`, `"✕ فاتتني"`, and an integrated `"قضاء"` option, plus date navigation for past days.
   - **Weekly & Monthly Summary (`ملخص التتبع`)**: Dedicated summary tab displaying completion rate, on-time/qada/missed totals, full-day (`5/5`) streak counter, per-prayer progress breakdown across all 5 main prayers, and tappable daily logs for both Weekly (`أسبوعي`) and Monthly (`شهري`) periods.

6. **Adhan & +30-Min Prayer Tracking Notifications (`التنبيه الصوتي والاهتزاز`)**:
   - **Dedicated Alarm-Stream Foreground Player (`AdhanPlaybackService`)**: Plays Adhan audio through `MediaPlayer` with `AudioAttributes.USAGE_ALARM` and transient Alarm audio focus for reliable audibility across stock Android and aggressive OEMs (including Xiaomi MIUI), displaying an immediate `"إيقاف الأذان"` ("Stop Adhan") button and swipe-to-stop handling directly on the notification.
   - **Selectable Adhan Sound (`ADHAN_SOUND_OPTION`)**: Choose between **Authentic Muezzin Adhan** (`res/raw/adhan_voice.mp3`, Public Domain Mark 1.0 by Nasser al-Qatami via Archive.org `adhan.notifications`) or **Short Chime** (`res/raw/adhan_short.wav`, peak-normalized CC0 Hijaz chime).
   - **One `NotificationChannel` per obligatory prayer** (`prayer_fajr_v2`..`prayer_isha_v2`, replacing deprecated `v1` channels cleanly) with `IMPORTANCE_HIGH` heads-up display and vibration pattern `longArrayOf(0, 500, 300, 500)`, plus `prayer_adhan_fallback_v2` if OS battery saver blocks background FGS start. Using per-prayer channels lets users toggle Fajr individually in system settings without muting Dhuhr/Asr/Maghrib/Isha.
   - **Half-Hour (+30 min) Prayer Tracking Reminders**: Dedicated channel `prayer_tracking_reminder_v1` scheduled 30 minutes after each of the 5 obligatory prayers (`requestCode = 2001..2005`). Smartly skips firing if the user already logged that prayer, includes a direct `"صُلّيت في وقتها ✓"` notification action (`ACTION_MARK_PRAYER_LOGGED`), and is independently toggleable in Settings (`PRAYER_TRACKING_REMINDER_ENABLED`).
   - Scheduled with `AlarmManager.setExactAndAllowWhileIdle` (with graceful fallback to `setAndAllowWhileIdle` if `SCHEDULE_EXACT_ALARM` is denied on Android 12+), and reschedules cached alarms automatically on app startup (`TasbihApplication`) as well as reboot/time changes (`BootReceiver`).

7. **The Holy Quran (`المصحف الشريف`)**:
   - Complete 114 Surahs, 30 Juz, 604 Madinah Mushaf pages, and 6,236 Ayahs sourced verbatim unmodified from the **King Fahd Glorious Quran Printing Complex (`qurancomplex.gov.sa`) — Hafs 'an 'Asim v18** (`assets/quran/kfgqpc_hafs_v18.json` + official `res/font/kfgqpc_hafs_v18.ttf` Uthmanic typeface).
   - Verified at runtime via SHA-256 checksum comparison (`5d8bb91726e482839d0057633cb1973031e4d706fa9604eea5e08892f20ba140`), with an in-app **Official Source & Integrity** dialog showing authority attribution and optional live HTTPS parity check against `api.quran.com/api/v4/`.
   - **Reading View Options (`خيارات العرض`)**: Switch between **604-Page Madinah Mushaf view** and **Verse-by-Verse Surah list view**, 4 reading themes (`ورق المصحف` Classic Cream, `فاتح` Light, `بني هادئ` Sepia, `ليلي` Night), script toggle (`الرسم العثماني KFGQPC` vs `الإملائي المبسّط`), adjustable font size (`18sp–38sp`), 3 line-spacing levels, focused fullscreen read mode, searchable Surah/Verse/Page index, Room bookmarks (`quran_bookmarks`), and automatic resume position (`DataStore`).

8. **Qibla Direction & Hijri Calendar (`المزيد ← القبلة والهجري`)**:
   - Accessible from the `المزيد` (`More`) tab hub (` اتجاه القبلة` & `التقويم الهجري`) while maintaining direct `NavHost` routes.
   - Qibla custom Compose `Canvas` compass (`Sensor.TYPE_ROTATION_VECTOR`) with great-circle bearing toward Kaaba (`21.4225° N, 39.8262° E`), calibration hint, text fallback, and throttled `LiveRegionMode.Polite` turn-by-turn guidance.
   - Umm al-Qura Hijri conversion (`HijrahChronology`) + Kuwaiti tabular fallback and `-2..+2` manual correction persisted in DataStore (`hijri_day_offset`).

9. **Home Screen Widgets (`الأدوات المصغّرة - Widgets`)**:
   - **Prayer Times Widget (`PrayerTimesWidgetProvider`)**: Resizable emerald-and-gold card displaying the next upcoming prayer with live countdown, city & Hijri date, highlighted upcoming prayer pill among the 5 obligatory prayers, one-tap refresh button, and tap-to-open navigation directly into `PrayerTimesScreen`.
   - **Standalone Tasbih Widget (`TasbihWidgetProvider`)**: Resizable 2×2 interactive Tasbih orb displaying the active Dhikr (or Free Tasbih), cumulative today count, circular golden progress ring, direct `+1` home-screen increment (respecting haptic settings), Reset action, and instant two-way Room sync with the app.

10. **Localization & Privacy**:
   - Arabic RTL primary (`res/values/strings.xml`) and English secondary (`res/values-en/strings.xml`), with in-app language switcher (`AppCompatDelegate.setApplicationLocales`). Quran verses enforce RTL direction regardless of app locale.
   - Zero ads, zero analytics, zero tracking. Only `ACCESS_COARSE_LOCATION` is requested (never `ACCESS_FINE_LOCATION`), and no GPS history is persisted.

## Architecture & Tech Stack

- **Pattern**: MVVM + Repository + Domain UseCases (`StateFlow` + Coroutines)
- **DI**: Hilt (`di/AppModule.kt`) — chosen to cleanly manage Room DAOs, DataStore, Retrofit, `AlarmManager`, `BroadcastReceiver` EntryPoints, and Compose `hiltViewModel()` integration.
- **Min / Target SDK**: `minSdk = 24` (Android 7.0+), `compileSdk = 35`, `targetSdk = 35`.

## Build Instructions

- **Android Studio**: Android Studio 2026.1+ (or Ladybug/Meerkat+)
- **JDK**: JDK 17 or JDK 21 (Gradle 8.11.1 does **not** support JDK 25; use Android Studio's bundled JBR 21 if a newer system JDK is active on `PATH`).
- **Android SDK**: Platform 35, Build-Tools 34.0.0+.
- **Build & Test via CLI**:
  ```bash
  ./gradlew assembleDebug
  ./gradlew testDebugUnitTest
  ```

## How to Replace the Bundled Adhan Sound

The project bundles two Public Domain / CC0 Adhan audio files (protected from resource shrinking via `app/src/main/res/raw/keep.xml`):
- `app/src/main/res/raw/adhan_voice.mp3`: Muezzin Adhan recitation by Nasser al-Qatami (Public Domain Mark 1.0, sourced from Archive.org `adhan.notifications`, stripped of embedded album-art tags).
- `app/src/main/res/raw/adhan_short.wav`: CC0 synthesized Hijaz-maqam chime (peak-normalized to ~92%).

To use your own Adhan audio file (`.mp3`, `.ogg`, or `.wav`):
1. Replace `app/src/main/res/raw/adhan_voice.mp3` (or `adhan_short.wav`) keeping lowercase filename `adhan_voice` / `adhan_short`.
2. **Important (Android 8.0+ Channel Immutability)**: Fallback NotificationChannel sounds remain immutable once created on Android 8.0+. Bump `PrayerName.channelId` (`prayer_*_v2` -> `prayer_*_v3`) or `FALLBACK_ADHAN_CHANNEL_ID` and list the previous IDs in `DEPRECATED_CHANNEL_IDS` inside `notification/PrayerNotificationChannel.kt` so Android cleans up old channels automatically.

## Known Limitations

- **Exact Alarms & Doze / OEM Battery Savers**: On Android 12+, if the user denies `SCHEDULE_EXACT_ALARM`, the app falls back to `setAndAllowWhileIdle`, which may deliver prayer alerts a few minutes after the exact time. Aggressive OEM background killers (e.g. MIUI/HyperOS) may also delay alarms unless battery optimization is exempted.
- **Emulator Limitations**: Android emulators lack real geomagnetic compass sensors (`TYPE_ROTATION_VECTOR` may be absent or static unless simulated via Extended Controls -> Virtual Sensors).
- **Offline Prayer Times**: If the app has never fetched prayer times before losing internet connectivity, it prompts the user to connect and retry or select a fallback city once online.

## Accessibility & Verification Notes

### Implemented Accessibility Features
- **TalkBack & Screen Readers**:
  - `TasbihCounter` merges internal count text out of the semantics tree (`clearAndSetSemantics`) and exposes a single unified `Role.Button` node with dynamic `contentDescription` (`"العدد الحالي: …، الهدف: …"`), `LiveRegionMode.Polite` increment announcements, and a `CustomAccessibilityAction` (`إعادة تعيين`) for resetting without leaving the counter.
  - `PrayerTimeRow`, `DhikrRowCard`, `HijriCalendarScreen` date card, and `SettingsScreen` switch rows use `semantics(mergeDescendants = true)` or `Modifier.toggleable` so each logical item is one TalkBack focus stop.
  - Screen titles, dialog titles, and settings section headers are marked with `Modifier.semantics { heading() }`.
  - `QiblaScreen` renders bearing/heading prominently as text and announces turn-by-turn direction changes `> 5°` via `LiveRegionMode.Polite` (throttled to avoid speech flooding).
- **Touch Targets & Font Scaling**:
  - All interactive controls use `>= 48.dp` minimum touch targets (`160.dp–260.dp` for the primary counter circle).
  - Typography uses `sp` with generous line heights for Arabic tashkeel; screens use `verticalScroll`, `LazyColumn`, and `FlowRow` to prevent clipping up to 200% font scale.

### Verified in Latest Session
- `./gradlew.bat assembleDebug --offline --no-daemon`: **Passed** (`IslamicTasbih-debug.apk` / `app/build/outputs/apk/debug/app-debug.apk`, `24,937,934` bytes).
- `./gradlew.bat testDebugUnitTest --offline --no-daemon`: **Passed** (`25` unit tests across `8` suites: `ArabicFormatterTest` (2), `HijriConverterTest` (3), `NewFeaturesContractTest` (3), `PrayerTimeParserTest` (3), `PrayerTrackingCalculatorTest` (3), `QiblaCalculatorTest` (7), `QuranDataParserTest` (3), `WidgetContractTest` (1) — `0` failures, `0` skipped, `0` errors).
- **Emulator Home Screen Widgets Verification (`Pixel_10_Pro_XL`, Android API 37, `emulator-5554`)**:
  - Verified both **Prayer Times Widget** (`4×2`) and **Tasbih Counter Widget** (`2×2`) inside Android's system Widget Picker (`previewLayout` & Rub el Hizb app icon) and placed live on Pixel Launcher Home Screen (`0` `InflateException` / `logcat` errors).
  - Verified **Prayer Times Widget** displaying live Makkah prayer times (`٠٤:٥٩`, `١١:٥٨`, `١٥:١٤`, `١٧:٤٠`, `١٩:١٠`), live countdown (`"الصلاة القادمة: الفجر • بعد ١ س ٥٤ د"` -> `٥٣ د`), gold pill highlight on upcoming prayer, Hijri date (`١٣ رَجَب ١٤٤٨ هـ`), Refresh action, and tap-to-open `PrayerTimesScreen`.
  - Verified **Tasbih Counter Widget** live home-screen `+1` increments synced from `١` -> `١٧` with circular golden progress ring fill, dynamic TalkBack `contentDescription`, and explicit `widget_tasbih_reset_btn` resetting counter cleanly back to `٠`.
- **Previous Session Checks Preserved**:
  - Verified `AdhanPlaybackService` (`USAGE_ALARM`, `STREAM_ALARM` `volume=1.0`) on `Xiaomi 22101320G` Android 12 and `Pixel_10_Pro_XL` API 37, plus Today Prayer Tracker card (`Light`/`Dark`/`200%`), About Developer + Sadaqah Jariyah card.
- **Pending Hardware Sensor Note**:
  - Real hardware compass `TYPE_ROTATION_VECTOR` movement should be checked physically on-device (emulators use static/virtual sensors).
  - `connectedDebugAndroidTest` (`TasbihAccessibilityTest`) requires an API <=35 target/emulator or upgraded Espresso runner (`Espresso 3.6.1` throws `NoSuchMethodException: InputManager.getInstance()` on Android API 37).


