package com.pairing.pairing.support;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * 술·안주 이름 정규화 (docs/DECISIONS.md A5)
 *  - 앞뒤 공백 제거, 연속 공백은 1칸, 영문은 소문자
 *  - 허용 문자: 한글, 영문, 숫자, 공백, ( ) & ' · . -  / 1~30자
 * "삼겹살" 과 "삼겹살 구이" 같은 동의어는 서로 다른 이름으로 봅니다.
 */
public final class NameNormalizer {

    public static final int MAX_LENGTH = 30;
    private static final Pattern ALLOWED = Pattern.compile("^[가-힣ㄱ-ㅎㅏ-ㅣa-z0-9 ()&'·.\\-]{1,30}$");

    private NameNormalizer() {
    }

    /** 정규화한 이름. 허용되지 않는 이름이면 null */
    public static String normalize(String raw) {
        if (raw == null) {
            return null;
        }
        String name = raw.strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
        return ALLOWED.matcher(name).matches() ? name : null;
    }
}
