package cl.bancocloud.analitica;
import cl.bancocloud.analitica.domain.*;
import cl.bancocloud.analitica.service.AnalyticsService;
import cl.bancocloud.streaming.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import java.util.UUID;
import java.time.Instant;
import java.math.BigDecimal;
import static org.assertj.core.api.Assertions.*;
@DataJpaTest(showSql=false,properties="spring.jpa.hibernate.ddl-auto=create-drop") @Import(AnalyticsService.class)
class AnalyticsPersistenceTest {
    @Autowired AnalyticsService service;@Autowired EnrollmentRepository enrollments;@Autowired BenefitRepository benefits;@Autowired AuditEventRepository audit;
    @Test void reentregaNoDuplicaInscripcion(){var e=new InscripcionRegistrada(1,UUID.randomUUID(),UUID.randomUUID(),UUID.randomUUID(),Instant.now());service.enroll(e);service.enroll(e);assertThat(enrollments.count()).isOne();}
    @Test void eventoAntiguoNoRevierteCatalogo(){var id=UUID.randomUUID();service.catalog(benefit(id,3,"Nuevo"));service.catalog(benefit(id,1,"Viejo"));assertThat(benefits.findById(id).orElseThrow().getNombre()).isEqualTo("Nuevo");}
    @Test void auditoriaEsIndependienteEIdempotente(){var id=UUID.randomUUID();service.audit(id,Topics.BENEFICIOS);service.audit(id,Topics.BENEFICIOS);assertThat(audit.count()).isOne();assertThat(enrollments.count()).isZero();}
    @Test void inscripcionAntesDelCatalogoNoSePierde(){var id=UUID.randomUUID();service.enroll(new InscripcionRegistrada(1,UUID.randomUUID(),UUID.randomUUID(),id,Instant.now()));assertThat(service.summary().get("totalInscripciones")).isEqualTo(1L);service.catalog(benefit(id,0,"Beneficio"));assertThat(service.summary().get("beneficios").toString()).contains("Beneficio","inscripciones=1");}
    BeneficioActualizado benefit(UUID id,long version,String name){return new BeneficioActualizado(1,UUID.randomUUID(),id,version,name,new BigDecimal("10.00"),true,null,Instant.now());}
}
