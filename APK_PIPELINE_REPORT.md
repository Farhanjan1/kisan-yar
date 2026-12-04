# APK Build Pipeline — Report (2026-12-04)

Prepared in parallel while the web app (artifact `farm-management-app-2`) is
still building. **Final farm-app APK NOT built yet** — waiting for the web
app design/features to be final, per instructions.

## 1. Environment (checked)
- OS: Ubuntu 24.04.5 LTS, x86_64, 4 CPUs
- Node v24.22.1, npm 10.9.4 — present
- Java: NOT installed at start — installed below
- Disk: 150G total, **141G free** — no problem
- RAM: 7.7 Gi total, only **~400 MB–1.2 GB available** at check time
  (7.1G used by other processes), 1G swap (582 MB free). **RAM is the main risk.**
- `sudo` works (running as root). `apt-get update` is extremely slow here
  (apt lists were empty; update ran >6 min with no output) — abandoned apt,
  used direct downloads instead (Adoptium/Google CDNs are fast: ~15–45 MB/s).

## 2. Installed toolchain (all under home, persistent)
| Tool | Version | Path |
|---|---|---|
| JDK (Temurin) | OpenJDK **17.0.21.1+2** | `~/workspace/jdk17` (`bin/java`, `bin/javac`) |
| Android cmdline-tools | latest (build 11076708) | `~/workspace/android-sdk/cmdline-tools/latest` |
| platform-tools (adb) | **37.0.3** | `~/workspace/android-sdk/platform-tools` (`adb version` OK) |
| Android platform | API **34**, ext level 12 (SHA1 verified vs repo XML) | `~/workspace/android-sdk/platforms/android-34` (`android.jar`, `sdk=34`) |
| Build-tools | **34.0.0** (aapt2 2.19, d8, zipalign, apksigner) | `~/workspace/android-sdk/build-tools/34.0.0` |
| Gradle | **8.7** | `~/workspace/gradle` (`bin/gradle --version` OK) |
| SDK licenses | accepted (hashes written) | `~/workspace/android-sdk/licenses/android-sdk-license` |

Total footprint: SDK 446 MB + JDK 319 MB + Gradle 143 MB + downloads 588 MB.
Downloads used: Adoptium API for JDK, dl.google.com for cmdline-tools /
platform-tools / build-tools / platform (URLs taken from
`repository2-1.xml`, platform SHA1 verified).

## 3. Test build result
### 3a. Gradle build — FAILED (hard blocker, root-caused)
`gradle assembleDebug` (and even `gradle help`) fails in ~11 s:
`DaemonConnectionException: Could not receive a message from the daemon`
+ `IllegalArgumentException: Unexpected type tag 109 found`.

Root cause (proven with a Java socket test): **this VM's sandbox
intercepts Java TCP connections** — a raw Java `Socket` to 127.0.0.1
receives the sandbox policy message starting with `muse: Other TCP
connections is turned off…` (`m` = 0x6D = type tag 109) instead of the
real bytes. Python-to-Python loopback and curl work fine; only Java
networking is intercepted. Consequences:
- Gradle daemon protocol (Java TCP over loopback) **cannot work in this VM**.
- `sdkmanager` (Java HTTPS through the egress proxy) fails the same way
  (`NoSuchElementException` in `HttpURLConnection.doTunneling`) — worked
  around by downloading SDK packages directly with curl.
- Adding swap did NOT help: `swapon` → `Operation not permitted`.
- Gradle also reads `/root/.gradle` (Java `user.home` for root), NOT
  `/home/hatch/.gradle` — proxy settings written to the latter were never
  read. (Moot while the daemon is blocked.)

### 3b. Manual toolchain build — SUCCEEDED (hello-world APK)
Built without Gradle using aapt2 + javac + d8 + zipalign + apksigner
(script: `/tmp/helloworld-build.sh`, ~6 s):
- `docs/hello-test.apk` (13 KB, package `com.example.hello`, compileSdk 34)
- `apksigner verify`: **v1/v2/v3 schemes = true**, 1 signer
- `aapt2 dump badging`: package + launchable activity correct
- This proves the Android SDK toolchain itself works here; only Java
  networking (Gradle daemon / sdkmanager) is blocked.

## 4. Native Android Studio project (user's requirement)
User: app must be built in Android Studio like professional app makers do —
**proper native project, not a Capacitor/TWA wrapper** (those are backup only).
Skeleton ready at `~/workspace/farm-app-android/`:
- Gradle 8.7, AGP 8.5.2, Kotlin 1.9.24, Compose + Material 3,
  `minSdk 24 / targetSdk 34 / compileSdk 34`, package `pk.farmapp`
- `settings.gradle.kts`, root + app `build.gradle.kts`,
  `app/src/main/AndroidManifest.xml` (HTTPS-only, no cleartext, no backup),
  `MainActivity.kt` (skeleton), `FarmApp.kt`, VIP theme
  (deep green `#0B6B3A` + gold `#C9A227`), `network_security_config.xml`,
  `file_paths.xml`, placeholder launcher icons, ProGuard rules
- `docs/SECURITY_PLAN.md` — user's encryption requirement:
  HTTPS/TLS only, Firestore rules owner-only (`request.auth.uid == userId`),
  field-level AES-256-GCM for sensitive fields, EncryptedSharedPreferences
  + SQLCipher local DB, PIN/fingerprint lock, no secrets in code.
- Firebase plugin/deps are commented out until a real Firebase project +
  `google-services.json` exists (the plugin fails the build without it).

## 5. Recommendation — fastest reliable APK route
1. **Android Studio on a real machine (first choice, user's ask).**
   Open `~/workspace/farm-app-android/` in Android Studio → Build →
   Build App Bundle(s)/APK(s). This is the standard professional route;
   Gradle works normally there. Needs the Firebase `google-services.json`
   for the release build.
2. **GitHub Actions CI (best remote option from this VM).** Push the
   project to the user's GitHub repo; a workflow with `setup-java` +
   Android SDK builds the APK and stores it as an artifact to download.
   Only git/curl are needed here, so the sandbox Java-network block does
   not apply. (Not an APK-builder website; no app data leaves the repo.)
3. **Manual aapt2 + d8 + apksigner here (emergency fallback only).**
   Proven for hello-world, but NOT practical for the full Compose app
   (Compose compiler plugin, AAR dependency resolution, R classes) —
   would force a rewrite to plain Views/WebView. Do not use for the farm app.
4. **Capacitor / TWA / Bubblewrap — backup only.** User explicitly wants
   native Android Studio; keep these as fallback if native proves impossible.

## 6. What is still missing before the final APK
- Web app (`farm-management-app-2`) design/features final → implement the
  real Compose UI in `farm-app-android` (Sabziyan, Hissedar, Udhar Khata,
  Tubewell, Desi Calendar, Reminders, Location, Settings — spec:
  `../goals/farm-management-app/designs/farm-app-v3-spec-list.md`)
- Firebase project + `google-services.json` (+ Firestore rules from
  `docs/SECURITY_PLAN.md`) — needs the user's Google account
- Release signing keystore (debug keystore was used only for the test APK)
- Then build the APK via route 1 or 2 above and hand the user the file
  for direct install on his Android phone.
