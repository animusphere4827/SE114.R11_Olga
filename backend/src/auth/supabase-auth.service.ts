import {
  BadRequestException,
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

/** Người gọi API theo Supabase Auth. phone chỉ có khi số đã được xác thực bằng OTP. */
export interface AuthUser {
  uid: string;
  phone: string | null;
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
    const { id, phone, phone_confirmed_at } = data.user;
    return { uid: id, phone: phone && phone_confirmed_at ? phone : null };
  }

  async sendOtp(phone: string): Promise<void> {
    const { error } = await this.client().auth.signInWithOtp({ phone });
    if (!error) return;
    this.throwIfUnavailable(error);
    this.logger.warn(`Không gửi được OTP (${error.code ?? error.status}): ${error.message}`);
    throw new BadRequestException('Không gửi được mã OTP tới số điện thoại này');
  }

  async verifyOtp(phone: string, otp: string): Promise<AuthSession> {
    const { data, error } = await this.client().auth.verifyOtp({ phone, token: otp, type: 'sms' });
    if (error) this.throwIfUnavailable(error);
    if (error || !data.session) throw new BadRequestException('OTP không chính xác hoặc đã hết hạn');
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
   * Mỗi lần gọi dùng một client mới: verifyOtp/refreshSession lưu phiên của người dùng vào client,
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
