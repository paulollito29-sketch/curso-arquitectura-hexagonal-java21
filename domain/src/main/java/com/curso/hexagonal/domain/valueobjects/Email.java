package com.curso.hexagonal.domain.valueobjects;

import com.curso.hexagonal.domain.exceptions.InvalidValueException;
import java.util.regex.Pattern;

/**
 * Value Object para representar y validar direcciones de correo electrónico.
 */
public record Email(String value) {

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
        "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    );

    public Email {
        if (value == null || value.isBlank()) {
            throw new InvalidValueException("El correo electrónico no puede estar vacío.");
        }
        String trimmed = value.trim();
        if (!EMAIL_PATTERN.matcher(trimmed).matches()) {
            throw new InvalidValueException("El correo electrónico tiene un formato inválido: " + value);
        }
        value = trimmed.toLowerCase();
    }

    @Override
    public String toString() {
        return value;
    }
}
