package cl.bancocloud.analitica.domain;

import jakarta.persistence.*;
import java.util.UUID;
import java.math.BigDecimal;
import cl.bancocloud.streaming.BeneficioActualizado;
@Entity @Table(name="analytics_benefits")
public class Benefit {
    @Id private UUID id;
    @Version private long lockVersion;
    private long aggregateVersion;
    @Column(nullable=false,length=150) private String nombre;
    @Column(nullable=false,precision=5,scale=2) private BigDecimal descuento;
    private boolean disponible;
    protected Benefit(){}
    public Benefit(BeneficioActualizado e){id=e.beneficioId();aggregateVersion=-1;apply(e);}
    public void apply(BeneficioActualizado e){if(e.aggregateVersion()>aggregateVersion){aggregateVersion=e.aggregateVersion();nombre=e.nombre();descuento=e.descuento();disponible=e.disponible();}}
    public UUID getId(){return id;} public String getNombre(){return nombre;}
    public BigDecimal getDescuento(){return descuento;} public boolean isDisponible(){return disponible;}
}
