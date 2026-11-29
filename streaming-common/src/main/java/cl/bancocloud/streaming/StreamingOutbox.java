package cl.bancocloud.streaming;

import org.springframework.context.event.EventListener;
import org.springframework.transaction.annotation.*;
import org.springframework.kafka.core.KafkaTemplate;
import org.slf4j.*;
import java.util.concurrent.TimeUnit;
public class StreamingOutbox {
    private static final Logger log=LoggerFactory.getLogger(StreamingOutbox.class);
    private final KafkaOutboxRepository entries; private final EventCodec codec;
    private final KafkaTemplate<String,String> kafka;
    public StreamingOutbox(KafkaOutboxRepository entries,EventCodec codec,KafkaTemplate<String,String> kafka){
        this.entries=entries;this.codec=codec;this.kafka=kafka;
    }
    @EventListener @Transactional(propagation=Propagation.MANDATORY)
    public void enqueue(InscripcionRegistrada e){entries.save(new KafkaOutboxEntry(e.eventId(),Topics.INSCRIPCIONES,e.beneficioId().toString(),codec.encode(e)));}
    @EventListener @Transactional(propagation=Propagation.MANDATORY)
    public void enqueue(BeneficioActualizado e){entries.save(new KafkaOutboxEntry(e.eventId(),Topics.BENEFICIOS,e.beneficioId().toString(),codec.encode(e)));}
    @Transactional
    public int publish(){
        int sent=0;
        for(var e:entries.findTop20ByPublishedAtIsNullOrderByIdAsc()){
            try {
                var result=kafka.send(e.getTopic(),e.getEventKey(),e.getPayload()).get(15,TimeUnit.SECONDS);
                e.confirmed(); sent++;
                log.info("KAFKA_CONFIRM event={} topic={} partition={} offset={}",e.getEventId(),e.getTopic(),result.getRecordMetadata().partition(),result.getRecordMetadata().offset());
            } catch(Exception ex){
                if(ex instanceof InterruptedException)Thread.currentThread().interrupt();
                log.warn("KAFKA_PENDING event={} topic={} cause={}",e.getEventId(),e.getTopic(),ex.getClass().getSimpleName());
                break; // Conserva el evento y el orden. La transaccion de negocio ya fue confirmada.
            }
        }return sent;
    }
}
