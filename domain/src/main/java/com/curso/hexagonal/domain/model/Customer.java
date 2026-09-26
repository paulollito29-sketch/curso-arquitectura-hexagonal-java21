package com.curso.hexagonal.domain.model;

import com.curso.hexagonal.domain.exceptions.InvalidValueException;
import com.curso.hexagonal.domain.valueobjects.CustomerId;
import com.curso.hexagonal.domain.valueobjects.Email;
import java.util.Objects;

/**
 * Entidad de Dominio que representa al Cliente solicitante de pedidos.
 */
public class Customer {

    private final CustomerId id;
    private String fullName;
    private Email email;

    public Customer(CustomerId id, String fullName, Email email) {
        this.id = Objects.requireNonNull(id, "El ID del cliente no puede ser nulo");
        setFullName(fullName);
        setEmail(email);
    }

    public CustomerId getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        if (fullName == null || fullName.trim().length() < 2) {
            throw new InvalidValueException("El nombre completo del cliente debe tener al menos 2 caracteres.");
        }
        this.fullName = fullName.trim();
    }

    public Email getEmail() {
        return email;
    }

    public void setEmail(Email email) {
        this.email = Objects.requireNonNull(email, "El correo electrónico no puede ser nulo.");
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Customer customer)) return false;
        return Objects.equals(id, customer.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
