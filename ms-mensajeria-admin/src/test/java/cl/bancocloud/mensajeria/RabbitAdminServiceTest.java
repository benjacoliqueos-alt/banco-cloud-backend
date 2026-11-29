package cl.bancocloud.mensajeria;

import cl.bancocloud.mensajeria.api.Requests;
import cl.bancocloud.mensajeria.service.RabbitAdminService;
import org.junit.jupiter.api.*;
import org.springframework.http.*;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class RabbitAdminServiceTest {
    MockRestServiceServer server;
    RabbitAdminService service;
    @BeforeEach void setup() {
        var builder=RestClient.builder().baseUrl("http://broker");
        server=MockRestServiceServer.bindTo(builder).build();
        service=new RabbitAdminService(builder.build(),"banco-cloud");
    }
    @AfterEach void verify() { server.verify(); }
    @Test void creaColaClassicDurableLimitada() {
        server.expect(requestTo("http://broker/api/queues/banco-cloud/banco.admin.demo"))
            .andExpect(method(HttpMethod.PUT)).andExpect(content().json("""
            {"durable":true,"auto_delete":false,"arguments":{"x-queue-type":"classic","x-max-length":100,"x-overflow":"reject-publish"}}
            """)).andRespond(withStatus(HttpStatus.CREATED));
        service.createQueue(new Requests.Queue("banco.admin.demo",100));
    }
    @Test void protegeColasDeNegocioSinLlamarBroker() {
        assertThrows(IllegalArgumentException.class,()->service.deleteQueue("banco.inscripciones.comprobantes.v1"));
        assertThrows(IllegalArgumentException.class,()->service.deleteExchange("amq.topic"));
    }
    @Test void borradoCondicionadoRechazaColaOcupada() {
        server.expect(requestTo("http://broker/api/queues/banco-cloud/banco.admin.demo?if-empty=true&if-unused=true"))
            .andExpect(method(HttpMethod.DELETE)).andRespond(withStatus(HttpStatus.BAD_REQUEST));
        assertEquals(409,assertThrows(ResponseStatusException.class,()->service.deleteQueue("banco.admin.demo")).getStatusCode().value());
    }
    @Test void filtraRecursosYCamposDeListado() {
        server.expect(requestTo("http://broker/api/queues/banco-cloud")).andRespond(withSuccess("""
            [{"name":"banco.admin.demo","messages":2,"internalDetail":"oculto"},{"name":"banco.inscripciones.v1"}]
            """,MediaType.APPLICATION_JSON));
        var list=service.queues(); assertEquals(1,list.size()); assertFalse(list.get(0).has("internalDetail"));
    }
    @Test void eliminaBindingConPropertiesKeyDelBroker() {
        server.expect(requestTo("http://broker/api/bindings/banco-cloud/e/banco.admin.e/q/banco.admin.q"))
            .andRespond(withSuccess("[{\"routing_key\":\"evento.#\",\"arguments\":{},\"properties_key\":\"evento.%23\"}]",MediaType.APPLICATION_JSON));
        server.expect(requestTo("http://broker/api/bindings/banco-cloud/e/banco.admin.e/q/banco.admin.q/evento.%2523"))
            .andExpect(method(HttpMethod.DELETE)).andRespond(withNoContent());
        service.deleteBinding("banco.admin.e","banco.admin.q","evento.#");
    }
    @Test void brokerNoEncontrado() {
        server.expect(anything()).andRespond(withStatus(HttpStatus.NOT_FOUND));
        assertEquals(404,assertThrows(ResponseStatusException.class,()->service.deleteQueue("banco.admin.demo")).getStatusCode().value());
    }
    @Test void ocultaErrorInternoDelBroker() {
        server.expect(anything()).andRespond(withStatus(HttpStatus.UNAUTHORIZED).body("detalle privado"));
        var ex=assertThrows(ResponseStatusException.class,()->service.queues());
        assertEquals(502,ex.getStatusCode().value()); assertFalse(ex.getMessage().contains("privado"));
    }
}
