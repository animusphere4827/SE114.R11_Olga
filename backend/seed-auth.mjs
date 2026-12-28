// Tạo tài khoản đăng nhập (Supabase Auth) cho người dùng mẫu của seed_roomcy.sql.
// Chạy SAU khi đã nạp seed_roomcy.sql vào database.
//
//   SEED_PASSWORD=<mật khẩu chung> node --env-file=.env seed-auth.mjs            tạo / cập nhật tài khoản
//   node --env-file=.env seed-auth.mjs --dry-run                                 chỉ in kế hoạch, không gọi gì
//   node --env-file=.env seed-auth.mjs --remove                                  xóa tài khoản test khỏi Supabase Auth
//
// Cần trong .env: SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY, DATABASE_URL (hoặc DIRECT_URL).
// Mật khẩu không ghi trong file này: tự đặt qua biến SEED_PASSWORD (6-72 ký tự).
// Email dùng đuôi .test nên không gửi được thư thật; tài khoản được đánh dấu đã xác nhận email.
import { createClient } from '@supabase/supabase-js';
import pg from 'pg';

export const ACCOUNTS = [
  { email: 'chutro1@roomcy.test', phone: '0919000001', role: 'Owner', name: 'Nguyễn Thị Hạnh' },
  { email: 'chutro2@roomcy.test', phone: '0919000002', role: 'Owner', name: 'Trần Minh Tuấn' },
  { email: 'chutro3@roomcy.test', phone: '0919000003', role: 'Owner', name: 'Lê Thị Mai' },
  { email: 'chutro4@roomcy.test', phone: '0919000004', role: 'Owner', name: 'Phạm Văn Bảy' },
  { email: 'nguoithue1@roomcy.test', phone: '0919000011', role: 'User', name: 'Võ Thanh Tâm' },
  { email: 'nguoithue2@roomcy.test', phone: '0919000012', role: 'User', name: 'Đặng Ngọc Linh' },
  { email: 'nguoithue3@roomcy.test', phone: '0919000013', role: 'User', name: 'Huỳnh Gia Bảo' },
  { email: 'nguoithue4@roomcy.test', phone: '0919000014', role: 'User', name: 'Bùi Thu Trang' },
  { email: 'nguoithue5@roomcy.test', phone: '0919000015', role: 'User', name: 'Phan Quốc Huy' },
  { email: 'nguoithue6@roomcy.test', phone: '0919000016', role: 'User', name: 'Ngô Mỹ Duyên' },
];

const args = new Set(process.argv.slice(2));
const dryRun = args.has('--dry-run');
const remove = args.has('--remove');

function fail(message) {
  console.error(message);
  process.exit(1);
}

if (dryRun) {
  console.log(remove ? 'Sẽ xóa các tài khoản Supabase Auth:' : 'Sẽ tạo/cập nhật và gắn vào bảng users:');
  for (const a of ACCOUNTS) console.log(`  ${a.email.padEnd(24)} ${a.role.padEnd(6)} ${a.phone}  ${a.name}`);
  process.exit(0);
}

const { SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY } = process.env;
const DATABASE_URL = process.env.DIRECT_URL || process.env.DATABASE_URL;
if (!SUPABASE_URL || !SUPABASE_SERVICE_ROLE_KEY || !DATABASE_URL) {
  fail('Thiếu SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY hoặc DATABASE_URL trong .env');
}
const password = process.env.SEED_PASSWORD;
if (!remove && (!password || password.length < 6 || password.length > 72)) {
  fail('Đặt mật khẩu chung qua biến SEED_PASSWORD (6-72 ký tự)');
}

const { auth } = createClient(SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY, {
  auth: { persistSession: false, autoRefreshToken: false },
});
const db = new pg.Client({
  connectionString: DATABASE_URL,
  ssl: /localhost|127\.0\.0\.1/.test(DATABASE_URL) ? false : { rejectUnauthorized: false },
});

/** Supabase Admin API không tìm theo email, nên duyệt danh sách (đủ nhanh với vài nghìn tài khoản). */
async function findAuthUsers(emails) {
  const found = new Map();
  for (let page = 1; ; page++) {
    const { data, error } = await auth.admin.listUsers({ page, perPage: 1000 });
    if (error) throw new Error(`Không đọc được danh sách tài khoản: ${error.message}`);
    for (const u of data.users) if (u.email && emails.has(u.email.toLowerCase())) found.set(u.email.toLowerCase(), u);
    if (data.users.length < 1000) return found;
  }
}

async function main() {
  await db.connect();
  const existing = await findAuthUsers(new Set(ACCOUNTS.map((a) => a.email)));

  if (remove) {
    for (const a of ACCOUNTS) {
      const u = existing.get(a.email);
      await db.query('UPDATE users SET supabase_uid = NULL WHERE phone_number = $1', [a.phone]);
      if (!u) { console.log(`- ${a.email}: không có`); continue; }
      const { error } = await auth.admin.deleteUser(u.id);
      console.log(error ? `! ${a.email}: ${error.message}` : `- ${a.email}: đã xóa`);
    }
    return;
  }

  const { rows } = await db.query(
    'SELECT phone_number, role FROM users WHERE phone_number = ANY($1)', [ACCOUNTS.map((a) => a.phone)]);
  const roles = new Map(rows.map((r) => [r.phone_number, r.role]));
  if (roles.size === 0) fail('Chưa có người dùng mẫu trong database. Chạy seed_roomcy.sql trước.');

  let ok = 0;
  for (const a of ACCOUNTS) {
    if (roles.get(a.phone) !== a.role) {
      console.log(`! ${a.email}: không thấy người dùng ${a.phone} với vai trò ${a.role}, bỏ qua`);
      continue;
    }
    let user = existing.get(a.email);
    if (user) {
      const { error } = await auth.admin.updateUserById(user.id, { password, email_confirm: true });
      if (error) { console.log(`! ${a.email}: ${error.message}`); continue; }
    } else {
      const { data, error } = await auth.admin.createUser({
        email: a.email, password, email_confirm: true, user_metadata: { full_name: a.name },
      });
      if (error) { console.log(`! ${a.email}: ${error.message}`); continue; }
      user = data.user;
    }
    // Gỡ uid khỏi hồ sơ khác (nếu từng gắn nhầm) rồi gắn vào người dùng mẫu.
    await db.query('BEGIN');
    await db.query('UPDATE users SET supabase_uid = NULL WHERE supabase_uid = $1 AND phone_number <> $2', [user.id, a.phone]);
    await db.query('UPDATE users SET supabase_uid = $1 WHERE phone_number = $2', [user.id, a.phone]);
    await db.query('COMMIT');
    console.log(`✓ ${a.email.padEnd(24)} ${a.role.padEnd(6)} ${a.name}`);
    ok++;
  }
  console.log(`\nXong ${ok}/${ACCOUNTS.length} tài khoản. Đăng nhập trong app bằng email ở trên và mật khẩu SEED_PASSWORD.`);
}

main()
  .catch((e) => { console.error(e.message); process.exitCode = 1; })
  .finally(() => db.end().catch(() => {}));
