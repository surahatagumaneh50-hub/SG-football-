# SG Football — Safe Migration Plan

## Guiding Principle
Zero destructive drops. All legacy collections remain readable/preserved until explicitly audited and migrated with backup verification.

## Consolidation Roadmap (Non-Destructive)
1. **Teams Unification (COMPLETED)**: All team creation paths (`SgFootballRepository.addTeam`, `ConnectedRegistryRepository.createGlobalTeamAndRegister`, `bulkImportTeams`, Web PWA admin modal) now write to or reuse the single central `teams` collection and link tournament docs via `globalTeamId`.
2. **Legacy `admins` → `adminProfiles` + `platformRoleAssignments` (IN PROGRESS)**: `admins` is read-only (`allow write: if false`). All active role assignments flow through deterministic `platformRoleAssignments/{uid__roleId}` synced atomically into `adminProfiles/{uid}`.
3. **News Consolidation (PLANNED)**: Unify `platformNews` (Super Admin broadcast news) and `newsArticles` (Publisher Studio editorial articles) behind a single read facade while retaining `teamNews` and `tournaments/{id}/news` scoped references.
4. **Media Consolidation (PLANNED)**: Maintain scoped media collections (`teamMedia`, `playerMedia`, `organisationMedia`, `publishedImages`, `publishedVideos`, `platformMedia`) under a unified read model with `mediaScope` metadata.
5. **Audit Log Consolidation (PLANNED)**: Keep all 7 existing immutable append-only log collections intact to preserve audit history; surface unified query filters inside Super Admin Audit Logs.

## Verification Checklist Before Any Collection Retirement
1. Export Firestore backup snapshot.
2. Confirm record count parity between legacy and canonical collections.
3. Update all Android and Web PWA read/write references.
4. Run security rules & unit tests before deprecating writes.
