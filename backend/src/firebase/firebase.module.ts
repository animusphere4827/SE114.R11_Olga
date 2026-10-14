import { Global, Module } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { App, applicationDefault, cert, getApps, initializeApp } from 'firebase-admin/app';
import { Auth, getAuth } from 'firebase-admin/auth';
import { getMessaging, Messaging } from 'firebase-admin/messaging';
import { Env } from '../config/env';

export const FIREBASE_APP = Symbol('FIREBASE_APP');
export const FIREBASE_AUTH = Symbol('FIREBASE_AUTH');
export const FIREBASE_MESSAGING = Symbol('FIREBASE_MESSAGING');

@Global()
@Module({
  providers: [
    {
      provide: FIREBASE_APP,
      inject: [ConfigService],
      useFactory: (config: ConfigService<Env, true>): App => {
        const projectId = config.get('FIREBASE_PROJECT_ID', { infer: true });
        const clientEmail = config.get('FIREBASE_CLIENT_EMAIL', { infer: true });
        const privateKey = config.get('FIREBASE_PRIVATE_KEY', { infer: true });

        return (
          getApps()[0] ??
          initializeApp({
            projectId,
            // Có đủ client email + private key thì dùng, không thì dùng
            // GOOGLE_APPLICATION_CREDENTIALS (file service account).
            credential:
              clientEmail && privateKey
                ? cert({ projectId, clientEmail, privateKey: privateKey.replace(/\\n/g, '\n') })
                : applicationDefault(),
          })
        );
      },
    },
    { provide: FIREBASE_AUTH, inject: [FIREBASE_APP], useFactory: (app: App): Auth => getAuth(app) },
    {
      provide: FIREBASE_MESSAGING,
      inject: [FIREBASE_APP],
      useFactory: (app: App): Messaging => getMessaging(app),
    },
  ],
  exports: [FIREBASE_AUTH, FIREBASE_MESSAGING],
})
export class FirebaseModule {}
