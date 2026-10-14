// bigint / Decimal -> number (Gson của app đọc Int)
export const toNum = (v: unknown): number => (v == null ? 0 : Number(v));

// Date -> "yyyy-MM-ddTHH:mm:ss" giờ VN, KHÔNG có Z (app dùng LocalDateTime.parse)
export const toLocalDateTime = (d: Date | null | undefined): string =>
    d ? new Date(d.getTime() + 7 * 3600 * 1000).toISOString().slice(0, 19) : '';

// Đọc query param dạng số, sai thì lấy mặc định
export const qInt = (v: string | undefined, def: number): number => {
    const n = Number(v);
    return v !== undefined && v !== '' && Number.isFinite(n) ? Math.trunc(n) : def;
};