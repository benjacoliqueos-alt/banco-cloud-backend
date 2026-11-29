package cl.bancocloud.inscripciones.messaging.outbox;

import cl.bancocloud.inscripciones.messaging.InscripcionCreada;
import cl.bancocloud.inscripciones.messaging.config.MessagingProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.concurrent.TimeUnit;
import org.slf4j.*;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@ConditionalOnProperty(name="banco.messaging.enabled",havingValue="true")
public class OutboxPublisher {
    private static final Logger log=LoggerFactory.getLogger(OutboxPublisher.class);
    private final EventoPendienteRepository eventos;
    private final RabbitTemplate rabbit;
    private final ObjectMapper json;
    private final MessagingProperties config;
    public OutboxPublisher(EventoPendienteRepository eventos,RabbitTemplate rabbit,ObjectMapper json,MessagingProperties config) {
        this.eventos=eventos; this.rabbit=rabbit; this.json=json; this.config=config;
    }
    @Transactional
    public int publicarPendientes() {
        int enviados=0;
        for(var evento:eventos.findTop20ByPublicadoIsNullOrderByCreadoAsc()) {
            try {
                var correlation=new CorrelationData(java.util.UUID.randomUUID().toString());
                var message=MessageBuilder.withBody(json.writeValueAsBytes(new InscripcionCreada(1,evento.getId())))
                    .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                    .setMessageId(evento.getId().toString()).setDeliveryMode(MessageDeliveryMode.PERSISTENT).build();
                rabbit.send(config.exchange(),config.routingKey(),message,correlation);
                var confirm=correlation.getFuture().get(5,TimeUnit.SECONDS);
                if(!confirm.isAck() || correlation.getReturned()!=null)
                    throw new IllegalStateException("Publicacion sin confirmacion o sin ruta");
                evento.confirmarPublicacion();
                enviados++;
                log.info("OUTBOX_CONFIRM evento={}",evento.getId());
            } catch(Exception ex) {
                if(ex instanceof InterruptedException) Thread.currentThread().interrupt();
                // Conserva el pendiente. No falla la inscripcion ni se pierde el evento si el broker cae.
                log.warn("OUTBOX_PENDIENTE evento={} causa={}",evento.getId(),ex.getClass().getSimpleName());
                break;
            }
        }
        return enviados;
    }
}
