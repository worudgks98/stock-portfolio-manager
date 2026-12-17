package com.portfolio.stockmanager.support;

import jakarta.validation.ConstraintViolation;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.List;

/** 요청 DTO의 검증 메시지를 확인하는 도우미. */
public final class Validation {

    private static final LocalValidatorFactoryBean VALIDATOR = new LocalValidatorFactoryBean();

    static {
        VALIDATOR.afterPropertiesSet();
    }

    private Validation() {
    }

    public static List<String> messages(Object request) {
        return VALIDATOR.getValidator().validate(request).stream()
                .map(ConstraintViolation::getMessage)
                .toList();
    }
}
