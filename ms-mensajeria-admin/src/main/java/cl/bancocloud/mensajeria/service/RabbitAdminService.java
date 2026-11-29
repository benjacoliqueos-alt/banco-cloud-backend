package cl.bancocloud.mensajeria.service;

import cl.bancocloud.mensajeria.api.Requests;
import cl.bancocloud.mensajeria.config.ResourceNames;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import java.util.*;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.*;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.*;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RabbitAdminService {
    private static final Logger log=LoggerFactory.getLogger(RabbitAdminService.class);
    private final RestClient broker;
    private final String vhost;
    public RabbitAdminService(@Qualifier("brokerClient") RestClient broker,
            @Value("${banco.rabbit-admin.vhost}") String vhost) { this.broker=broker; this.vhost=vhost; }

    public JsonNode queues() { return list("queues",List.of("name","type","messages","consumers","state")); }
    public JsonNode exchanges() { return list("exchanges",List.of("name","type","durable")); }
    private JsonNode list(String resource,List<String> fields) {
        var result=JsonNodeFactory.instance.arrayNode();
        for(var node:call(HttpMethod.GET,"/api/"+resource+"/{vhost}",null,Map.of("vhost",vhost))) {
            if(node.path("name").asText().matches(ResourceNames.PATTERN)) {
                var clean=result.addObject();
                for(var field:fields) if(node.has(field)) clean.set(field,node.get(field));
            }
        }
        return result;
    }
    public void createQueue(Requests.Queue request) {
        ResourceNames.requireManaged(request.name());
        call(HttpMethod.PUT,"/api/queues/{vhost}/{name}",Map.of("durable",true,"auto_delete",false,
            "arguments",Map.of("x-queue-type","classic","x-max-length",request.maxLength(),"x-overflow","reject-publish")),vars(request.name()));
        log.info("RABBIT_QUEUE_DECLARED name={}",request.name());
    }
    public void createExchange(Requests.Exchange request) {
        ResourceNames.requireManaged(request.name());
        call(HttpMethod.PUT,"/api/exchanges/{vhost}/{name}",Map.of("type",request.type(),"durable",true,
            "auto_delete",false,"internal",false,"arguments",Map.of()),vars(request.name()));
        log.info("RABBIT_EXCHANGE_DECLARED name={}",request.name());
    }
    public void deleteQueue(String name) {
        ResourceNames.requireManaged(name);
        // Condiciones evaluadas por el broker, no un check-then-delete con carrera.
        call(HttpMethod.DELETE,"/api/queues/{vhost}/{name}?if-empty=true&if-unused=true",null,vars(name));
        log.info("RABBIT_QUEUE_DELETED name={}",name);
    }
    public void deleteExchange(String name) {
        ResourceNames.requireManaged(name);
        call(HttpMethod.DELETE,"/api/exchanges/{vhost}/{name}?if-unused=true",null,vars(name));
        log.info("RABBIT_EXCHANGE_DELETED name={}",name);
    }
    public JsonNode bindings(String exchange,String queue) {
        return call(HttpMethod.GET,"/api/bindings/{vhost}/e/{exchange}/q/{queue}",null,bindingVars(exchange,queue));
    }
    public void createBinding(Requests.Binding request) {
        var variables=bindingVars(request.exchange(),request.queue());
        validateRoutingKey(request.routingKey());
        var exchange=call(HttpMethod.GET,"/api/exchanges/{vhost}/{name}",null,vars(request.exchange()));
        if(exchange.path("type").asText().equals("fanout") && !request.routingKey().isEmpty())
            throw new IllegalArgumentException("Un binding fanout debe usar routingKey vacia");
        call(HttpMethod.POST,"/api/bindings/{vhost}/e/{exchange}/q/{queue}",
            Map.of("routing_key",request.routingKey(),"arguments",Map.of()),variables);
        log.info("RABBIT_BINDING_CREATED exchange={} queue={}",request.exchange(),request.queue());
    }
    public void deleteBinding(String exchange,String queue,String routingKey) {
        validateRoutingKey(routingKey);
        var variables=new HashMap<String,Object>(bindingVars(exchange,queue));
        var found=false;
        for(var binding:bindings(exchange,queue)) {
            if(binding.path("routing_key").asText().equals(routingKey) && binding.path("arguments").isEmpty()) {
                variables.put("props",binding.path("properties_key").asText());
                call(HttpMethod.DELETE,"/api/bindings/{vhost}/e/{exchange}/q/{queue}/{props}",null,variables);
                found=true;
            }
        }
        if(!found) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Binding no encontrado");
        log.info("RABBIT_BINDING_DELETED exchange={} queue={}",exchange,queue);
    }
    private void validateRoutingKey(String key) {
        if(key==null || !key.matches(ResourceNames.ROUTING_KEY)) throw new IllegalArgumentException("Routing key no valida");
    }
    private Map<String,Object> vars(String name) { return Map.of("vhost",vhost,"name",name); }
    private Map<String,Object> bindingVars(String exchange,String queue) {
        ResourceNames.requireManaged(exchange); ResourceNames.requireManaged(queue);
        return Map.of("vhost",vhost,"exchange",exchange,"queue",queue);
    }
    private JsonNode call(HttpMethod method,String path,Object body,Map<String,?> variables) {
        try {
            var request=broker.method(method).uri(path,variables).accept(MediaType.APPLICATION_JSON);
            if(body!=null) request.contentType(MediaType.APPLICATION_JSON).body(body);
            return request.exchange((req,response) -> {
                int status=response.getStatusCode().value();
                if(status==404) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Recurso RabbitMQ no encontrado");
                if(status==400 || status==409) throw new ResponseStatusException(HttpStatus.CONFLICT,"Configuracion incompatible o recurso en uso; no se elimino");
                if(status<200 || status>=300) throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"RabbitMQ rechazo la operacion administrativa");
                byte[] bytes=response.getBody().readNBytes(1048577);
                if(bytes.length>1048576) throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Respuesta de RabbitMQ demasiado grande");
                if(bytes.length==0) return NullNode.instance;
                return new ObjectMapper().readTree(bytes);
            });
        } catch(RestClientException ex) {
            // Nunca propagar mensajes de error que incluyan credenciales o detalles internos del broker.
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Administracion de RabbitMQ no disponible");
        }
    }
}
