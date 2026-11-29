package cl.bancocloud.inscripciones.repository;

import cl.bancocloud.inscripciones.domain.Inscripcion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface InscripcionRepository extends JpaRepository<Inscripcion, UUID> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select i from Inscripcion i where i.id = :id")
    java.util.Optional<Inscripcion> findForComprobante(@org.springframework.data.repository.query.Param("id") UUID id);
    Page<Inscripcion> findByUsuarioSub(String usuarioSub, Pageable pageable);
    boolean existsByUsuarioSubAndBeneficioId(String usuarioSub, UUID beneficioId);
}
