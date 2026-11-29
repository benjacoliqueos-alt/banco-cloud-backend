package cl.bancocloud.analitica.api;

import cl.bancocloud.analitica.service.AnalyticsService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController @RequestMapping("/api/analitica") @PreAuthorize("hasRole('ADMIN')")
public class AnalyticsController {
    private final AnalyticsService service;
    public AnalyticsController(AnalyticsService service){this.service=service;}
    @GetMapping("/resumen") public Map<String,Object> summary(){return service.summary();}
}
