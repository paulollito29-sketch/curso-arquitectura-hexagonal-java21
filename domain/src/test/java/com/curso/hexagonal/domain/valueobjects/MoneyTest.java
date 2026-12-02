package com.curso.hexagonal.domain.valueobjects;

import com.curso.hexagonal.domain.exceptions.InvalidValueException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Currency;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoneyTest {

    @Test
    @DisplayName("Debe sumar dos importes de la misma divisa correctamente")
    void shouldAddMoneyWithSameCurrency() {
        Money m1 = Money.usd(50.25);
        Money m2 = Money.usd(25.50);

        Money result = m1.add(m2);

        assertThat(result.amount()).isEqualByComparingTo(new BigDecimal("75.75"));
        assertThat(result.currency()).isEqualTo(Currency.getInstance("USD"));
    }

    @Test
    @DisplayName("Debe lanzar excepción al intentar sumar divisas distintas")
    void shouldThrowExceptionWhenAddingDifferentCurrencies() {
        Money usd = Money.usd(100.00);
        Money eur = Money.of(100.00, "EUR");

        assertThatThrownBy(() -> usd.add(eur))
            .isInstanceOf(InvalidValueException.class)
            .hasMessageContaining("diferentes divisas");
    }

    @Test
    @DisplayName("Debe lanzar excepción si se intenta crear importe negativo")
    void shouldThrowExceptionForNegativeAmount() {
        assertThatThrownBy(() -> Money.usd(-10.00))
            .isInstanceOf(InvalidValueException.class)
            .hasMessageContaining("no puede ser negativo");
    }

    @Test
    @DisplayName("Debe multiplicar por una cantidad positiva correctamente")
    void shouldMultiplyCorrectly() {
        Money unitPrice = Money.usd(19.99);
        Money total = unitPrice.multiply(3);

        assertThat(total.amount()).isEqualByComparingTo(new BigDecimal("59.97"));
    }

    @Test
    @DisplayName("Debe lanzar excepción al multiplicar por un factor negativo")
    void shouldThrowExceptionWhenMultiplyingByNegativeFactor() {
        Money unitPrice = Money.usd(10.00);

        assertThatThrownBy(() -> unitPrice.multiply(-2))
            .isInstanceOf(InvalidValueException.class)
            .hasMessageContaining("factor negativo");
    }

    @Test
    @DisplayName("Debe restar dos importes de la misma divisa sin generar saldo negativo")
    void shouldSubtractMoneyWithSameCurrency() {
        Money m1 = Money.usd(100.00);
        Money m2 = Money.usd(35.40);

        Money result = m1.subtract(m2);

        assertThat(result.amount()).isEqualByComparingTo(new BigDecimal("64.60"));
        assertThat(result.currency()).isEqualTo(Currency.getInstance("USD"));
    }

    @Test
    @DisplayName("Debe lanzar excepción cuando la resta produce un saldo negativo")
    void shouldThrowExceptionWhenSubtractionProducesNegativeBalance() {
        Money m1 = Money.usd(20.00);
        Money m2 = Money.usd(50.00);

        assertThatThrownBy(() -> m1.subtract(m2))
            .isInstanceOf(InvalidValueException.class)
            .hasMessageContaining("saldo negativo");
    }

    @Test
    @DisplayName("Debe aplicar redondeo bancario HALF_EVEN a dos decimales")
    void shouldRoundHalfEvenToTwoDecimals() {
        Money evenDown = Money.usd(new BigDecimal("10.005"));
        Money evenUp = Money.usd(new BigDecimal("10.015"));

        assertThat(evenDown.amount()).isEqualByComparingTo(new BigDecimal("10.00"));
        assertThat(evenUp.amount()).isEqualByComparingTo(new BigDecimal("10.02"));
    }

    @Test
    @DisplayName("Debe identificar correctamente importes en cero y comparar montos de igual divisa")
    void shouldCheckZeroAndCompareAmounts() {
        Money zero = Money.zero(Currency.getInstance("USD"));
        Money small = Money.usd(10.00);
        Money large = Money.usd(25.00);

        assertThat(zero.isZero()).isTrue();
        assertThat(small.isZero()).isFalse();
        assertThat(large.isGreaterThan(small)).isTrue();
        assertThat(small.isGreaterThan(large)).isFalse();
        assertThat(small.compareTo(large)).isNegative();
    }

    @Test
    @DisplayName("Debe rechazar importe nulo y divisa nula en construcción")
    void shouldRejectNullAmountOrCurrency() {
        assertThatThrownBy(() -> Money.usd((BigDecimal) null))
            .isInstanceOf(InvalidValueException.class)
            .hasMessageContaining("no puede ser nulo");

        assertThatThrownBy(() -> Money.of(BigDecimal.TEN, null))
            .isInstanceOf(NullPointerException.class)
            .hasMessageContaining("divisa monetaria");
    }
}
