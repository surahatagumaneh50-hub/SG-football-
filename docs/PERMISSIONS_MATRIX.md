# SG Football — Permissions Matrix

Evaluated identically by:
- **Android**: `app/src/main/java/com/example/domain/SgPermissionEngine.kt`
- **Web PWA**: `web-pwa/core.js` (`hasRole`, `hasPermission`, `canManagePlatform`, `canManageTeam`, `canManageTournament`, `canPublishContent`)
- **Backend**: `/firestore.rules`

| Capability | Super Admin | Platform Admin | User Mgr | Content Mgr | Moderator | Support | Live Admin | Data Mgr | Media Admin | Analytics | Publisher | Normal User |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Manage Roles / Security / API | ✅ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ |
| List Private `/users` | ✅ | ✅ | ✅ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | Own only |
| Suspend Users | ✅ | ✅ | ✅ | ❌ | ✅ (perm) | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ |
| Manage Platform News | ✅ | ✅ | ❌ | ✅ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | Own drafts/perm | Read published |
| Manage Platform Media | ✅ | ✅ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ✅ | ❌ | Own uploads | Read approved |
| Manage Content Analytics | ✅ | ✅ | ❌ | ✅ | ❌ | ❌ | ❌ | ❌ | ❌ | Read | Read own | ❌ |
| Review Reports / Safety | ✅ | ✅ | ✅ (perm) | ❌ | ✅ | ✅ (perm) | ❌ | ❌ | ❌ | ❌ | ❌ | Create only |
| Broadcast Push Alerts | ✅ | ✅ | ✅ (perm) | ✅ (perm) | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | Read only |
| Manage Competitions / Referees | ✅ | ✅ | ❌ | ❌ | ❌ | ❌ | Referees | Comps | ❌ | ❌ | ❌ | Read only |
| Manage Orgs / Teams / Players | ✅ | ✅ | ❌ | ❌ | ❌ | ❌ | ❌ | Teams/Players | ❌ | ❌ | ❌ | Own scoped only |
| Manage Tournaments & Live Matches | ✅ | ✅ | ❌ | ❌ | ❌ | ❌ | Live ops | ❌ | ❌ | Read | ❌ | Own scoped only |
| Vote in Polls / Predict / Fantasy | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ (1 per item) |

## Scoped Isolation Guarantees
- A **Team A** manager (`TEAM_MANAGER`, `SQUAD_MANAGER`, `LINEUP_MANAGER`) has zero access to **Team B**.
- A **Tournament A** manager or match operator has zero access to **Tournament B**.
- An **Organisation A** owner/admin has zero access to **Organisation B**.
- A **Publisher** never receives team ownership, user management, or tournament administration rights.
