// Firebase Web App configuration for MIT Sir's Anadkat Academy (iOS / Web PWA).
// Register a Web App in Firebase Console → Project Settings → Your apps → Add app (</>)
// inside project "gen-lang-client-0151247578", then paste apiKey and appId below.
export const FIREBASE_CONFIG = {
  apiKey: "AIzaSyDe993WyJ6GRFpABuxJPZ29UlP4HBHVZAk",
  authDomain: "gen-lang-client-0151247578.firebaseapp.com",
  projectId: "gen-lang-client-0151247578",
  storageBucket: "gen-lang-client-0151247578.firebasestorage.app",
  messagingSenderId: "342571869454",
  appId: "REPLACE_WITH_FIREBASE_WEB_APP_ID"
};

// Named Firestore database shared with the Android app
export const FIRESTORE_DATABASE_ID = "ai-studio-android-anadkata-6bdb4fc5-7879-4452-8fb2-06bd2fc6cbfb";

export function isFirebaseConfigured() {
  return (
    Boolean(FIREBASE_CONFIG.apiKey) &&
    !FIREBASE_CONFIG.apiKey.startsWith("REPLACE_WITH_") &&
    Boolean(FIREBASE_CONFIG.appId) &&
    !FIREBASE_CONFIG.appId.startsWith("REPLACE_WITH_")
  );
}
