package com.pairing.global.common;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** 자바 boolean <-> DB 'Y'/'N' 변환 (post.is_best 등) */
@Converter
public class BooleanToYNConverter implements AttributeConverter<Boolean, String> {

    @Override
    public String convertToDatabaseColumn(Boolean attribute) {
        return Boolean.TRUE.equals(attribute) ? "Y" : "N";
    }

    @Override
    public Boolean convertToEntityAttribute(String dbData) {
        return "Y".equals(dbData);
    }
}
