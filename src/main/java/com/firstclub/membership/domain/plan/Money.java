package com.firstclub.membership.domain.plan;

import java.math.BigDecimal;
import java.util.Currency;

public record Money(BigDecimal amount, Currency currency) {

    public static final Currency INR = Currency.getInstance("INR");

    public Money {
        if (amount == null) {
            throw new IllegalArgumentException("Amount must not be null");
        }
        if (currency == null) {
            throw new IllegalArgumentException("Currency must not be null");
        }
        if (amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Amount must not be negative");
        }
    }

    public static Money ofInr(BigDecimal amount) {
        return new Money(amount, INR);
    }

    public static Money ofInr(long amount) {
        return new Money(BigDecimal.valueOf(amount), INR);
    }

    public static Money ofInr(double amount) {
        return new Money(BigDecimal.valueOf(amount), INR);
    }

    @Override
    public String toString() {
        return currency.getSymbol() + amount.toPlainString();
    }
}
