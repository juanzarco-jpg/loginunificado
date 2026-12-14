package com.monex.auth.web;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Ruta interna protegida usada para verificar la cadena de seguridad (AC-05).
 *
 * <p>
 * No forma parte del contrato publico: los endpoints de autenticacion y administracion se implementan en F2 y F5.
 */
@RestController
@RequestMapping("/api/v1/internal")
public class InternalPingController {

    @GetMapping("/ping")
    public Map<String, String> ping() {
        return Map.of("status", "UP");
    }
}
