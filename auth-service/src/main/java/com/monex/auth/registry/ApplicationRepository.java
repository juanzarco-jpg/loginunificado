package com.monex.auth.registry;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositorio del catalogo de aplicaciones (M6).
 *
 * <p>
 * Solo lectura en F0: la escritura del catalogo (alta, versionado e historial) llega en F1/F5.
 */
public interface ApplicationRepository extends JpaRepository<ApplicationEntity, Long> {

    /**
     * Busca una aplicacion por su identificador de negocio.
     *
     * @param applicationId
     *            identificador de la aplicacion
     * @return la entidad, vacia si no existe
     */
    Optional<ApplicationEntity> findByApplicationId(String applicationId);
}
