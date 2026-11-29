package cl.bancocloud.bff.api;

import cl.bancocloud.bff.integration.BusinessGateway;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController @PreAuthorize("hasRole('ADMIN')")
public class StreamingController {
    private final BusinessGateway gateway;
    public StreamingController(BusinessGateway gateway){this.gateway=gateway;}
    @GetMapping("/api/analitica/resumen") public ResponseEntity<JsonNode> summary(@AuthenticationPrincipal Jwt jwt){return gateway.call(BusinessGateway.Destination.ANALITICA,HttpMethod.GET,"/api/analitica/resumen",Map.of(),null,jwt.getTokenValue());}
    @GetMapping({"/api/kafka/cluster","/api/kafka/topics","/api/kafka/topics/{name}","/api/kafka/groups","/api/kafka/groups/{id}"})
    public ResponseEntity<JsonNode> get(jakarta.servlet.http.HttpServletRequest request,@AuthenticationPrincipal Jwt jwt){return call(request,null,jwt);}
    @PostMapping("/api/kafka/topics") public ResponseEntity<JsonNode> create(jakarta.servlet.http.HttpServletRequest request,@RequestBody JsonNode body,@AuthenticationPrincipal Jwt jwt){return call(request,body,jwt);}
    @PatchMapping({"/api/kafka/topics/{name}/config","/api/kafka/topics/{name}/partitions"}) public ResponseEntity<JsonNode> patch(jakarta.servlet.http.HttpServletRequest request,@RequestBody JsonNode body,@AuthenticationPrincipal Jwt jwt){return call(request,body,jwt);}
    @DeleteMapping("/api/kafka/topics/{name}") public ResponseEntity<JsonNode> delete(jakarta.servlet.http.HttpServletRequest request,@AuthenticationPrincipal Jwt jwt){return call(request,null,jwt);}
    @PostMapping("/api/kafka/groups/{id}/reset") public ResponseEntity<JsonNode> reset(@PathVariable String id,@RequestParam String topic,@AuthenticationPrincipal Jwt jwt){
        if(!id.matches("banco-demo-[a-zA-Z0-9-]{1,80}")||!topic.matches("banco\\.admin\\.[a-z0-9-]{1,60}"))throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST);
        return gateway.call(BusinessGateway.Destination.KAFKA,HttpMethod.POST,"/api/kafka/groups/"+id+"/reset",Map.of("topic",topic),null,jwt.getTokenValue());
    }
    private ResponseEntity<JsonNode> call(jakarta.servlet.http.HttpServletRequest r,JsonNode body,Jwt jwt){return gateway.call(BusinessGateway.Destination.KAFKA,HttpMethod.valueOf(r.getMethod()),r.getRequestURI().substring(r.getContextPath().length()),Map.of(),body,jwt.getTokenValue());}
}
