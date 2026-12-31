# SG Football — Testing Report

## Automated Checks Executed (2026-12-31)
1. **Android Unit Tests (`SgPermissionEngineTest`)**:
   - Command: `./gradlew :app:testDebugUnitTest --tests "com.example.SgPermissionEngineTest" --no-daemon`
   - Result: **PASSED** (`BUILD SUCCESSFUL`).
   - Coverage: Unauthenticated denial, Super Admin full access, Platform Admin granular limits, Publisher scope isolation, Organisation Owner/Admin cross-org isolation, Team Owner/Squad Manager/Lineup Manager/Viewer cross-team isolation, Tournament Manager & Match Operator cross-event isolation.
2. **Web PWA JavaScript Syntax Check**:
   - Command: `for f in web-pwa/*.js; do node --check "$f" || exit 1; done`
   - Result: **PASSED** (`ALL_WEB_JS_OK`).
3. **Firestore Security Rules Deployment**:
   - Action: `fax.DeployRules`
   - Result: **PASSED** (deployed hardened `/firestore.rules` to named DB).

## Recommended Manual Verification (Pre-Release)
- Sign in on Android & Web PWA with: Super Admin, Publisher, Team Manager, Tournament Manager, and Normal User accounts.
- Confirm Publisher cannot list `/users` emails or edit teams/tournaments.
- Confirm Team A manager cannot edit Team B.
- Confirm voting in a poll twice is rejected and incrementing `totalVotes` without creating `pollVotes/{pollId_uid}` is rejected.
- Confirm editing `publicProfiles` cannot spoof `xp` or `level`.
- Test install & offline shell reload on iPhone Safari (PWA v7).
