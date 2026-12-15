package com.monex.auth.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Cuerpo de entrada del stub de login (US-003, AC-01).
 *
 * <p>
 * El formato de {@code app} replica la regla canonica de {@code ApplicationIdValidator.FORMAT} como literal
 * case-insensitive (los valores de anotacion deben ser constantes de compilacion). La sincronia entre este literal y el
 * patron canonico la mantiene el test guardian {@code StubLoginRequestTest}: si la regla canonica cambia, la prueba
 * obliga a actualizar el literal (una sola regla, specs/modules 3.2). El controlador entrega el valor normalizado en la
 * respuesta.
 *
 * @param id
 *            identificador de la solicitud de prueba, obligatorio, de 1 a 64 caracteres
 * @param app
 *            identificador de aplicacion, obligatorio, en formato canonico de application_id
 */
public record StubLoginRequest(

        @NotBlank @Size(min = 1, max = 64) String id,

        @NotBlank @Pattern(regexp = "(?i)^[a-z0-9][a-z0-9-]{2,63}$") String app) {
}
