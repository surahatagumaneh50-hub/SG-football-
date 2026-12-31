# SG Football — Database Schema

All entities live in the named Firestore database configured in `firebase_applet_config.xml`. Every document uses permanent string IDs and server timestamps (`FieldValue.serverTimestamp()`).

## Core Identity & Access
- **`users/{userId}`**: Private account settings, email, verification state, language, theme, notification preferences, favorites. Strictly owner/user-manager isolated.
- **`publicProfiles/{userId}`**: Opt-in public football identity (username, bio, country, main team/player, privacy flags). `xp`/`level` protected from client spoofing.
- **`userPreferences/{userId}`**: Onboarding & favourite country (max 3), team, and player IDs.
- **`userFollows/{follower_target}`** & **`userBlocks/{blocker_blocked}`**: Immutable deterministic edge docs.
- **`adminProfiles/{adminUid}`**: Backend-rule-authoritative active admin role & granular permissions array.
- **`platformRoles/{roleId}`**: System + custom platform role definitions.
- **`platformRoleAssignments/{uid__roleId}`**: Multi-role assignments per user (deterministic ID prevents duplicates).
- **`admins/{adminId}`**: Legacy read-only fallback lookup (`allow write: if false`).

## Central Football Registry (Single Source of Truth)
- **`countries/{countryId}`**: Global country directory.
- **`teams/{teamId}`**: Canonical global team profile reusable across all tournaments.
- **`players/{playerId}`**: Canonical global player profile reusable across teams/tournaments.
- **`teamPlayers/{linkId}`**: Active and historical squad memberships.
- **`playerTransfers/{transferId}`**: Immutable transfer history.
- **`playerStatistics/{statId}`** & **`teamStatistics/{statId}`**: Scoped stats (CAREER/SEASON/TOURNAMENT/TEAM).
- **`referees/{refId}`** & **`competitions/{compId}`**: Shared registries.

## Organisations & Multi-Team Management
- **`organizations/{orgId}`**, **`organizationMembers/{memberId}`**, **`organizationInvitations/{inviteId}`**, **`organizationRoles/{roleId}`**.
- **`teamOwnerships/{teamId}`**: Authoritative ownership & dispute tracking.
- **`teamMembers/{teamId_uid}`**: Scoped team manager roles & permissions.
- **`teamInvitations/{inviteId}`**: Email/UID invitations requiring verified email token.
- **`teamSecurityCodes/{codeId}`**: Salted SHA-256 hashes only (never plaintext).
- **`teamRegistrationRequests/{requestId}`**: Tournament registration approval workflow.

## Tournaments & Match Operations
- **`tournaments/{tournamentId}`** with subcollections:
  - `teams/{regId}` (references `globalTeamId`)
  - `players/{regId}` (references `globalPlayerId` & `globalTeamId`)
  - `matches/{matchId}` with `events/{eventId}` & `penaltyAttempts/{attemptId}`
  - `news/{newsId}`, `media/{mediaId}`, `auditLogs/{logId}`
- **`matchLineups/{lineupId}`**, **`lineupPlayers/{docId}`**, **`matchSubstitutions/{subId}`**.

## Community, Games & Publishing
- **`polls/{pollId}`** & **`pollVotes/{pollId_uid}`** (atomic 1-vote-per-user).
- **`predictions/{id}`**, **`predictionResults/{id}`**, **`predictionSettings/{id}`**, **`predictionLogs/{id}`**.
- **`fantasyCompetitions/{id}`**, **`fantasyGameweeks/{id}`**, **`fantasyScoringRules/{id}`**, **`fantasyTeams/{id}`**, **`fantasyTeamPlayers/{id}`**, **`fantasyPlayerPoints/{id}`**, **`fantasyLeaderboards/{id}`**.
- **`xpConfigs/{id}`**, **`userXP/{uid}`**, **`xpTransactions/{uid_event_entity}`**, **`achievementDefinitions/{id}`**, **`userAchievements/{uid_badge}`**.
- **`newsArticles/{id}`**, **`platformNews/{id}`**, **`teamNews/{id}`**, **`newsBookmarks/{uid_article}`**, **`publishedVideos/{id}`**, **`publishedImages/{id}`**, **`contentReviews/{id}`**, **`contentAnalytics/{id}`**.
- **`platformMedia/{id}`**, **`organisationMedia/{id}`**, **`teamMedia/{id}`**, **`playerMedia/{id}`**.
- **`platformAds/{id}`**, **`contentReports/{id}`**, **`broadcastNotifications/{id}`**, **`platformSettings/{id}`**, **`apiConfigurations/{id}`**.
- **`aiFeatures/{id}`**, **`aiFeatureVersions/{id}`**, **`aiFeatureLogs/{id}`**, **`aiStudioSettings/{id}`**.

## Audit Trails (Append-Only)
- **`platformAuditLogs`**, **`adminAuditLogs`**, **`activityLogs`**, **`profileAuditLogs`**, **`tournaments/{id}/auditLogs`**, **`predictionLogs`**, **`aiFeatureLogs`**.
