-- Chuyển đăng nhập từ Firebase Auth sang Supabase Auth.
-- Chỉ thêm cột: firebase_uid được giữ lại, tài khoản cũ tự liên kết theo số điện thoại ở lần đăng nhập đầu tiên.
ALTER TABLE "users" ADD COLUMN "supabase_uid" UUID;

CREATE UNIQUE INDEX "users_supabase_uid_key" ON "users"("supabase_uid");
