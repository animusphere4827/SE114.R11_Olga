import { Global, Module } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { App, applicationDefault, cert, getApps, initializeApp } from 'firebase-admin/app';
import { Auth, getAuth } from 'firebase-admin/auth';
import { Env } from '../config/env';

export const FIREBASE_AUTH = Symbol('FIREBASE_AUTH');

@Global()
@Module({
  providers: [
    {
      provide: FIREBASE_AUTH,
      inject: [ConfigService],
      useFactory: (config: ConfigService<Env, true>): Auth => {
        const projectId = config.get('FIREBASE_PROJECT_ID', { infer: true });
        const clientEmail = config.get('FIREBASE_CLIENT_EMAIL', { infer: true });
        const privateKey = config.get('FIREBASE_PRIVATE_KEY', { infer: true });

        const app: App =
          getApps()[0] ??
          initializeApp({
            projectId,
            // Có đủ client email + private key thì dùng, không thì dùng
            // GOOGLE_APPLICATION_CREDENTIALS (file service account).
            credential:
              clientEmail && privateKey
                ? cert({ projectId, clientEmail, privateKey: privateKey.replace(/\\n/g, '\n') })
                : applicationDefault(),
          });
        return getAuth(app);
      },
    },
  ],
  exports: [FIREBASE_AUTH],
})
export class FirebaseModule {}
