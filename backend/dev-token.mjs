import { initializeApp, cert } from 'firebase-admin/app';
import { getAuth } from 'firebase-admin/auth';
const [uid, phone] = process.argv.slice(2);
const e = process.env;
initializeApp({ credential: cert({ projectId: e.FIREBASE_PROJECT_ID, clientEmail: e.FIREBASE_CLIENT_EMAIL, privateKey: e.FIREBASE_PRIVATE_KEY.replace(/\\n/g, '\n') }) });
const auth = getAuth();
try { await auth.getUser(uid); } catch { await auth.createUser({ uid, phoneNumber: phone }); }
const r = await fetch(`https://identitytoolkit.googleapis.com/v1/accounts:signInWithCustomToken?key=${e.FIREBASE_WEB_API_KEY}`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ token: await auth.createCustomToken(uid), returnSecureToken: true }) });
const j = await r.json(); console.log(j.idToken ?? j);