package com.pay_my_buddy.service.dto;

import java.math.BigDecimal;

public record TransactionHistoryDto(String relation, String description, BigDecimal amount, String type) {
}
