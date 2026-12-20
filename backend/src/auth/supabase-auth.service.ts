import {
  BadRequestException,
  ConflictException,
  HttpException,
  HttpStatus,
  Injectable,
  Logger,
  ServiceUnavailableException,
  UnauthorizedException,
} from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { AuthError, createClient, Session } from '@supabase/supabase-js';
import { Env } from '../config/env';

/** Người gọi API theo Supabase Auth. phone chỉ có khi số đã được xác thực bằng OTP (tài khoản cũ). */
export interface AuthUser {
  uid: string;
  phone: string | null;
  email: string | null;
}

/** Phiên trả về cho app. expiresAt tính bằng giây (Unix). */
export interface AuthSession {
  accessToken: string;
  refreshToken: string;
  expiresAt: number;
}

/**
 * Bọc Supabase Auth. App không gọi thẳng Supabase mà đi qua backend,
 * nên không cần nhúng key Supabase nào vào APK.
 */
@Injectable()
export class SupabaseAuthService {
  private readonly logger = new Logger(SupabaseAuthService.name);

  constructor(private readonly config: ConfigService<Env, true>) {}

  async verifyToken(token: string): Promise<AuthUser> {
    const { data, error } = await this.client().auth.getUser(token);
    if (error) {
      this.throwIfUnavailable(error);
      throw new UnauthorizedException('Token không hợp lệ hoặc đã hết hạn');
    }
    const { id, phone, phone_confirmed_at, email } = data.user;
    return { uid: id, phone: phone && phone_confirmed_at ? phone : null, email: email ?? null };
  }

  /** Tạo tài khoản email + mật khẩu (đã xác nhận sẵn, không gửi mail) rồi đăng nhập luôn. */
  async signUp(email: string, password: string): Promise<AuthSession> {
    const { error } = await this.client().auth.admin.createUser({ email, password, email_confirm: true });
    if (error) {
      this.throwIfUnavailable(error);
      if (error.code === 'email_exists' || error.code === 'user_already_exists') {
        throw new ConflictException('Email đã được đăng ký');
      }
      if (error.code === 'weak_password') throw new BadRequestException('Mật khẩu quá yếu');
      this.logger.warn(`Không tạo được tài khoản (${error.code ?? error.status}): ${error.message}`);
      throw new BadRequestException('Không tạo được tài khoản');
    }
    return this.signIn(email, password);
  }

  async signIn(email: string, password: string): Promise<AuthSession> {
    const { data, error } = await this.client().auth.signInWithPassword({ email, password });
    if (error) this.throwIfUnavailable(error);
    if (error || !data.session) throw new UnauthorizedException('Email hoặc mật khẩu không đúng');
    return toSession(data.session);
  }

  async refresh(refreshToken: string): Promise<AuthSession> {
    const { data, error } = await this.client().auth.refreshSession({ refresh_token: refreshToken });
    if (error) this.throwIfUnavailable(error);
    if (error || !data.session) throw new UnauthorizedException('Phiên đăng nhập đã hết hạn');
    return toSession(data.session);
  }

  /** Chỉ thu hồi phiên của máy đang đăng xuất. */
  async signOut(token: string): Promise<void> {
    const { error } = await this.client().auth.admin.signOut(token, 'local');
    if (error) this.throwIfUnavailable(error);
  }

  /**
   * Mỗi lần gọi dùng một client mới: signInWithPassword/refreshSession lưu phiên của người dùng vào client,
   * dùng chung sẽ làm lẫn phiên giữa các request.
   */
  private client() {
    return createClient(
      this.config.get('SUPABASE_URL', { infer: true }),
      this.config.get('SUPABASE_SERVICE_ROLE_KEY', { infer: true }),
      { auth: { persistSession: false, autoRefreshToken: false, detectSessionInUrl: false } },
    );
  }

  /** Lỗi mạng, quá tải hoặc lỗi phía Supabase không phải lỗi của token: app không được đăng xuất. */
  private throwIfUnavailable(error: AuthError): void {
    if (error.status === 429) {
      throw new HttpException('Bạn thao tác quá nhanh, vui lòng thử lại sau', HttpStatus.TOO_MANY_REQUESTS);
    }
    if (error.name === 'AuthRetryableFetchError' || (error.status ?? 0) >= 500) {
      throw new ServiceUnavailableException('Không kết nối được dịch vụ đăng nhập, vui lòng thử lại');
    }
  }
}

function toSession(s: Session): AuthSession {
  return {
    accessToken: s.access_token,
    refreshToken: s.refresh_token,
    expiresAt: s.expires_at ?? Math.floor(Date.now() / 1000) + s.expires_in,
  };
}
