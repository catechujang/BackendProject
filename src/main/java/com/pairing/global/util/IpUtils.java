package com.pairing.global.util;

/** IP 주소 관련 유틸 */
public final class IpUtils {

    private IpUtils() {
    }

    /**
     * 화면 표시용 IP 마스킹 (개인정보 보호)
     *  - IPv4: 123.45.67.89 → 123.45
     *  - IPv6: 2001:db8:85a3::1 → 2001:db8
     */
    public static String mask(String ip) {
        if (ip == null || ip.isBlank()) {
            return null;
        }
        String delimiter = ip.contains(":") ? ":" : ".";
        String[] parts = ip.split(java.util.regex.Pattern.quote(delimiter));
        if (parts.length < 2) {
            return parts[0];
        }
        return parts[0] + delimiter + parts[1];
    }
}
