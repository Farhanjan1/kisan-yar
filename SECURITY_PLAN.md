# Security Plan — Farm App (encrypted data, no hacking)

User requirement (2026-12-04): **saara data server par ENCRYPTED ho, koi hack na kar sake.**

## 1. Transport — HTTPS/TLS only
- `android:usesCleartextTraffic="false"` + `network_security_config.xml`: app kabhi HTTP par data nahi bhejegi, sirf HTTPS.
- Firebase endpoints (firestore.googleapis.com, storage) TLS 1.2+ par hain.
- OkHttp client sirf HTTPS URLs accept karega; certificate pinning Firebase/Google certs par (implementation ke waqt `CertificatePinner`).

## 2. Server storage — encrypted at rest + owner-only rules
- **Firebase Firestore**: Google server-side encryption (AES-256) by default.
- **Firestore Security Rules** (implement karte waqt `firestore.rules` mein):
  ```
  match /users/{userId}/{document=**} {
    allow read, write: if request.auth != null && request.auth.uid == userId;
  }
  ```
  Matlab: sirf wohi user apna data dekh/sakta hai jis ka `uid` match kare. Koi doosra user, yahan tak ke koi aur logged-in user, kisi aur ka data nahi khol sakta.
- **Firebase Storage (crop photos)**: same rule — `request.auth.uid == userId` wali path par hi read/write.
- **Field-level encryption (extra layer)**: sensitive fields — phone numbers, Udhar Khata amounts, partner shares — client par AES-256-GCM se encrypt karke bheje jayenge; key user ke Keystore se derived hogi. Server par data encrypted form mein store hoga, to agar koi server bhi hack kar le to bhi parh nahi sakega.

## 3. Phone (local) storage — encrypted
- **EncryptedSharedPreferences** (Jetpack Security, AES-256-GCM + Android Keystore): PIN, tokens, DB key yahin.
- **Local DB**: Room + SQLCipher — poori database file disk par encrypted. Key Keystore mein, kabhi plaintext file mein nahi.
- `android:allowBackup="false"`: koi backup app data ko bahar nahi nikaal sakta.
- **App lock**: PIN / fingerprint (BiometricPrompt) — app kholte hi lock.

## 4. Login
- Firebase Auth (phone OTP ya Google sign-in). Bina login ke data sync nahi.
- Har request mein Firebase ID token; server rules `request.auth.uid` check karti hain.

## 5. Kya NAHI karna
- Koi password / API key / token code mein hardcode nahi.
- Koi data third-party APK-builder site ya kisi aur server par upload nahi.
- Debug build mein bhi logging mein personal data (naam, phone, rakam) print nahi.

## Status
- Skeleton mein: manifest flags, network-security-config, EncryptedSharedPreferences + SQLCipher dependencies tayyar.
- Firestore rules + field-level encryption: full UI implementation ke saath likhe jayenge.
