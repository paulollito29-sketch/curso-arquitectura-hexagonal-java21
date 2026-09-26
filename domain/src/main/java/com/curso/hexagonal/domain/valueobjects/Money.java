package com.curso.hexagonal.domain.valueobjects;

import com.curso.hexagonal.domain.exceptions.InvalidValueException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;
import java.util.Objects;

/**
 * Value Object para representar importes monetarios con divisa e invariantes estrictas.
 * Evita el antipatrón 'Primitive Obsession' (usar double/BigDecimal sin divisa).
 */
public record Money(BigDecimal amount, Currency currency) implements Comparable<Money> {

    public static final Currency DEFAULT_CURRENCY = Currency.getInstance("USD");

    public Money {
        Objects.requireNonNull(currency, "La divisa monetaria no puede ser nula.");
        if (amount == null) {
            throw new InvalidValueException("El importe monetario no puede ser nulo.");
        }
        if (amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new InvalidValueException("El importe monetario no puede ser negativo: " + amount);
        }
        amount = amount.setScale(2, RoundingMode.HALF_EVEN);
    }

    public static Money of(BigDecimal amount, Currency currency) {
        return new Money(amount, currency);
    }

    public static Money of(double amount, String currencyCode) {
        return new Money(BigDecimal.valueOf(amount), Currency.getInstance(currencyCode));
    }

    public static Money usd(double amount) {
        return new Money(BigDecimal.valueOf(amount), DEFAULT_CURRENCY);
    }

    public static Money usd(BigDecimal amount) {
        return new Money(amount, DEFAULT_CURRENCY);
    }

    public static Money zero(Currency currency) {
        return new Money(BigDecimal.ZERO, currency);
    }

    public Money add(Money other) {
        validateSameCurrency(other);
        return new Money(this.amount.add(other.amount), this.currency);
    }

    public Money subtract(Money other) {
        validateSameCurrency(other);
        BigDecimal result = this.amount.subtract(other.amount);
        if (result.compareTo(BigDecimal.ZERO) < 0) {
            throw new InvalidValueException("La resta monetaria produce un saldo negativo: " + result);
        }
        return new Money(result, this.currency);
    }

    public Money multiply(int factor) {
        if (factor < 0) {
            throw new InvalidValueException("No se puede multiplicar un importe monetario por un factor negativo: " + factor);
        }
        return new Money(this.amount.multiply(BigDecimal.valueOf(factor)), this.currency);
    }

    public boolean isGreaterThan(Money other) {
        validateSameCurrency(other);
        return this.amount.compareTo(other.amount) > 0;
    }

    public boolean isZero() {
        return this.amount.compareTo(BigDecimal.ZERO) == 0;
    }

    private void validateSameCurrency(Money other) {
        Objects.requireNonNull(other, "El importe a operar no puede ser nulo.");
        if (!this.currency.equals(other.currency)) {
            throw new InvalidValueException(String.format(
                "No se pueden operar importes con diferentes divisas: '%s' y '%s'",
                this.currency.getCurrencyCode(), other.currency.getCurrencyCode()
            ));
        }
    }

    @Override
    public int compareTo(Money o) {
        validateSameCurrency(o);
        return this.amount.compareTo(o.amount);
    }

    @Override
    public String toString() {
        return amount + " " + currency.getCurrencyCode();
    }
}
