# SG Football — Project Architecture

## Ecosystem Overview
SG Football is a unified multi-platform football platform connecting **Android (Kotlin + Jetpack Compose)** and **Web / iPhone Safari PWA (`web-pwa/`)** to a single shared **Firebase** backend.

- **Firebase Project**: `gen-lang-client-0131560575`
- **Firestore Database**: Named database configured in `res/values/firebase_applet_config.xml` (`firestore_database_id`) and mirrored in `web-pwa/core.js` (`DB_FALLBACK`).
- **Authentication**: Firebase Auth (Google Sign-In via Jetpack Credential Manager on Android, Google Sign-In + Email/Password with mandatory email verification on Web/Android).

## Android Module Structure (`app/src/main/java/com/example/`)
- **`data/local/`**: `PreferencesManager` (DataStore), `LocalizedStrings` (EN/ES/FR/AR/PT).
- **`data/model/`**: `@Keep` / `@IgnoreExtraProperties` Firestore models organized by domain (`AdminModels`, `AiFeatureModels`, `CommunityModels`, `ConnectedModels`, `CreatorOrgModels`, `FantasyModels`, `FootballModels`, `LineupModels`, `OnboardingModels`, `PlatformRoleModels`, `PollsModels`, `PredictionModels`, `ProfileModels`, `PublisherModels`, `TeamOrgManagementModels`, `TournamentModels`, `XpModels`, `AdModels`).
- **`data/remote/`**: Repositories wrapping named Firestore database instance, `Result<T>` mutations, `FieldValue.serverTimestamp()`, and structured `handleFirestoreError()` logging.
- **`domain/`**: Pure Kotlin business logic engines:
  - `SgPermissionEngine.kt` — Central scoped RBAC engine
  - `TournamentEngine.kt`, `LiveMatchEngine.kt`, `MatchClockEngine.kt`
  - `FantasyScoringEngine.kt`, `PredictionEngine.kt`, `PlayerRatingEngine.kt`
  - `FormationCatalog.kt`, `SecurityCodeUtil.kt`
- **`notifications/`**: `SgFirebaseMessagingService`, `FcmRegistrationHelper`, `SgNotificationManager`.
- **`ui/theme/`**: Centralized SG Football dark theme (`#080B10` bg, `#111722` secondary, `#191F2A` cards, `#00A8FF` primary blue, `#38BDF8` secondary blue, `#FF304F` live red, `#00D26A` green, `#FFC928` yellow).
- **`ui/components/`**: Shared reusable UI components (match cards, pitch lineups, dialogs, splash screen, ads, notifications).
- **`ui/screens/`**: Feature screens grouped by domain (`admin/`, `admin/aistudio/`, `community/`, `creator/`, `profiles/`, `publisher/`, `team/`).
- **`viewmodel/`**: State management via `ViewModel` + `StateFlow` (`AppViewModel`, `SuperAdminViewModel`, `TeamManagementViewModel`, `ProfileViewModel`, `CommunityViewModel`, `PublisherViewModel`, `PredictionsViewModel`, `CreatorViewModel`, `OnboardingViewModel`, `AiStudioViewModel`).

## Web PWA Structure (`web-pwa/`)
- `core.js`: Shared state, Firebase init, escaping/URL sanitizers (`esc()`, `safeHttps()`), and central permission helpers mirroring `SgPermissionEngine.kt`.
- `app.js`, `views-public.js`, `onboarding.js`, `community-views.js`, `live-preview.js`: Public & signed-in user experiences and shareable live tournament watch URLs.
- `admin-panel.js`, `org-team-mgmt.js`: SG Control Center & team/org governance.
- `sw.js` & `manifest.webmanifest`: Offline shell caching (`sg-football-pwa-v7`) excluding Firebase traffic, `/admin`, `/api/`, and token URLs.
