# SG Football — Changelog

## 2026-12-31 — Project Audit, Security Hardening & Architecture Unification
### Security
- Replaced broad `isAdmin()` checks on sensitive Firestore collections with narrow least-privilege role helpers (`isPlatformAdminOrSuper`, `isUserManager`, `isContentManager`, `isMediaAdmin`, `isReportModerator`, `isBroadcastManager`, `isTournamentGovernanceAdmin`).
- Required verified auth token emails (`isVerifiedTokenEmail()`) for email-based `teamInvitations` and `organizationInvitations`.
- Protected `publicProfiles/{userId}` against client `xp`/`level`/counter spoofing and hid private profiles from `allow list`.
- Restricted `polls` voter updates to require atomic creation of unique `pollVotes/{pollId_uid}`.
- Enforced deterministic `{userId}_{eventType}_...` ID prefix on `xpTransactions`.
- Restricted `contentAnalytics` writes to authorized content/analytics/admin roles.
- Enforced `±1`/`+1` counter bounds on `newsArticles`, owner/timestamp immutability and `https://` URLs on `publishedVideos`/`publishedImages`, and owner isolation on `fantasyTeamPlayers` updates.
- Deployed hardened rules cleanly to the named Firestore database.

### Architecture & Reliability
- Added central pure-Kotlin `SgPermissionEngine.kt` and matching Web PWA helpers in `web-pwa/core.js`.
- Added automated role & scope isolation unit tests in `SgPermissionEngineTest.kt` (passing).
- Switched client `Timestamp.now()` writes to `FieldValue.serverTimestamp()` across `CommunityProfileRepository`, `PollsRepository`, `XpRepository`, `FantasyRepository`, and `PublisherRepository`.
- Aligned `CommunityProfileRepository.observePublicProfilesDirectory()` query with `.whereEqualTo("isPublicProfile", true)` for Code-to-Rules parity.
- Removed duplicate `BroadcastOnHome` import in `AdminThemeAndNav.kt` and renamed `guest_demo_session` → `guest_session` in `MainActivity.kt`.
- Hardened YouTube `/embed/` URL validation in `web-pwa/live-preview.js`.
- Bumped Web PWA service worker cache to `sg-football-pwa-v7` and bypassed caching for `/admin`, `/api/`, and tokenized URLs.
- Published full 14-file technical documentation suite in `/docs/`.
