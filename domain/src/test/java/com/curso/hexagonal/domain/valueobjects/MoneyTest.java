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
}
