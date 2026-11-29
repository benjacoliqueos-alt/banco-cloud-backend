package cl.bancocloud.inscripciones.messaging.outbox;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="inscripcion_outbox")
public class EventoPendiente {
    @Id private UUID id;
    @Column(nullable=false) private Instant creado;
    private Instant publicado;
    protected EventoPendiente() { }
    public EventoPendiente(UUID inscripcionId) { id=inscripcionId; creado=Instant.now(); }
    public UUID getId() { return id; }
    public Instant getPublicado() { return publicado; }
    public void confirmarPublicacion() { publicado=Instant.now(); }
}
