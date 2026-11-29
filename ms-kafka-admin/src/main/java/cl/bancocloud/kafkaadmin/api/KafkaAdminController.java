package cl.bancocloud.kafkaadmin.api;

import cl.bancocloud.kafkaadmin.service.KafkaAdminService;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import jakarta.validation.Valid;
import java.util.*;
@RestController @RequestMapping("/api/kafka") @PreAuthorize("hasRole('ADMIN')")
public class KafkaAdminController {
    private final KafkaAdminService service;
    public KafkaAdminController(KafkaAdminService service){this.service=service;}
    @GetMapping("/cluster") public Map<String,Object> cluster(){return service.cluster();}
    @GetMapping("/topics") public List<String> topics(){return service.topics();}
    @GetMapping("/topics/{name}") public Map<String,Object> topic(@PathVariable String name){return service.describe(name);}
    @PostMapping("/topics") @ResponseStatus(org.springframework.http.HttpStatus.CREATED) public void create(@Valid @RequestBody Requests.Topic r){service.create(r);}
    @PatchMapping("/topics/{name}/config") @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT) public void config(@PathVariable String name,@Valid @RequestBody Requests.Settings r){service.configure(name,r);}
    @PatchMapping("/topics/{name}/partitions") @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT) public void partitions(@PathVariable String name,@Valid @RequestBody Requests.Partitions r){service.partitions(name,r.count());}
    @DeleteMapping("/topics/{name}") @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT) public void delete(@PathVariable String name){service.delete(name);}
    @GetMapping("/groups") public List<String> groups(){return service.groups();}
    @GetMapping("/groups/{id}") public Map<String,Object> group(@PathVariable String id){return service.group(id);}
    @PostMapping("/groups/{id}/reset") @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT) public void reset(@PathVariable String id,@RequestParam String topic){service.resetDemo(id,topic);}
}
