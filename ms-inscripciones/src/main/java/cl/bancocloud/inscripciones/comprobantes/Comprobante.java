package cl.bancocloud.inscripciones.comprobantes;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="comprobantes_inscripcion")
public class Comprobante {
    @Id private UUID inscripcionId;
    @Column(nullable=false,unique=true) private String folio;
    @Column(nullable=false) private Instant generado;
    protected Comprobante() { }
    public Comprobante(UUID id) { inscripcionId=id; folio="BC-"+id; generado=Instant.now(); }
    public UUID getInscripcionId() { return inscripcionId; }
    public String getFolio() { return folio; }
    public Instant getGenerado() { return generado; }
}
