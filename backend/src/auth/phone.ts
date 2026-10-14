/** Firebase trả "+84900000001", DB lưu dạng "0900000001" giống app cũ. */
export function normalizePhone(phone: string | undefined | null): string | null {
  if (!phone) return null;
  const p = phone.replace(/\s+/g, '');
  return p.startsWith('+84') ? '0' + p.slice(3) : p;
}
