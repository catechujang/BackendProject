package com.pairing.global.exception;

import lombok.Getter;

/** 서비스 로직에서 던지는 예외. throw new BusinessException(ErrorCode.POST_NOT_FOUND) */
@Getter
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }
}
