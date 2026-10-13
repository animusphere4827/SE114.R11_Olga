import { Injectable } from '@nestjs/common';
import type { DecodedIdToken } from 'firebase-admin/auth';
import { PrismaService } from '../prisma/prisma.service';

@Injectable()
export class UsersService {
  constructor(private readonly prisma: PrismaService) { }

  /** Lần đầu đăng nhập thì tạo user trong PostgreSQL, các lần sau cập nhật email. */
  syncFromFirebase(token: DecodedIdToken) {
    return this.prisma.user.upsert({
      where: { firebase_uid: token.uid },
      create: {
        firebase_uid: token.uid,
        phone_number: token.phone_number ?? token.uid,
        full_name: token.name ?? 'Người dùng',
        role: 'customer',
      },
      update: {
        ...(token.name ? { full_name: token.name } : {}),
      },
    });
  }
}

