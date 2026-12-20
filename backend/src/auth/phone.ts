/** Supabase trả "84900000001" (không có dấu +), DB lưu dạng "0900000001" giống app cũ. */
export function normalizePhone(phone: string | undefined | null): string | null {
  if (!phone) return null;
  const p = phone.replace(/\s+/g, '');
  return p.replace(/^\+?84/, '0');
}
