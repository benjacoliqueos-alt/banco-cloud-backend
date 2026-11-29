package cl.bancocloud.mensajeria;

import cl.bancocloud.mensajeria.api.Requests;
import cl.bancocloud.mensajeria.service.RabbitAdminService;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@EnabledIfSystemProperty(named="banco.rabbit.admin.integration",matches="true")
class RabbitAdminIntegrationTest {
    @Autowired RabbitAdminService service;
    @Autowired @Qualifier("brokerClient") RestClient broker;
    final String name="banco.admin.test"+UUID.randomUUID().toString().replace("-","");
    @Test void cicloRealYProteccionDeMensajes() {
        try {
            service.createQueue(new Requests.Queue(name,10));
            service.createExchange(new Requests.Exchange(name,"topic"));
            service.createBinding(new Requests.Binding(name,name,"evento.#"));
            assertEquals(1,service.bindings(name,name).size());
            var result=broker.post().uri("/api/exchanges/banco-cloud/{name}/publish",name)
                .body(Map.of("properties",Map.of(),"routing_key","evento.creado","payload","prueba","payload_encoding","string"))
                .retrieve().body(JsonNode.class);
            assertTrue(result.path("routed").asBoolean());
            assertEquals(409,assertThrows(ResponseStatusException.class,()->service.deleteQueue(name)).getStatusCode().value());
            // Solo consume el mensaje de la cola exclusiva de esta prueba.
            var messages=broker.post().uri("/api/queues/banco-cloud/{name}/get",name)
                .body(Map.of("count",1,"ackmode","ack_requeue_false","encoding","auto","truncate",100))
                .retrieve().body(JsonNode.class);
            assertEquals(1,messages.size());
            service.deleteBinding(name,name,"evento.#");
            assertEquals(0,service.bindings(name,name).size());
            service.deleteQueue(name);
            service.deleteExchange(name);
        } finally {
            // Limpieza restringida al nombre aleatorio creado por este test.
            broker.delete().uri("/api/queues/banco-cloud/{name}",name).exchange((req,res)->null);
            broker.delete().uri("/api/exchanges/banco-cloud/{name}",name).exchange((req,res)->null);
        }
    }
}
