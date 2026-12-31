# SG Football — Modules Overview

1. **Authentication & Accounts**: Central `userId`, Google + Email/Password login, email verification, password recovery, account status.
2. **Football Identity Profile**: Public/private visibility toggles, bio, country & flag, favourite teams/players, displayed badges, follows, blocks, reports.
3. **Platform Roles & RBAC**: 11 system roles + custom roles backed by `SgPermissionEngine.kt` and `firestore.rules`.
4. **Central Football Database**: Single source of truth for Countries, Global Teams, Global Players, Transfers, Referees, Competitions.
5. **Organisation Management**: Multi-org profiles, custom scoped roles, invitations, media, analytics.
6. **Team Management Dashboard**: Ownership, multi-manager assignment, squads, lineups, team news, media, tournament registration requests, hashed security codes, activity logs.
7. **Tournaments & Live Match Centre**: Creation, fixture generator, live clock/events/penalties, standings, knockout brackets, shareable live watch URLs.
8. **Predictions & Fantasy Football**: Entertainment-only match predictions and fantasy squads/gameweeks linked to official match stats with idempotent scoring.
9. **Daily Football Polls**: Atomic 1-vote-per-user polls with real-time distribution.
10. **XP, Levels & Achievements**: Idempotent `xpTransactions` ledger and auto-unlocked achievement badges.
11. **Publisher Studio & News**: Editorial creation, image/video uploads, draft/review/schedule/publish workflows, reader bookmarks & views.
12. **Ads, Broadcasts & Push Notifications**: Self-hosted banners/videos, FCM push tokens, notification preferences.
13. **AI Feature Builder**: Declarative Compose UI blueprint generation via Firebase AI Logic with versioning and approval workflow.
14. **Web & iPhone Safari PWA**: Shared Firebase backend, installable manifest, offline shell service worker (`sg-football-pwa-v7`).
