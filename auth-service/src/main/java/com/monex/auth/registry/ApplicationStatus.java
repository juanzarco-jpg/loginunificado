package com.monex.auth.registry;

/**
 * Estado de una aplicacion en el catalogo (specs/architecture 10.1).
 *
 * <p>
 * Una aplicacion inactiva se rechaza de forma controlada (CB-02).
 */
public enum ApplicationStatus {

    ACTIVE,
    INACTIVE
}
