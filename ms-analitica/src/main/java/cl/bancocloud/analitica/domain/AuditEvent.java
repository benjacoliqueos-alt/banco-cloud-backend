package cl.bancocloud.analitica.domain;

import jakarta.persistence.*;
import java.util.UUID;
import java.time.Instant;
@Entity @Table(name="analytics_audit")
public class AuditEvent {
    @Id private UUID id;
    @Column(nullable=false) private String topic;
    @Column(nullable=false) private Instant receivedAt;
    protected AuditEvent(){}
    public AuditEvent(UUID id,String topic){this.id=id;this.topic=topic;this.receivedAt=Instant.now();}
}
