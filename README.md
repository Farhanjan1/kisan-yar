# Kisan Yar — Native Android Studio Project (Kotlin)

Farm management app for a Pakistani farmer. **The UI matches the user's
own reference screenshots exactly** — see
`../goals/farm-management-app/designs/user-reference/`:

| Screen | Reference | Implementation |
|---|---|---|
| Home / Sabziyan list | `01-home-sabziyan.webp` — Ch. Ahmed Farm, solid green header with profile photo, pill tabs Sabziyan / Udhar Khata / Tubewell / Calendar, photo cards with Harvested + Profit pill, bottom nav Home / Fields / Ledger / Profile | `ui/CropScreens.kt` `CropListScreen`, `ui/Common.kt` `RefProfileHeader` + `PillTabs` + `ProfitPill` |
| Vegetable & Partner Details | `02-vegetable-partner.webp` — big tomato photo, Save/Delete, sowing date + crop age + Plot B-3, Ledger PKR rows, Partner Ahmed Khan 50%, Automatic Split Rs 12,500 / Rs 12,500 | `ui/CropScreens.kt` `CropDetailScreen` |
| Dashboard | `04-dashboard-muhammad-ali.webp` — Muhammad Ali / Ali Farm Kasur, rounded bright-green header card, Total Profit / Expense / Sales cards, Recent Activity with sold kg @ Rs/kg | `ui/HomeScreens.kt` `HomeScreen`, `DashboardHeaderCard`, `RefStatCard` |
| Language & Currency | `05-language-currency-theme.webp` — Saraiki selected, Punjabi / Urdu / Roman Urdu, PKR Profit/Expense cards, 5 theme colour circles, Save Changes, Kisan Yar • v1.2.0 | `ui/MoreScreens.kt` `SettingsScreen` |

First run seeds the reference demo data (Tomato Cherry Tomato Plot B-3,
Onion, Wheat, Potato + Ahmed Khan partner 50% + tubewell + reminders).
Every seeded row is editable and deletable like a user-entered row; the
user replaces it with real entries in Profile / Add Entry.

## Features (final spec)
`../goals/farm-management-app/designs/farm-app-v3-spec-list.md` — Sabziyan
(photo/name/date, khad/pani/kharcha/munafa per sabzi), Hissedar/Partner
25/50/75/100% auto-split, Udhar Khata, Tubewell auto-bill per hour,
Punjabi desi calendar (crop auto-added with ✅ tick), reminders + auto
calendar sync, live farm location, Firebase backup, theme/dark mode,
PIN/fingerprint, dashboard + PDF/Excel reports, mandi rate, weather,
mazdoor, tractor, stock, spray, aarrhti, family roles, zameen record,
fasal doctor. Every entry: Edit + Delete (with confirmation).
Security: see `docs/SECURITY_PLAN.md` (HTTPS-only, encrypted server +
local storage, EncryptedSharedPreferences PIN).

## Build locally (Android Studio)
Open this folder in Android Studio → Run. Or from the command line:
```
export JAVA_HOME=$HOME/workspace/jdk17
export ANDROID_HOME=$HOME/workspace/android-sdk
./gradlew assembleDebug
```
- JDK Temurin 17, SDK API 34, Gradle 8.7, AGP 8.5.2, Kotlin 1.9.24,
  minSdk 24, targetSdk 34, versionName 1.2.0 (versionCode 12).

## Build the APK on GitHub Actions
Push to `main` on GitHub (`Farhanjan1/farm-management-app`) and the
workflow `.github/workflows/build-apk.yml` builds the debug APK and
publishes it as a GitHub Release asset — that release page is the direct
download link for the user.

## Status — REFERENCE DESIGN LIVE (2026-12-04)
MainActivity launches the real Compose app: bottom nav Home / Fields /
Ledger / Profile (screenshot 01), Home dashboard (screenshot 04),
Vegetable & Partner Details (screenshot 02), Language & Currency
(screenshot 05). All features from the final spec are implemented.
