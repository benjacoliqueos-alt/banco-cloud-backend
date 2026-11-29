package cl.bancocloud.inscripciones.messaging.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.amqp.SimpleRabbitListenerContainerFactoryConfigurer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.*;
import org.springframework.dao.TransientDataAccessException;
import org.springframework.retry.support.RetryTemplate;

@Configuration
@ConditionalOnProperty(name="banco.messaging.enabled", havingValue="true")
@EnableConfigurationProperties(MessagingProperties.class)
public class MessagingConfiguration {
    @Bean public DirectExchange inscripcionesExchange(MessagingProperties p) {
        return new DirectExchange(p.exchange(),true,false);
    }
    @Bean public DirectExchange comprobantesDlx(MessagingProperties p) {
        return new DirectExchange(p.deadLetterExchange(),true,false);
    }
    @Bean public Queue comprobantesQueue(MessagingProperties p) {
        return QueueBuilder.durable(p.queue()).quorum()
            .deadLetterExchange(p.deadLetterExchange()).deadLetterRoutingKey(p.deadLetterRoutingKey())
            .withArgument("x-dead-letter-strategy","at-least-once")
            .withArgument("x-overflow","reject-publish")
            .withArgument("x-max-length",10000).build();
    }
    @Bean public Queue comprobantesDlq(MessagingProperties p) {
        // Sin consumidor automatico: conserva los mensajes para diagnostico y recuperacion autorizada.
        return QueueBuilder.durable(p.deadLetterQueue()).quorum().build();
    }
    @Bean public Binding comprobantesBinding(MessagingProperties p,
            @Qualifier("comprobantesQueue") Queue queue,
            @Qualifier("inscripcionesExchange") DirectExchange exchange) {
        return BindingBuilder.bind(queue).to(exchange).with(p.routingKey());
    }
    @Bean public Binding comprobantesDeadLetterBinding(MessagingProperties p,
            @Qualifier("comprobantesDlq") Queue queue,
            @Qualifier("comprobantesDlx") DirectExchange exchange) {
        return BindingBuilder.bind(queue).to(exchange).with(p.deadLetterRoutingKey());
    }
    @Bean public SimpleRabbitListenerContainerFactory comprobantesListenerFactory(
            ConnectionFactory connection, SimpleRabbitListenerContainerFactoryConfigurer configurer) {
        var factory=new SimpleRabbitListenerContainerFactory();
        configurer.configure(factory,connection);
        factory.setAcknowledgeMode(AcknowledgeMode.MANUAL);
        factory.setPrefetchCount(1);
        factory.setConcurrentConsumers(1);
        factory.setDefaultRequeueRejected(false);
        return factory;
    }
    @Bean public RetryTemplate comprobantesRetry(MessagingProperties p) {
        return RetryTemplate.builder().maxAttempts(p.maxAttempts())
            .fixedBackoff(p.retryDelayMillis()).retryOn(TransientDataAccessException.class).build();
    }
}
