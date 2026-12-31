# SG Football — Repository & Integration Documentation

SG Football connects directly to Firebase services rather than a custom REST backend.

## Firebase Services
- **Firestore**: Named DB `ai-studio-android-sgfootba-e07448e6-908e-4f66-8cd1-435e836ca8d4`.
- **Firebase Auth**: Google Sign-In (`CredentialManager`) + Email/Password with mandatory email verification.
- **Firebase AI Logic (`Firebase.ai`)**: Used in `AiFeatureGeneratorService.kt` (`gemini-4-hydrogen` with failover to `gemini-3.5-flash-lite`) for declarative UI blueprints — no client API key required.
- **Firebase Cloud Messaging (FCM)**: Token registration in `users/{uid}/fcmTokens/{tokenId}` via `FcmRegistrationHelper.kt` and `SgFirebaseMessagingService.kt`.
- **Firebase Storage**: Media uploads for profile avatars and editorial images/videos (`https://` URLs persisted in Firestore).

## Core Android Repository Layer (`app/src/main/java/com/example/data/remote/`)
- `AuthManager.kt`: Google Sign-In, Email/Password, verification resend, password reset, `NonCancellable` sign-out.
- `SgFootballRepository.kt`: Tournaments, linked global/tournament team registration (`addTeam`), matches, events, penalties, news.
- `ConnectedRegistryRepository.kt`: Central `countries`, `teams`, `players`, `teamPlayers`, `playerTransfers`, statistics, bulk import.
- `TeamManagementRepository.kt`: Multi-team ownership, manager invitations, registration requests, hashed security codes, team news, org media, activity logs.
- `PlatformRoleRepository.kt`: Multi-role RBAC catalog, deterministic `platformRoleAssignments`, atomic `adminProfiles` sync.
- `AdminRepository.kt`: Platform overview, users, competitions, referees, news, media, reports, broadcasts, settings, audit logs.
- `CommunityProfileRepository.kt`: Public identity profiles (`isPublicProfile == true`), follows, blocks, reports.
- `PollsRepository.kt`, `FantasyRepository.kt`, `PredictionRepository.kt`, `XpRepository.kt`, `PublisherRepository.kt`, `LineupRepository.kt`, `AdsRepository.kt`, `AiFeatureRepository.kt`.

## External Football Data Adapter
- `FootballDataAdapter.kt` provides the clean abstraction boundary for external football data feeds configured via `apiConfigurations` metadata (no API keys stored in Firestore).
