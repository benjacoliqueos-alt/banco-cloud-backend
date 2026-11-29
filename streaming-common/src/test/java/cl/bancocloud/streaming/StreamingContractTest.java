package cl.bancocloud.streaming;
import org.junit.jupiter.api.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Validation;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.apache.kafka.clients.producer.*;
import org.apache.kafka.common.TopicPartition;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class StreamingContractTest {
    final EventCodec codec=new EventCodec(new ObjectMapper().findAndRegisterModules(),Validation.buildDefaultValidatorFactory().getValidator());
    @Test void roundTripSinDatosPersonales(){
        var e=event();var json=codec.encode(e);
        assertThat(codec.decode(json,InscripcionRegistrada.class)).isEqualTo(e);
        assertThat(json).doesNotContain("usuarioSub","password","token");
    }
    @Test void rechazaVersionDesconocida(){assertThatThrownBy(()->codec.encode(new InscripcionRegistrada(2,UUID.randomUUID(),UUID.randomUUID(),UUID.randomUUID(),Instant.now()))).isInstanceOf(IllegalArgumentException.class);}
    @Test void rechazaJsonRoto(){assertThatThrownBy(()->codec.decode("{invalid",InscripcionRegistrada.class)).isInstanceOf(IllegalArgumentException.class);}
    @Test void rechazaPayloadIncompleto(){assertThatThrownBy(()->codec.decode("{\"schemaVersion\":1}",InscripcionRegistrada.class)).isInstanceOf(IllegalArgumentException.class);}
    @Test void rechazaTombstone(){assertThatThrownBy(()->codec.decode(null,InscripcionRegistrada.class)).isInstanceOf(IllegalArgumentException.class);}
    @Test void caidaDelBrokerConservaPendienteYOrden(){
        var repo=mock(KafkaOutboxRepository.class);KafkaTemplate<String,String> kafka=mock(KafkaTemplate.class);
        var first=entry();var second=entry();when(repo.findTop20ByPublishedAtIsNullOrderByIdAsc()).thenReturn(List.of(first,second));
        when(kafka.send(anyString(),anyString(),anyString())).thenReturn(CompletableFuture.failedFuture(new IllegalStateException("offline")));
        assertThat(new StreamingOutbox(repo,codec,kafka).publish()).isZero();
        assertThat(first.getPublishedAt()).isNull();assertThat(second.getPublishedAt()).isNull();verify(kafka,times(1)).send(anyString(),anyString(),anyString());
    }
    @Test void soloMarcaPublicadoDespuesDeConfirmacion(){
        var repo=mock(KafkaOutboxRepository.class);KafkaTemplate<String,String> kafka=mock(KafkaTemplate.class);var e=entry();
        when(repo.findTop20ByPublishedAtIsNullOrderByIdAsc()).thenReturn(List.of(e));
        var metadata=new RecordMetadata(new TopicPartition(e.getTopic(),1),0,0,0,1,1);
        when(kafka.send(e.getTopic(),e.getEventKey(),e.getPayload())).thenReturn(CompletableFuture.completedFuture(new SendResult<>(new ProducerRecord<>(e.getTopic(),e.getEventKey(),e.getPayload()),metadata)));
        assertThat(new StreamingOutbox(repo,codec,kafka).publish()).isOne();assertThat(e.getPublishedAt()).isNotNull();
    }
    InscripcionRegistrada event(){return new InscripcionRegistrada(1,UUID.randomUUID(),UUID.randomUUID(),UUID.randomUUID(),Instant.now());}
    KafkaOutboxEntry entry(){var e=event();return new KafkaOutboxEntry(e.eventId(),Topics.INSCRIPCIONES,e.beneficioId().toString(),codec.encode(e));}
}
