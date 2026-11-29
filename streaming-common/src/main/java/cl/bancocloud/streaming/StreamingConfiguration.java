package cl.bancocloud.streaming;

import org.springframework.context.annotation.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.kafka.core.KafkaTemplate;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Validator;
@Configuration @EnableScheduling
@ConditionalOnProperty(name="banco.streaming.enabled",havingValue="true")
@EntityScan("cl.bancocloud") @EnableJpaRepositories("cl.bancocloud")
public class StreamingConfiguration {
    @Bean EventCodec eventCodec(ObjectMapper mapper,Validator validator){return new EventCodec(mapper,validator);}
    @Bean StreamingOutbox streamingOutbox(KafkaOutboxRepository repo,EventCodec codec,KafkaTemplate<String,String> kafka){return new StreamingOutbox(repo,codec,kafka);}
    @Bean @ConditionalOnProperty(name="banco.streaming.scheduler-enabled",havingValue="true",matchIfMissing=true)
    OutboxSchedule outboxSchedule(StreamingOutbox outbox){return new OutboxSchedule(outbox);}
}
