# SG Football — Platform, Organisation, Team & Tournament Roles

All role assignments are decoupled from authentication so one permanent `userId` can hold multiple scoped roles without duplicate accounts.

## Platform Roles (`SystemPlatformRoles`)
1. `SUPER_ADMIN` — Full governance, role assignment, security, settings, API config.
2. `PLATFORM_ADMIN` — Operational management (users, orgs, tournaments, teams, players, content, analytics). Cannot assign Super Admin or alter security settings.
3. `USER_MANAGER` — User directory, permitted profile edits, suspend/reactivate, account reports.
4. `CONTENT_MANAGER` — Platform news, announcements, banners.
5. `MODERATOR` — Reports, content moderation, warnings, suspensions.
6. `SUPPORT_AGENT` — Support queue & user responses only (no user directory dump or role tools).
7. `LIVE_MATCH_ADMIN` — Live match center, operators, event corrections.
8. `DATA_MANAGER` — Teams, players, competitions, statistics quality.
9. `MEDIA_ADMIN` — Platform media library approvals & highlights.
10. `ANALYTICS_VIEWER` — Read-only analytics and authorized exports.
11. `PUBLISHER` — Editorial news, image/video uploads, review submission (no team/tournament admin rights).

## Organisation Roles
- Organisation Owner (`ORG_OWNER`), Organisation Admin (`ORG_ADMIN`), Tournament Director, Tournament Manager, Competition Administrator, Media Manager, Communications Manager, Statistics Manager, plus custom roles in `organizationRoles/{roleId}`.

## Team Roles (`TeamManagementRole`)
- `TEAM_OWNER`, `TEAM_ADMIN` / `TEAM_ADMINISTRATOR`, `TEAM_MANAGER`, `SQUAD_MANAGER`, `LINEUP_MANAGER`, `TEAM_MEDIA_MANAGER`, `TEAM_NEWS_EDITOR`, `TEAM_STATISTICIAN`, `TEAM_VIEWER`, plus custom team roles.

## Tournament Roles
- Tournament Owner, Tournament Administrator, Tournament Manager, Match Operator, Referee, Statistician, Media Manager, Viewer.
