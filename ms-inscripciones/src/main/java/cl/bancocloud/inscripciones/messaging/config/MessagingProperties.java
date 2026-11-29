package cl.bancocloud.inscripciones.messaging.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("banco.messaging")
public record MessagingProperties(
        @DefaultValue("banco.inscripciones.v1") String exchange,
        @DefaultValue("banco.inscripciones.comprobantes.v1") String queue,
        @DefaultValue("inscripcion.creada.v1") String routingKey,
        @DefaultValue("banco.inscripciones.dlx.v1") String deadLetterExchange,
        @DefaultValue("banco.inscripciones.comprobantes.dlq.v1") String deadLetterQueue,
        @DefaultValue("comprobante.fallido.v1") String deadLetterRoutingKey,
        @DefaultValue("3") int maxAttempts,
        @DefaultValue("250") long retryDelayMillis) {
    public MessagingProperties {
        if (maxAttempts < 1 || maxAttempts > 10 || retryDelayMillis < 1 || retryDelayMillis > 10000)
            throw new IllegalArgumentException("Configuracion de reintentos fuera de limites");
    }
}
