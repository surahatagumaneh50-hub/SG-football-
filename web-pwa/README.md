# SG Football — iPhone Safari Web App (PWA)

This folder contains the **iPhone Safari & Add to Home Screen** version of SG Football.
It runs alongside the existing Android APK (`app/`) and shares the **exact same Firebase project and named Firestore database**.

## 1. Connect Firebase Web Config (One-Time)
1. Open the [Firebase Console](https://console.firebase.google.com/) for project `gen-lang-client-0131560575`.
2. Go to **Project Settings → Your apps → Add app → Web (`</>`)**.
3. Copy `firebase-config.example.js` to `firebase-config.js` inside `web-pwa/`.
4. Paste your Web `apiKey` and `appId` into `firebase-config.js` (keep `firestoreDatabaseId` unchanged so iPhone & Android stay in sync).

## 2. Host Over HTTPS (Required for iPhone Home Screen & Google Sign-In)
Deploy the `web-pwa/` directory to any free HTTPS host:
- **Firebase Hosting**: `firebase init hosting` (choose `web-pwa` as public directory) → `firebase deploy --only hosting`
- **Netlify / Vercel / GitHub Pages**: drag-and-drop or point the publish folder to `web-pwa/`
- Add your hosted domain under **Firebase Console → Authentication → Settings → Authorized domains**.

## 3. Install on iPhone (Safari)
1. Open your hosted HTTPS link in **Apple Safari** on iPhone.
2. Tap the **Share** button (square with upward arrow).
3. Tap **Add to Home Screen** → **Add**.
4. SG Football appears on your iPhone Home Screen with its app icon and opens full-screen like a native app.
