package cl.bancocloud.inscripciones.api;
import cl.bancocloud.inscripciones.comprobantes.ComprobanteService;
import cl.bancocloud.inscripciones.integration.UsuarioAccess;
import java.util.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/inscripciones")
public class ComprobanteController {
    private final ComprobanteService service;
    private final UsuarioAccess usuarios;
    public ComprobanteController(ComprobanteService service,UsuarioAccess usuarios) { this.service=service; this.usuarios=usuarios; }
    @GetMapping("/{id}/comprobante")
    @PreAuthorize("hasRole('CLIENTE')")
    public Map<String,Object> consultar(@PathVariable UUID id,@AuthenticationPrincipal Jwt jwt) {
        usuarios.exigirActivo(jwt.getSubject(),jwt.getTokenValue());
        return service.consultar(id,jwt.getSubject());
    }
}
