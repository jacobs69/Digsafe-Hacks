# DigSafe

**One Road • One Plan • One Dig**

DigSafe is an Android application built with Kotlin, Jetpack Compose, and Firebase for coordinating urban road excavation across Mumbai's utility agencies, municipal officials, auditors, traffic police, and citizens.

Repeated road digging often happens because water, electricity, gas, telecom, and sewerage agencies plan excavations independently on the same corridor. DigSafe brings corridor mapping, overlap conflict detection, joint work scheduling, contract accountability, restoration verification, traffic diversion simulation, and citizen reporting into one role-scoped workspace.

---

## Core Capabilities

- **Corridor GIS Map** — Interactive OpenStreetMap-backed view of Mumbai corridors (Western, Central, and Harbour Lines) showing active excavations, upcoming works, surface condition, repeat-excavation hotspots, and detected overlaps.
- **Conflict Detection & Joint Planning** — Flags overlapping proposals on the same road corridor, sequences deep-to-shallow utility work (with safety separation notes for gas and electricity), and calculates days saved through a unified Joint Work Plan.
- **BMC Approval Workflow** — Municipal officials review pre-work documentation, approve individual or joint plans, update corridor statuses, and publish advisories directly to the citizen feed.
- **Contract & Audit Accountability** — Tracks original vs. revised contract amounts, immutable amendment history, contractor scorecards, progress-vs-verified measurement discrepancies, and tamper-resistant audit logs.
- **Execution & Restoration Verification** — 12-stage progress tracking with geo-tagged photo evidence, 7-point restoration inspection checklists, quality scoring, and AI-assisted before/during/after photo comparison.
- **Traffic Diversion Simulator** — Estimates corridor traffic impact and ambulance/fire lane risk, generates lane-closure drafts, and publishes official diversion advisories.
- **Citizen Portal & Ratings** — Lets residents inspect active roadworks, view traffic advisories, submit photo-backed complaints (damaged roads, missing barricades, exceeded timelines, poor restoration), and rate projects, tenders, and contractors.
- **DigSafe Intelligence** — Built-in Trie-based search paired with Firebase AI Logic (Gemini) for live workspace Q&A, structured tender document extraction, and restoration photo inspection.
- **Multilingual UI & Theming** — Supports English, Hindi, Marathi, Gujarati, and Tamil with Light, Dark, and System themes.

---

## User Roles

Every role lands directly on its own tailored dashboard and navigation tabs. On the login screen you can either **Sign in with Google** for a live Firebase-backed workspace (a single Google email can sign out and select a different role on login for testing) or launch a read-only **Offline Demo** (`Demo <ID>`) with no cloud writes or passwords.

| Role | Demo ID | Primary Dashboard & Focus |
| :--- | :--- | :--- |
| **Citizen** | `CL-01` | Corridor map, published plans, traffic advisories, photo reports, quality ratings |
| **Utility Company** | `UTIL-01` | Active works, excavation proposals, pipeline map, daily progress & handover |
| **BMC Official** | `BMC-officer-01` | Command dashboard, conflict approvals, joint plans, QC inspections & ops |
| **Auditor** | `AUD-01` | Overview, financial/progress anomaly alerts, contracts, immutable audit logs |
| **Traffic Police** | `TRF-01` | Command dashboard, traffic impact simulator, diversion advisories, lane closures |

A read-only **Guest Map** mode is also available directly from the sign-in screen.

---

## Tech Stack

- **Language & UI:** Kotlin, Jetpack Compose, Material 3 (adaptive `NavigationRail` on expanded screens), Navigation Compose
- **Architecture:** MVVM with `ViewModel`, `StateFlow`, `collectAsStateWithLifecycle`, Kotlin Coroutines & Flow
- **Backend & Auth:** Firebase Authentication (Google Sign-In via Jetpack Credential Manager), Cloud Firestore (named database), Firebase App Check
- **AI Integration:** Firebase AI Logic (`firebase-ai`)
- **Media & Maps:** Coil, custom OpenStreetMap rendering (`WesternLineOsmMap`) and traffic impact canvas
- **Testing:** JUnit 4, Robolectric, Coroutines Test, `@firebase/rules-unit-testing` with Node.js test runner (`firestore.test.js`)

---

## Project Structure

```text
.
├── app/
│   ├── build.gradle.kts              # Module build config & dependencies
│   └── src/
│       ├── main/
│       │   ├── java/com/example/
│       │   │   ├── MainActivity.kt               # Entry point, auth gating, role shells
│       │   │   ├── data/                         # Models, engines, Trie search, seed data, repositories
│       │   │   ├── firebase/                     # Auth, App Check, Firestore error handling
│       │   │   ├── ui/components/                # Maps, dialogs, curved bottom nav, settings sheets
│       │   │   ├── ui/screens/                   # Auth, role dashboards, planning, contracts, QC, portal
│       │   │   ├── ui/theme/                     # Material 3 colors, typography, preferences, i18n strings
│       │   │   └── viewmodel/                    # DigSafeViewModel & state definitions
│       │   └── res/                              # Drawables, icons, strings, Firebase applet config
│       └── test/java/com/example/                # Local JVM / Robolectric unit tests
├── gradle/libs.versions.toml         # Version catalog
├── firebase.json                     # Single-database Firestore emulator config
├── firebase-blueprint.json           # Firestore schema blueprint
├── firestore.rules                   # Per-user isolated security rules & validation
├── firestore.test.js                 # Local Firestore rules test suite
└── DigSafe_Project_Report.pdf        # Full project documentation & report
```

---

## Security & Data Isolation

- **Per-user workspace isolation:** All Firestore collections are nested under `/users/{userId}/...` and gated strictly by `request.auth.uid == userId`. Unauthenticated and cross-user reads/writes are denied by default.
- **Role allowlist:** Profile creation and login-time role selection only permit the five standard workspace roles (`CITIZEN`, `UTILITY_COMPANY`, `MUNICIPAL_AUTHORITY`, `AUDITOR`, `TRAFFIC_AUTHORITY`); elevated roles such as `SUPER_ADMIN` are rejected by `firestore.rules`.
- **Tamper resistance:** `auditLogs`, `amendments`, and `progressReports` are immutable after creation (updates and deletes are denied). Original contract amounts (`originalAmountInr`) and document `createdAt` timestamps cannot be mutated.
- **No hardcoded credentials:** Secrets and signing files (`.env`, `*.jks`, `*.keystore`) are excluded via `.gitignore`. Google Sign-In uses Jetpack Credential Manager with no email/password or anonymous auth fallbacks.
- **Image payload limits:** Citizen and progress photo attachments are resized and validated (`photoBase64` capped at 350,000 characters in security rules).

---

## Getting Started

### Prerequisites

- Android Studio (supporting AGP `9.1.1` / Kotlin `2.4.21` / Compile SDK 36)
- JDK 11+
- Firebase project with **Google Sign-In**, **Cloud Firestore** (named database matching `firestore_database_id`), **Firebase AI Logic**, and **App Check** configured
- *(Optional, for Firestore rules tests)* Node.js and Firebase CLI

### Build & Run

1. Clone this repository and open it in Android Studio.
2. Ensure your Firebase configuration files (`app/google-services.json` and `app/src/main/res/values/firebase_applet_config.xml`) match your Firebase project and registered debug/release SHA-1 & SHA-256 fingerprints.
3. Sync Gradle and run the `app` configuration on an Android device or emulator (`minSdk 24`, `targetSdk 36`).

Or build from the command line:

```bash
./gradlew :app:assembleDebug
```

> **Note:** On a new machine, provide your own signing keystore / environment variables if building a `release` artifact (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`).

---

## Testing

### Android Unit & Robolectric Tests

```bash
./gradlew :app:testDebugUnitTest
```

### Firestore Security Rules Tests

Requires the Firebase CLI and Node.js:

```bash
firebase emulators:exec --only firestore --project demo-no-project "node --test firestore.test.js"
```

---

## Documentation

A detailed write-up covering the problem origin, architecture, implementation, problems encountered, and testing is included in [`DigSafe_Project_Report.pdf`](./DigSafe_Project_Report.pdf).
