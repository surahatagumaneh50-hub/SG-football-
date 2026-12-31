# SG Football — Known Issues & Follow-Ups

## External Configuration & Platform Notes
1. **Firebase Email/Password Provider**: Ensure Email/Password sign-in is enabled in Firebase Console → Authentication → Sign-in method so verification links and email login work for all new users.
2. **Push Notification Delivery**: Client FCM token registration is live in `users/{uid}/fcmTokens/{tokenId}`. Automated server-side fan-out push delivery when a new article or goal is posted requires a deployed Firebase Cloud Function trigger (not included in client-only bundle).
3. **GitHub Actions APK Sync**: Downloaded APKs built via GitHub Actions reflect the last pushed commit. Always push workspace changes to GitHub before downloading a new APK to match simulator features.
4. **Google Play Pre-Launch Warnings**: Remove unused Kotlin safe calls in `MainActivity.kt` (lines 584, 590) and switch `Icons.Filled.FactCheck` to `Icons.AutoMirrored.Filled.FactCheck` in `AdminThemeAndNav.kt` during routine polish.

## Deferred Architectural Cleanups
1. **Multi-Collection Consolidation**: `platformNews`/`newsArticles`, 7 media collections, and 7 audit log collections are preserved intentionally to protect existing production records (see `MIGRATION_PLAN.md`).
2. **JavaScript Emulator Rules Suite**: `firestore.test.js` should be expanded and run against a local Firestore emulator port `8085` when adding new rules in future sprints.
3. **Storage Security Rules**: Add a version-controlled `storage.rules` file if deploying custom Firebase Storage upload rules outside the Firebase Console.
