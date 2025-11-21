package com.pay_my_buddy.service.exception;

public class SelfAddException extends RuntimeException {
    public SelfAddException(String message) {
        super(message);
    }
}
