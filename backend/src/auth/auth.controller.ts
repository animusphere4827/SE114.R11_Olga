import { BadRequestException, Body, Controller, Headers, HttpCode, Post } from '@nestjs/common';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import { ApiDoc } from '../common/api-docs';
import { Public } from './public.decorator';
import { SupabaseAuthService } from './supabase-auth.service';

const SESSION = { accessToken: 'eyJ...', refreshToken: 'abc...', expiresAt: 1797770000 };

@ApiTags('auth')
@Controller('auth')
export class AuthController {
  constructor(private readonly auth: SupabaseAuthService) {}

  @ApiDoc('Gửi mã OTP tới số điện thoại', { body: { phone: '+84900000002' } })
  @Public()
  @Post('otp')
  @HttpCode(204)
  sendOtp(@Body() body: { phone?: unknown }) {
    return this.auth.sendOtp(parsePhone(body?.phone));
  }

  @ApiDoc('Xác thực OTP, trả về phiên đăng nhập', { body: { phone: '+84900000002', otp: '123456' }, res: SESSION })
  @Public()
  @Post('verify')
  @HttpCode(200)
  verify(@Body() body: { phone?: unknown; otp?: unknown }) {
    const phone = parsePhone(body?.phone);
    const otp = body?.otp;
    if (typeof otp !== 'string' || !/^\d{6}$/.test(otp)) throw new BadRequestException('Mã OTP gồm 6 chữ số');
    return this.auth.verifyOtp(phone, otp);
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

function parsePhone(value: unknown): string {
  if (typeof value !== 'string' || !/^\+[1-9]\d{8,14}$/.test(value)) {
    throw new BadRequestException('Số điện thoại không hợp lệ');
  }
  return value;
}
