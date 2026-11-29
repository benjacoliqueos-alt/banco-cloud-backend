package cl.bancocloud.inscripciones.messaging;

import cl.bancocloud.inscripciones.messaging.outbox.*;
import cl.bancocloud.inscripciones.messaging.config.MessagingProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;

class OutboxPublisherTest {
    EventoPendienteRepository repository=mock(EventoPendienteRepository.class);
    RabbitTemplate rabbit=mock(RabbitTemplate.class);
    MessagingProperties config=new MessagingProperties("ex","q","rk","dlx","dlq","dead",3,1);
    OutboxPublisher publisher=new OutboxPublisher(repository,rabbit,new ObjectMapper(),config);
    EventoPendiente evento=new EventoPendiente(UUID.randomUUID());
    void pending() { when(repository.findTop20ByPublicadoIsNullOrderByCreadoAsc()).thenReturn(List.of(evento)); }
    @Test void confirmaLaPublicacionPersistente() {
        pending();
        doAnswer(call -> {
            Message message=call.getArgument(2);
            assertThat(message.getMessageProperties().getDeliveryMode()).isEqualTo(MessageDeliveryMode.PERSISTENT);
            CorrelationData correlation=call.getArgument(3);
            correlation.getFuture().complete(new CorrelationData.Confirm(true,null));
            return null;
        }).when(rabbit).send(eq("ex"),eq("rk"),any(Message.class),any(CorrelationData.class));
        assertThat(publisher.publicarPendientes()).isEqualTo(1);
        assertThat(evento.getPublicado()).isNotNull();
    }
    @Test void caidaDelBrokerConservaPendiente() {
        pending();
        doThrow(new org.springframework.amqp.AmqpConnectException(new java.net.ConnectException()))
            .when(rabbit).send(anyString(),anyString(),any(Message.class),any(CorrelationData.class));
        assertThat(publisher.publicarPendientes()).isZero();
        assertThat(evento.getPublicado()).isNull();
    }
    @Test void returnAunqueTengaAckNoMarcaPublicado() {
        pending();
        doAnswer(call -> {
            CorrelationData correlation=call.getArgument(3);
            correlation.setReturned(new ReturnedMessage(call.getArgument(2),312,"NO_ROUTE","ex","rk"));
            correlation.getFuture().complete(new CorrelationData.Confirm(true,null)); return null;
        }).when(rabbit).send(anyString(),anyString(),any(Message.class),any(CorrelationData.class));
        assertThat(publisher.publicarPendientes()).isZero();
        assertThat(evento.getPublicado()).isNull();
    }
}
