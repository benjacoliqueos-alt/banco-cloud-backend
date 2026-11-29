package cl.bancocloud.inscripciones.messaging;

import cl.bancocloud.inscripciones.comprobantes.ComprobanteService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import java.io.IOException;
import org.slf4j.*;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name="banco.messaging.enabled",havingValue="true")
public class ComprobanteListener {
    private static final Logger log=LoggerFactory.getLogger(ComprobanteListener.class);
    private final ComprobanteService service;
    private final ObjectMapper json;
    private final RetryTemplate retry;
    public ComprobanteListener(ComprobanteService service,ObjectMapper json,RetryTemplate comprobantesRetry) {
        this.service=service; this.json=json; this.retry=comprobantesRetry;
    }
    @RabbitListener(queues="#{comprobantesQueue.name}",containerFactory="comprobantesListenerFactory")
    public void consumir(Message message,Channel channel) throws IOException {
        long tag=message.getMessageProperties().getDeliveryTag();
        InscripcionCreada evento;
        try {
            if(message.getBody().length>4096) throw new IllegalArgumentException("Evento demasiado grande");
            evento=json.readValue(message.getBody(),InscripcionCreada.class);
            if(evento==null) throw new IllegalArgumentException("Evento nulo");
            retry.execute(context -> {
                if(context.getRetryCount()>0)
                    log.warn("COMPROBANTE_REINTENTO evento={} intento={}",evento.inscripcionId(),context.getRetryCount()+1);
                service.generar(evento.inscripcionId());
                return null;
            });
        } catch(Exception ex) {
            // Error permanente: sin reintento. Transitorio: tras agotar el limite, NACK sin requeue -> DLQ.
            log.error("COMPROBANTE_DLQ deliveryTag={} causa={}",tag,ex.getClass().getSimpleName());
            channel.basicNack(tag,false,false);
            return;
        }
        // Fuera del catch: un fallo al enviar ACK no debe producir un segundo NACK sobre la misma entrega.
        // El servicio transaccional ya hizo commit antes de llegar aqui.
        channel.basicAck(tag,false);
        log.info("COMPROBANTE_ACK evento={}",evento.inscripcionId());
    }
}
