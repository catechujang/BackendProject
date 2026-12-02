package com.pairing.pairing;

import com.pairing.pairing.support.NameNormalizer;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class NameNormalizerTest {

    @Test
    void 공백_정리와_영문_소문자() {
        assertThat(NameNormalizer.normalize("  삼겹살   구이 ")).isEqualTo("삼겹살 구이");
        assertThat(NameNormalizer.normalize("Red  Wine")).isEqualTo("red wine");
        assertThat(NameNormalizer.normalize("Jack Daniel's")).isEqualTo("jack daniel's");
    }

    @Test
    void 허용되지_않는_입력은_null() {
        assertThat(NameNormalizer.normalize(null)).isNull();
        assertThat(NameNormalizer.normalize("   ")).isNull();
        assertThat(NameNormalizer.normalize("소주; drop table")).isNull();
        assertThat(NameNormalizer.normalize("<script>")).isNull();
        assertThat(NameNormalizer.normalize("가".repeat(31))).isNull();
        assertThat(NameNormalizer.normalize("가".repeat(30))).isNotNull();
    }
}
