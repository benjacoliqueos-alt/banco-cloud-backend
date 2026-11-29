package cl.bancocloud.bff.api;

import cl.bancocloud.bff.integration.BusinessGateway;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/mensajeria")
@PreAuthorize("hasRole('ADMIN')")
public class MessagingController {
    private final BusinessGateway gateway;
    public MessagingController(BusinessGateway gateway) { this.gateway=gateway; }
    @GetMapping({"/queues","/exchanges"})
    public ResponseEntity<JsonNode> list(jakarta.servlet.http.HttpServletRequest request,@AuthenticationPrincipal Jwt jwt) {
        return call(HttpMethod.GET,path(request),Map.of(),null,jwt);
    }
    @PostMapping({"/queues","/exchanges","/bindings"})
    public ResponseEntity<JsonNode> create(jakarta.servlet.http.HttpServletRequest request,
            @RequestBody JsonNode body,@AuthenticationPrincipal Jwt jwt) {
        return call(HttpMethod.POST,path(request),Map.of(),body,jwt);
    }
    @DeleteMapping({"/queues/{name}","/exchanges/{name}"})
    public ResponseEntity<JsonNode> delete(jakarta.servlet.http.HttpServletRequest request,
            @PathVariable String name,@AuthenticationPrincipal Jwt jwt) {
        managed(name);
        return call(HttpMethod.DELETE,path(request),Map.of(),null,jwt);
    }
    @GetMapping("/bindings")
    public ResponseEntity<JsonNode> bindings(@RequestParam String exchange,@RequestParam String queue,@AuthenticationPrincipal Jwt jwt) {
        managed(exchange); managed(queue);
        return call(HttpMethod.GET,"/api/mensajeria/bindings",Map.of("exchange",exchange,"queue",queue),null,jwt);
    }
    @DeleteMapping("/bindings")
    public ResponseEntity<JsonNode> deleteBinding(@RequestParam String exchange,@RequestParam String queue,
            @RequestParam String routingKey,@AuthenticationPrincipal Jwt jwt) {
        managed(exchange); managed(queue);
        if(!routingKey.matches("[A-Za-z0-9._*#-]{0,128}")) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Routing key no valida");
        return call(HttpMethod.DELETE,"/api/mensajeria/bindings",Map.of("exchange",exchange,"queue",queue,"routingKey",routingKey),null,jwt);
    }
    private String path(jakarta.servlet.http.HttpServletRequest request) {
        return request.getRequestURI().substring(request.getContextPath().length());
    }
    private void managed(String name) {
        if(!name.matches("banco\\.admin\\.[A-Za-z0-9][A-Za-z0-9._-]{0,79}"))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Nombre fuera del espacio administrable");
    }
    private ResponseEntity<JsonNode> call(HttpMethod method,String path,Map<String,?> query,Object body,Jwt jwt) {
        return gateway.call(BusinessGateway.Destination.MENSAJERIA,method,path,query,body,jwt.getTokenValue());
    }
}
