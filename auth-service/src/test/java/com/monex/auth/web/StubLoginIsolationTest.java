package com.monex.auth.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.monex.auth.common.context.RequestContextProvider;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Prueba estructural de aislamiento del stub de login (US-003, AC-03; SCN-003).
 *
 * <p>
 * Por reflexion comprueba que el controlador del stub no inyecta el catalogo de aplicaciones, los adaptadores de Entra
 * ID o WSO2, el emisor de tokens, el registro de auditoria ni persistencia, y que no usa clientes HTTP: el endpoint es
 * puro contrato HTTP sin llamadas de red ni consultas a la base de datos. La ausencia de token/claims/jti en la
 * respuesta real la verifica {@code StubLoginEndpointIT} contra el contexto completo.
 */
class StubLoginIsolationTest {

    private static final String FORBIDDEN_TYPES = "(ApplicationRegistry|IdentityProvider|EntraIdProvider"
            + "|Wso2Provider|TokenService|AuditRecorder|ApplicationRepository|DataSource|RestTemplate|WebClient"
            + "|JpaRepository|EntityManager)";

    @Test
    @DisplayName("El controlador solo depende del contexto de correlacion")
    void controllerInjectsOnlyRequestContextProvider() {
        assertThat(StubLoginController.class.getDeclaredConstructors()).hasSize(1);
        for (Class<?> parameter : StubLoginController.class.getDeclaredConstructors()[0].getParameterTypes()) {
            assertThat(parameter).isEqualTo(RequestContextProvider.class);
        }
        for (Field field : StubLoginController.class.getDeclaredFields()) {
            if (java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
                assertThat(field.getType()).as("constante %s", field.getName()).isEqualTo(String.class);
            } else {
                assertThat(field.getType()).as("campo %s", field.getName()).isEqualTo(RequestContextProvider.class);
            }
        }
    }

    @Test
    @DisplayName("Ni el controlador ni los DTO referencian catalogo, proveedores, auditoria, persistencia ni red")
    void stubTypesDeclareNoExternalDependencies() {
        for (Class<?> type : new Class<?>[]{StubLoginController.class, StubLoginRequest.class,
                StubLoginResponse.class}) {
            assertThat(signatureOf(type)).doesNotContainPattern(FORBIDDEN_TYPES);
        }
    }

    @Test
    @DisplayName("La respuesta solo lleva datos del stub: sin campos de token, claims o sesion")
    void responseCarriesOnlyStubData() {
        Set<Class<?>> allowed = Set.of(String.class, boolean.class, Instant.class, StubLoginResponse.Received.class);

        for (Field field : StubLoginResponse.class.getDeclaredFields()) {
            assertThat(allowed).as("campo %s de tipo %s", field.getName(), field.getType()).contains(field.getType());
        }
    }

    private static String signatureOf(Class<?> type) {
        StringBuilder signature = new StringBuilder();
        for (Field field : type.getDeclaredFields()) {
            signature.append(field.getType().getName()).append(' ');
        }
        for (Method method : type.getDeclaredMethods()) {
            signature.append(method.getReturnType().getName()).append(' ');
            for (Class<?> parameter : method.getParameterTypes()) {
                signature.append(parameter.getName()).append(' ');
            }
        }
        return signature.toString();
    }
}
