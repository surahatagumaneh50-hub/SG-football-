# SG Football — Security Architecture

## Trust Boundaries & Defense in Depth
1. **Default Deny**: `firestore.rules` starts with `match /{document=**} { allow read, write: if false; }`.
2. **Backend Enforcement**: All permissions are enforced inside deployed Firestore Security Rules using `request.auth`, `request.auth.token.email_verified`, and authoritative `adminProfiles`, `teamMembers`, `organizationMembers`, and `tournaments` docs.
3. **Least-Privilege Admin Helpers**: Narrow helpers (`isPlatformAdminOrSuper`, `isUserManager`, `isContentManager`, `isMediaAdmin`, `isReportModerator`, `isBroadcastManager`, `isTournamentGovernanceAdmin`, `isDatabaseManager`, `isXpManager`, `isPollsManager`, `isFantasyManager`) replaced broad `isAdmin()` checks on sensitive collections.
4. **Email Verification Enforcement**: `isVerifiedTokenEmail()` protects `teamInvitations` and `organizationInvitations` so unverified accounts cannot hijack email-based invitations.
5. **Anti-Tampering Protections**:
   - `publicProfiles`: Owners cannot spoof `xp`, `level`, `predictionsCount`, `pollsVotedCount`, or bulk-inflate `followersCount`/`followingCount`; `allow list` hides private profiles.
   - `polls`: Voters can only increment `totalVotes` by `+1` when atomically creating their unique `pollVotes/{pollId_uid}` document.
   - `xpTransactions`: Deterministic ID prefix (`{userId}_{eventType}_...`) prevents random-ID XP farming.
   - `newsArticles`: Readers can only change `viewsCount` by `+1` and `bookmarksCount` by `±1`.
   - `publishedVideos` / `publishedImages`: `ownerId` and `createdAt` locked immutable; `https://` scheme enforced on create and update.
   - `fantasyTeamPlayers`: Updates enforce `existing().userId == request.auth.uid || isFantasyManager()`.
   - `contentAnalytics`: Writes restricted to authorized content/analytics/admin roles.
   - `teamSecurityCodes`: Salted SHA-256 hashes only; plaintext codes forbidden.
6. **PWA & XSS Safety**:
   - `core.js` escapes all dynamic HTML via `esc()` and validates URLs via `safeHttps()`.
   - `live-preview.js` strictly validates YouTube embed IDs with `/^[a-zA-Z0-9_-]{6,20}$/`.
   - `sw.js` (`sg-football-pwa-v7`) never caches Firebase traffic, `firebase-config.js`, `/admin`, `/api/`, or tokenized URLs.
7. **Secrets Management**: Zero hardcoded passwords or private server keys; Android uses BuildConfig/Secrets and Firebase AI Logic (`Firebase.ai` with App Check).
