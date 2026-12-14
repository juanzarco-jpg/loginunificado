package com.monex.auth.common.dto;

/**
 * Canal de autenticacion de una aplicacion (specs/modules 3.1).
 *
 * <p>
 * Tipado global de M0: lo comparten el enrutamiento, los adaptadores de proveedor y el modelo canonico de claims sin
 * que estos dependan entre si.
 */
public enum AuthenticationChannel {

    /** Identidad interna: Microsoft Entra ID con MFA nativo (RF-006). */
    ENTRA_ID,

    /** Identidad externa: WSO2 on-premise via enlace privado Axtel (RF-007). */
    WSO2
}
