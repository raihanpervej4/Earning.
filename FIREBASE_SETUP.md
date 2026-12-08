# FF Rewards — Firebase Backend, Admin & APK Build Guide

**Developer:** Raihan Sir  
**Package ID:** `com.aistudio.ffrewards.k7m9px`  
**Firestore Named Database:** `ai-studio-android-ffreward-5ece2c1c-c1df-4b54-92af-f39a8716f05d`

---

## 1. Firebase Provisioning & Authentication Setup

Cloud Firestore and Google Sign-In (Jetpack Credential Manager) are already provisioned for this project via `app/google-services.json` and `app/src/main/res/values/firebase_applet_config.xml`.

- **Google Sign-In:** Enabled automatically with debug SHA-1/SHA-256 registered.
- **Optional Additional Providers (Firebase Console):** If you also want Email/Password signup/login or Firebase Cloud Messaging (FCM) push notifications in production, open the [Firebase Console](https://console.firebase.google.com/) -> **Authentication -> Sign-in method** to enable Email/Password, and **App Check** to register Play Integrity for your release signing key.

---

## 2. Administrator Setup (No Hardcoded Credentials)

Admin privileges are verified server-side via Firestore Security Rules (`firestore.rules`) and the `admins/{uid}` collection:

1. **Initial Developer Admin:** Sign in with your verified Google account (`raihanpervej7@gmail.com`). The Admin Panel icon automatically appears in the Home header and Profile screen.
2. **Initialize Platform Catalog & Config:** Open **Admin Panel -> Overview** and tap **Initialize Default Catalog & Config** once to populate:
   - `spin_config/default` (3 free spins/day resetting at 12:00 AM IST)
   - `admin_settings/app_config` (feature toggles, maintenance mode, emergency stop)
   - `rewards/*` (Free Fire Diamonds, Weekly/Monthly Memberships, Google Play Gift Cards)
   - `tasks/*` (Daily, Special, and Custom tasks)
   - `admins/{uid}` registry record
3. **Add Additional Admins & Custom Claims:** Deploy `/functions/index.js` with `ADMIN_EMAIL` configured as a Firebase Secret/Environment Variable and invoke `grantAdminRole({ targetEmail })` to assign Firebase Auth custom claim `{ admin: true }` and create an `admins/{uid}` record.

---

## 3. Cloud Firestore Database Structure

All collections are defined in `/firebase-blueprint.json` and protected by zero-trust rules in `/firestore.rules`:

| Collection | Purpose | Access Control |
|---|---|---|
| `admins/{uid}` | Trusted Admin UID registry | Admin read/write; self `get` |
| `users/{uid}` | User profiles, FF UID, spin/check-in state | Strictly Owner or Admin (PII isolated) |
| `wallets/{uid}` | Available, earned, redeemed, pending, verified coins | Strictly Owner or Admin; atomic bounded updates |
| `transactions/{txId}` | Immutable financial ledger (`SPIN`, `CHECKIN`, `REFERRAL`, `TASK`, `REDEEM_HOLD`, `REDEEM_REFUND`, `ADMIN_PROMO`, `ADMIN_DEDUCT`) | Owner filtered list (`userId == uid`) or Admin |
| `spin_config/default` | Daily spin limit, enabled toggle, segments & weights | Signed-in `get`; Admin write |
| `spin_history/{uid}_{date}_{n}` | Deterministic spin logs preventing duplicates | Owner filtered list or Admin |
| `daily_checkins/{uid}_{date}` | Deterministic daily check-in claims | Owner filtered list or Admin |
| `referrals/{referredUid}` | Anti-fraud 1-per-user verified referral records | Referrer/Referred filtered list or Admin |
| `referral_codes/{code}` | Non-PII code-to-UID lookup | Signed-in `get`; owner create |
| `tasks/{taskId}` | Daily, Special, Custom admin tasks | Active tasks list; Admin CRUD |
| `task_completions/{id}` | Deterministic completion proofs | Owner filtered list or Admin |
| `rewards/{rewardId}` | Free Fire & Google Play Redeem Store catalog | Available rewards list; Admin CRUD |
| `redeem_requests/{reqId}` | Atomic coin-reserved redemption requests | Owner filtered list or Admin fulfillment |
| `leaderboard_daily` / `weekly` / `monthly` / `all_time` | Top 100 verified winners (excludes promo, refunds & reversed tx) | Non-excluded list; Admin moderation & reset |
| `admin_settings/app_config` | Maintenance mode, emergency stop, feature switches | Signed-in `get`; Admin write |
| `notifications/{id}` | Broadcast announcements & reward updates | `targetUserId in ['ALL', uid]` or Admin |
| `audit_logs/{id}` | Immutable admin action log | Admin only (create/read, never update/delete) |

---

## 4. Deploying Cloud Functions & Rules

```bash
# Deploy Firestore security rules
firebase deploy --only firestore:rules

# Deploy Gen 2 Cloud Functions
cd functions && npm install && cd ..
firebase deploy --only functions
```

---

## 5. Building the Android APK / AAB

```bash
# Build Debug APK
./gradlew :app:assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk

# Build Release APK / Play Store AAB (requires release signing env vars)
./gradlew :app:assembleRelease
./gradlew :app:bundleRelease
```
