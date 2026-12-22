// Күйкен ЖББМ — Завуч ҚМЖ тексеру порталының Firebase баптаулары.
// Ескерту: Firebase Console → Project settings → Your apps → Web app (</>) бөлімінен
// өз apiKey және appId мәндеріңізді қойыңыз. Басқа өрістер осы жобаға сәйкестендірілген.
export const FIREBASE_CONFIG = {
  apiKey: "YOUR_FIREBASE_WEB_API_KEY",
  authDomain: "gen-lang-client-0645956834.firebaseapp.com",
  projectId: "gen-lang-client-0645956834",
  storageBucket: "gen-lang-client-0645956834.firebasestorage.app",
  messagingSenderId: "509635664660",
  appId: "YOUR_FIREBASE_WEB_APP_ID",
};

// Android қосымшасымен бірдей Named Firestore базасы
export const FIRESTORE_DATABASE_ID = "ai-studio-android-3ee3dc0d-c5c3-4c38-83f4-b0d60ffa07a9";

// Мектеп коды және рұқсат етілген завуч/әкімші поштасы (firestore.rules-пен 1:1 сәйкес)
export const SCHOOL_CODE = "kuiken_2010";
export const ZAVUCH_ADMIN_EMAIL = "zhulaeva.arukhan@mangystauedu.kz";

// Завуч панеліне кіруге арналған бөлек логин (құпия сөз тек SHA-256 хэш түрінде сақталады)
export const ZAVUCH_PANEL_LOGIN = "zavuch@admin";
export const ZAVUCH_PANEL_PASSWORD_SHA256 =
  "ad29b9975e2eb7322dcf18ea38f4a7483b5f91b345ef56c1e28456927571f034";

