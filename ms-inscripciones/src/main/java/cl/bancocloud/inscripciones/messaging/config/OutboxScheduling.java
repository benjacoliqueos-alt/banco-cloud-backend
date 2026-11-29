package cl.bancocloud.inscripciones.messaging.config;

import cl.bancocloud.inscripciones.messaging.outbox.OutboxPublisher;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.*;

@Configuration
@EnableScheduling
@ConditionalOnProperty(name={"banco.messaging.enabled","banco.messaging.polling-enabled"},havingValue="true")
public class OutboxScheduling {
    private final OutboxPublisher publisher;
    public OutboxScheduling(OutboxPublisher publisher) { this.publisher=publisher; }
    @Scheduled(fixedDelayString="${banco.messaging.poll-delay-ms:5000}")
    public void publicar() { publisher.publicarPendientes(); }
}
