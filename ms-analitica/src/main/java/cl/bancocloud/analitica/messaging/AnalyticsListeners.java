package cl.bancocloud.analitica.messaging;

import cl.bancocloud.streaming.*;
import cl.bancocloud.analitica.service.AnalyticsService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.slf4j.*;
@Component
public class AnalyticsListeners {
    private static final Logger log=LoggerFactory.getLogger(AnalyticsListeners.class);
    private final EventCodec codec;private final AnalyticsService service;
    public AnalyticsListeners(EventCodec c,AnalyticsService s){codec=c;service=s;}
    @KafkaListener(topics=Topics.INSCRIPCIONES,groupId=Topics.ANALITICA,concurrency="${banco.streaming.concurrency:3}")
    public void enroll(ConsumerRecord<String,String> r){var e=codec.decode(r.value(),InscripcionRegistrada.class);key(r,e.beneficioId().toString());service.enroll(e);log(r,e.eventId());}
    @KafkaListener(topics=Topics.BENEFICIOS,groupId=Topics.ANALITICA,concurrency="${banco.streaming.concurrency:3}")
    public void catalog(ConsumerRecord<String,String> r){var e=codec.decode(r.value(),BeneficioActualizado.class);key(r,e.beneficioId().toString());service.catalog(e);log(r,e.eventId());}
    @KafkaListener(topics={Topics.INSCRIPCIONES,Topics.BENEFICIOS},groupId=Topics.AUDITORIA,concurrency="${banco.streaming.concurrency:3}")
    public void audit(ConsumerRecord<String,String> r){
        java.util.UUID id;
        if(r.topic().equals(Topics.INSCRIPCIONES)){var e=codec.decode(r.value(),InscripcionRegistrada.class);key(r,e.beneficioId().toString());id=e.eventId();}
        else {var e=codec.decode(r.value(),BeneficioActualizado.class);key(r,e.beneficioId().toString());id=e.eventId();}
        service.audit(id,r.topic());
    }
    private void key(ConsumerRecord<String,String> r,String id){if(!id.equals(r.key()))throw new IllegalArgumentException("La key debe coincidir con beneficioId");}
    private void log(ConsumerRecord<String,String> r,Object id){log.info("KAFKA_PROCESSED event={} topic={} partition={} offset={}",id,r.topic(),r.partition(),r.offset());}
}
