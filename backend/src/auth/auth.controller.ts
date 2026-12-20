import { BadRequestException, Body, Controller, Headers, HttpCode, Post } from '@nestjs/common';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import { ApiDoc } from '../common/api-docs';
import { Public } from './public.decorator';
import { SupabaseAuthService } from './supabase-auth.service';

const SESSION = { accessToken: 'eyJ...', refreshToken: 'abc...', expiresAt: 1797770000 };
const CREDENTIALS = { email: 'a@example.com', password: 'matkhau123' };

@ApiTags('auth')
@Controller('auth')
export class AuthController {
  constructor(private readonly auth: SupabaseAuthService) {}

  @ApiDoc('Tạo tài khoản bằng email + mật khẩu, trả về phiên đăng nhập', { body: CREDENTIALS, res: SESSION })
  @Public()
  @Post('signup')
  @HttpCode(200)
  signUp(@Body() body: { email?: unknown; password?: unknown }) {
    const { email, password } = parseCredentials(body);
    return this.auth.signUp(email, password);
  }

  @ApiDoc('Đăng nhập bằng email + mật khẩu, trả về phiên đăng nhập', { body: CREDENTIALS, res: SESSION })
  @Public()
  @Post('login')
  @HttpCode(200)
  login(@Body() body: { email?: unknown; password?: unknown }) {
    const { email, password } = parseCredentials(body);
    return this.auth.signIn(email, password);
  }

  /** Refresh token chỉ dùng được một lần: app phải lưu cặp token mới. */
  @ApiDoc('Làm mới phiên đăng nhập', { body: { refreshToken: 'abc...' }, res: SESSION })
  @Public()
  @Post('refresh')
  @HttpCode(200)
  refresh(@Body() body: { refreshToken?: unknown }) {
    const token = body?.refreshToken;
    if (typeof token !== 'string' || !token) throw new BadRequestException('Thiếu refreshToken');
    return this.auth.refresh(token);
  }

  @ApiDoc('Đăng xuất máy hiện tại')
  @ApiBearerAuth()
  @Post('logout')
  @HttpCode(204)
  logout(@Headers('authorization') header: string) {
    return this.auth.signOut(header.split(' ')[1]);
  }
}

function parseCredentials(body: { email?: unknown; password?: unknown } | undefined) {
  const email = typeof body?.email === 'string' ? body.email.trim().toLowerCase() : '';
  if (email.length > 254 || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
    throw new BadRequestException('Email không hợp lệ');
  }
  const password = body?.password;
  if (typeof password !== 'string' || password.length < 6 || password.length > 72) {
    throw new BadRequestException('Mật khẩu phải từ 6 đến 72 ký tự');
  }
  return { email, password };
}
