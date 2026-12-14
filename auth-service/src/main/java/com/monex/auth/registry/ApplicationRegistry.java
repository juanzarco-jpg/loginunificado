package com.monex.auth.registry;

import com.monex.auth.common.context.RequestContext;

import java.util.List;
import java.util.Optional;

/**
 * Contrato del catalogo de aplicaciones autorizadas (specs/modules 4.4).
 *
 * <p>
 * El catalogo es la unica fuente de verdad del enrutamiento (DEC-005).
 */
public interface ApplicationRegistry {

    /**
     * Busca una aplicacion por su identificador.
     *
     * @param applicationId
     *            identificador de la aplicacion
     * @return vista de la aplicacion, vacia si no existe
     */
    Optional<ApplicationView> findByApplicationId(String applicationId);

    /**
     * Alta de una aplicacion.
     *
     * @param command
     *            datos de la aplicacion
     * @param context
     *            contexto de la operacion
     * @return vista persistida
     */
    ApplicationView save(ApplicationCommand command, RequestContext context);

    /**
     * Activa o desactiva una aplicacion.
     *
     * @param applicationId
     *            identificador de la aplicacion
     * @param status
     *            nuevo estado
     * @param context
     *            contexto de la operacion
     * @return vista actualizada
     */
    ApplicationView updateStatus(String applicationId, ApplicationStatus status, RequestContext context);

    /**
     * Historial de cambios de una aplicacion.
     *
     * @param applicationId
     *            identificador de la aplicacion
     * @return entradas del historial, de la mas reciente a la mas antigua
     */
    List<ApplicationHistoryView> history(String applicationId);
}
