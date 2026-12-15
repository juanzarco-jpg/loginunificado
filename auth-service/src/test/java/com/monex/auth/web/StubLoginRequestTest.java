package com.monex.auth.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.monex.auth.common.validation.ApplicationIdValidator;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.constraints.Pattern;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas del DTO de entrada del stub de login (US-003, AC-01; SCN-001).
 *
 * <p>
 * Verifican la validacion Bean Validation de {@code id} y {@code app} y mantienen el literal case-insensitive de la
 * anotacion {@code @Pattern} sincronizado con la regla canonica {@code ApplicationIdValidator.FORMAT} (una sola
 * implementacion por regla, specs/modules 3.2).
 */
class StubLoginRequestTest {

    private static final String APP_PATTERN_LITERAL = "(?i)^[a-z0-9][a-z0-9-]{2,63}$";

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    @DisplayName("El literal de la anotacion app esta sincronizado con ApplicationIdValidator.FORMAT")
    void appPatternLiteralMatchesCanonicalFormat() throws NoSuchFieldException {
        Pattern annotation = StubLoginRequest.class.getDeclaredField("app").getAnnotation(Pattern.class);

        assertThat(annotation.regexp()).isEqualTo(APP_PATTERN_LITERAL);
        assertThat(ApplicationIdValidator.FORMAT.pattern()).isEqualTo("^[a-z0-9][a-z0-9-]{2,63}$");
    }

    @Test
    @DisplayName("Acepta id de 1 a 64 caracteres y app canonica o con mayusculas")
    void acceptsValidIdAndApp() {
        Set<jakarta.validation.ConstraintViolation<StubLoginRequest>> violations = validator
                .validate(new StubLoginRequest("req-001", "banca-personas"));

        assertThat(violations).isEmpty();
        assertThat(validator.validate(new StubLoginRequest("x", "Banca-Personas"))).isEmpty();
        assertThat(validator.validate(new StubLoginRequest("a".repeat(64), "abc"))).isEmpty();
    }

    @Test
    @DisplayName("Rechaza id vacio, id mayor a 64 y app fuera del formato canonico")
    void rejectsInvalidIdAndApp() {
        assertThat(validator.validate(new StubLoginRequest(" ", "banca-personas"))).isNotEmpty();
        assertThat(validator.validate(new StubLoginRequest("x".repeat(65), "banca-personas"))).isNotEmpty();
        assertThat(validator.validate(new StubLoginRequest("req-001", "a"))).isNotEmpty();
        assertThat(validator.validate(new StubLoginRequest("req-001", "Banca Personas!"))).isNotEmpty();
    }
}
