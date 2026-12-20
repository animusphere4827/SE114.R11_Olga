// Lấy access token của Supabase Auth để test API.
//   node --env-file=.env dev-token.mjs +84900000002          gửi OTP
//   node --env-file=.env dev-token.mjs +84900000002 123456   đổi OTP lấy token
// Nên khai báo số thử nghiệm kèm OTP cố định trong Supabase để không tốn SMS.
import { createClient } from '@supabase/supabase-js';

const [phone, otp] = process.argv.slice(2);
if (!phone) {
  console.error('Cách dùng: node --env-file=.env dev-token.mjs <+84...> [otp]');
  process.exit(1);
}
const { auth } = createClient(process.env.SUPABASE_URL, process.env.SUPABASE_SERVICE_ROLE_KEY, {
  auth: { persistSession: false, autoRefreshToken: false },
});
const { data, error } = otp
  ? await auth.verifyOtp({ phone, token: otp, type: 'sms' })
  : await auth.signInWithOtp({ phone });
if (error) {
  console.error(error.message);
  process.exit(1);
}
console.log(otp ? data.session.access_token : 'Đã gửi OTP. Chạy lại lệnh kèm mã OTP để lấy token.');
