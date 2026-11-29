package cl.bancocloud.mensajeria.api;

import cl.bancocloud.mensajeria.service.RabbitAdminService;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/mensajeria")
@PreAuthorize("hasRole('ADMIN')")
public class RabbitAdminController {
    private final RabbitAdminService service;
    public RabbitAdminController(RabbitAdminService service) { this.service=service; }
    @GetMapping("/queues") public JsonNode queues() { return service.queues(); }
    @GetMapping("/exchanges") public JsonNode exchanges() { return service.exchanges(); }
    @PostMapping("/queues") @ResponseStatus(HttpStatus.CREATED)
    public Map<String,String> createQueue(@Valid @RequestBody Requests.Queue request) {
        service.createQueue(request); return Map.of("name",request.name());
    }
    @PostMapping("/exchanges") @ResponseStatus(HttpStatus.CREATED)
    public Map<String,String> createExchange(@Valid @RequestBody Requests.Exchange request) {
        service.createExchange(request); return Map.of("name",request.name());
    }
    @DeleteMapping("/queues/{name}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteQueue(@PathVariable String name) { service.deleteQueue(name); }
    @DeleteMapping("/exchanges/{name}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteExchange(@PathVariable String name) { service.deleteExchange(name); }
    @PostMapping("/bindings") @ResponseStatus(HttpStatus.CREATED)
    public Requests.Binding createBinding(@Valid @RequestBody Requests.Binding request) {
        service.createBinding(request); return request;
    }
    @GetMapping("/bindings")
    public JsonNode bindings(@RequestParam String exchange,@RequestParam String queue) { return service.bindings(exchange,queue); }
    @DeleteMapping("/bindings") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBinding(@RequestParam String exchange,@RequestParam String queue,@RequestParam String routingKey) {
        service.deleteBinding(exchange,queue,routingKey);
    }
}
