package cl.bancocloud.inscripciones.messaging.outbox;

import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface EventoPendienteRepository extends JpaRepository<EventoPendiente, UUID> {
    // Serializa publicadores concurrentes. Nunca confirma publicado antes del publisher confirm.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<EventoPendiente> findTop20ByPublicadoIsNullOrderByCreadoAsc();
}
