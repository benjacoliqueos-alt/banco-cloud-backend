package cl.bancocloud.analitica.messaging;

import org.springframework.context.annotation.*;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.*;
import org.springframework.util.backoff.FixedBackOff;
import org.apache.kafka.common.TopicPartition;
import cl.bancocloud.streaming.EventCodec;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Validator;
import org.slf4j.*;
@Configuration
public class ConsumerConfiguration {
    private static final Logger log=LoggerFactory.getLogger(ConsumerConfiguration.class);
    @Bean EventCodec eventCodec(ObjectMapper mapper,Validator validator){return new EventCodec(mapper,validator);}
    @Bean DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String,String> template){
        var recoverer=new DeadLetterPublishingRecoverer(template,(record,ex)->new TopicPartition(record.topic()+".dlt",record.partition()));
        recoverer.setFailIfSendResultIsError(true);
        var handler=new DefaultErrorHandler(recoverer,new FixedBackOff(1000L,2L));
        handler.addNotRetryableExceptions(IllegalArgumentException.class);
        handler.setRetryListeners((record,ex,attempt)->log.warn("KAFKA_ERROR topic={} partition={} offset={} attempt={} cause={}",record.topic(),record.partition(),record.offset(),attempt,ex.getClass().getSimpleName()));
        return handler;
    }
}
