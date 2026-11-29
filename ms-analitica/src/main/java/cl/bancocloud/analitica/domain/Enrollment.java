package cl.bancocloud.analitica.domain;

import jakarta.persistence.*;
import java.util.UUID;
import java.time.Instant;
import cl.bancocloud.streaming.InscripcionRegistrada;
@Entity @Table(name="analytics_enrollments")
public class Enrollment {
    @Id private UUID id;
    @Column(nullable=false) private UUID beneficioId;
    @Column(nullable=false) private Instant occurredAt;
    protected Enrollment(){}
    public Enrollment(InscripcionRegistrada e){id=e.inscripcionId();beneficioId=e.beneficioId();occurredAt=e.occurredAt();}
}
