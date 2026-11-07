package com.example.ophelia_phamrsolone.zalopay;

import java.nio.charset.StandardCharsets;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * F16: HMacUtil – Ký số HMAC-SHA256 theo tài liệu ZaloPay v2
 */
public final class HMacUtil {

    public static final String HMAC_SHA256 = "HmacSHA256";

    private HMacUtil() {}

    public static byte[] hmac(String algorithm, String key, String data) {
        try {
            Mac mac = Mac.getInstance(algorithm);
            SecretKeySpec secretKey = new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), algorithm);
            mac.init(secretKey);
            return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            return new byte[0];
        }
    }

    public static String hmacSHA256Hex(String key, String data) {
        byte[] raw = hmac(HMAC_SHA256, key, data);
        StringBuilder sb = new StringBuilder(raw.length * 2);
        for (byte b : raw) {
            sb.append(String.format("%02x", b & 0xff));
        }
        return sb.toString();
    }
}
