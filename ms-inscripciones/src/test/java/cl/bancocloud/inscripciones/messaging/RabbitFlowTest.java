package cl.bancocloud.inscripciones.messaging;

import cl.bancocloud.inscripciones.comprobantes.ComprobanteRepository;
import cl.bancocloud.inscripciones.messaging.config.MessagingProperties;
import cl.bancocloud.inscripciones.messaging.outbox.*;
import cl.bancocloud.inscripciones.service.InscripcionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.core.*;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.*;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import static org.assertj.core.api.Assertions.*;
import static org.awaitility.Awaitility.await;

@EnabledIfSystemProperty(named="banco.rabbit.integration",matches="true")
@SpringBootTest(properties={"banco.messaging.polling-enabled=false"})
@ActiveProfiles("messaging")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class RabbitFlowTest {
    private static final String prefix="banco.test."+UUID.randomUUID();
    @DynamicPropertySource static void names(DynamicPropertyRegistry r) {
        r.add("banco.messaging.exchange",()->prefix+".exchange");
        r.add("banco.messaging.queue",()->prefix+".queue");
        r.add("banco.messaging.dead-letter-exchange",()->prefix+".dlx");
        r.add("banco.messaging.dead-letter-queue",()->prefix+".dlq");
    }
    @Autowired InscripcionService inscripciones;
    @Autowired OutboxPublisher publisher;
    @Autowired EventoPendienteRepository eventos;
    @Autowired ComprobanteRepository comprobantes;
    @Autowired RabbitTemplate rabbit;
    @Autowired AmqpAdmin admin;
    @Autowired MessagingProperties config;
    @Autowired ObjectMapper json;
    @Autowired org.springframework.amqp.rabbit.listener.RabbitListenerEndpointRegistry listeners;
    @MockitoBean JwtDecoder decoder;
    @MockitoBean cl.bancocloud.inscripciones.integration.UsuarioAccess usuarios;
    @MockitoBean cl.bancocloud.inscripciones.integration.BeneficioAccess beneficios;
    @Test void inscripcionPublicaConsumeConfirmaYEnrutaInvalidoADlq() throws Exception {
        var id=inscripciones.crear("cliente-integracion",UUID.randomUUID()).id();
        assertThat(publisher.publicarPendientes()).isPositive();
        await().atMost(Duration.ofSeconds(20)).untilAsserted(() -> {
            assertThat(eventos.findById(id).orElseThrow().getPublicado()).isNotNull();
            assertThat(comprobantes.existsById(id)).isTrue();
        });
        var creado=comprobantes.findById(id).orElseThrow().getGenerado();
        // Reentrega real: el mismo evento no crea otro comprobante.
        rabbit.send(config.exchange(),config.routingKey(),MessageBuilder.withBody(
            json.writeValueAsBytes(new InscripcionCreada(1,id))).build());
        rabbit.send(config.exchange(),config.routingKey(),MessageBuilder.withBody("json-invalido".getBytes(java.nio.charset.StandardCharsets.UTF_8)).build());
        await().atMost(Duration.ofSeconds(20)).untilAsserted(() ->
            assertThat(admin.getQueueInfo(config.deadLetterQueue()).getMessageCount()).isEqualTo(1));
        var failed=rabbit.receive(config.deadLetterQueue(),5000);
        assertThat(failed).isNotNull();
        assertThat(failed.getMessageProperties().getHeaders()).containsKey("x-death");
        assertThat(new String(failed.getBody(),java.nio.charset.StandardCharsets.UTF_8)).isEqualTo("json-invalido");
        assertThat(comprobantes.findById(id).orElseThrow().getGenerado()).isEqualTo(creado);
    }
    @AfterAll void cleanupOnlyOwnTestTopology() {
        // Nombres aleatorios exclusivos de esta ejecucion; nunca elimina recursos del banco.
        listeners.stop();
        admin.deleteQueue(config.queue()); admin.deleteQueue(config.deadLetterQueue());
        admin.deleteExchange(config.exchange()); admin.deleteExchange(config.deadLetterExchange());
    }
}
