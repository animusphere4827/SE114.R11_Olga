package com.example.ophelia_phamrsolone.util;

/**
 * R11: Định dạng tiền VNĐ dùng chung cho mọi màn hình.
 * Không phụ thuộc Locale của máy để kết quả luôn giống nhau: 45000 → "45.000 ₫".
 */
public final class Money {

    private Money() {}

    /** 45000 → "45.000 ₫"; -15000 → "-15.000 ₫" */
    public static String vnd(long amount) {
        return group(amount) + " ₫";
    }

    /** Giá từ API có thể là số thực (89999.99) → làm tròn về đồng. */
    public static String vnd(double amount) {
        return vnd(Math.round(amount));
    }

    /** 45000 → "45k", 1500000 → "1,5tr" (dùng cho nhãn ngắn trên thẻ món). */
    public static String shortVnd(long amount) {
        long abs = Math.abs(amount);
        String sign = amount < 0 ? "-" : "";
        if (abs >= 1_000_000) return sign + trimDecimal(abs / 1_000_000.0) + "tr";
        if (abs >= 1_000) return sign + trimDecimal(abs / 1_000.0) + "k";
        return sign + abs + "đ";
    }

    /** 45000 → "45.000" (dấu chấm ngăn cách hàng nghìn theo kiểu Việt Nam). */
    public static String group(long amount) {
        String digits = Long.toString(Math.abs(amount));
        StringBuilder sb = new StringBuilder(digits.length() + digits.length() / 3);
        int firstGroup = digits.length() % 3;
        if (firstGroup == 0) firstGroup = 3;
        sb.append(digits, 0, firstGroup);
        for (int i = firstGroup; i < digits.length(); i += 3) {
            sb.append('.').append(digits, i, i + 3);
        }
        return amount < 0 ? "-" + sb : sb.toString();
    }

    private static String trimDecimal(double v) {
        long whole = (long) v;
        int tenth = (int) Math.round((v - whole) * 10);
        if (tenth == 10) { whole += 1; tenth = 0; }
        return tenth == 0 ? Long.toString(whole) : whole + "," + tenth;
    }
}
