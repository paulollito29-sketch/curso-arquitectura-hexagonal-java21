package com.curso.hexagonal.bootloader;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Punto de entrada principal (Bootloader / Assembler) de la aplicación Spring Boot.
 * 
 * Regla de Arquitectura Hexagonal:
 * El Bootloader actúa como el pegamento (Wiring) de la aplicación.
 * Conoce todos los módulos para ensamblarlos e iniciar el contenedor IoC,
 * pero las capas internas (Domain y Application) no conocen este módulo ni dependen de él.
 */
@SpringBootApplication(scanBasePackages = {
    "com.curso.hexagonal.bootloader",
    "com.curso.hexagonal.infrastructure"
})
@EntityScan(basePackages = "com.curso.hexagonal.infrastructure.adapters.out.persistence.jpa")
@EnableJpaRepositories(basePackages = "com.curso.hexagonal.infrastructure.adapters.out.persistence.jpa")
public class HexagonalApplication {

    public static void main(String[] args) {
        SpringApplication.run(HexagonalApplication.class, args);
    }
}
