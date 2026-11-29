package cl.bancocloud.inscripciones;
import cl.bancocloud.inscripciones.service.InscripcionService;
import cl.bancocloud.inscripciones.repository.InscripcionRepository;
import cl.bancocloud.inscripciones.messaging.outbox.EventoPendienteRepository;
import cl.bancocloud.streaming.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import java.util.UUID;
import static org.assertj.core.api.Assertions.*;
@SpringBootTest(properties={"banco.streaming.enabled=true","banco.streaming.scheduler-enabled=false","banco.security.issuer=http://localhost/realm","banco.security.jwks=http://localhost/certs","banco.security.audience=banco-cloud-api","banco.usuarios-url=http://localhost:8082","banco.beneficios-url=http://localhost:8081"})
class StreamingOutboxTransactionTest {
    @Autowired InscripcionService service;@Autowired InscripcionRepository inscriptions;@Autowired EventoPendienteRepository rabbit;
    @Autowired KafkaOutboxRepository kafka;@Autowired PlatformTransactionManager manager;@MockitoBean KafkaTemplate<String,String> template;
    @Test void guardaNegocioYAmbosOutboxAtomicos(){new TransactionTemplate(manager).executeWithoutResult(status->{long oldKafka=kafka.count(),oldRabbit=rabbit.count();service.crear("test-stream",UUID.randomUUID());assertThat(kafka.count()).isEqualTo(oldKafka+1);assertThat(rabbit.count()).isEqualTo(oldRabbit+1);status.setRollbackOnly();});}
    @Test void rollbackNoDejaEventosNiInscripcion(){long a=inscriptions.count(),b=kafka.count(),c=rabbit.count();new TransactionTemplate(manager).executeWithoutResult(status->{service.crear("rollback-stream",UUID.randomUUID());status.setRollbackOnly();});assertThat(inscriptions.count()).isEqualTo(a);assertThat(kafka.count()).isEqualTo(b);assertThat(rabbit.count()).isEqualTo(c);}
}
