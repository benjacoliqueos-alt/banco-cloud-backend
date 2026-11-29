package cl.bancocloud.inscripciones.comprobantes;

import cl.bancocloud.inscripciones.repository.InscripcionRepository;
import java.util.*;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ComprobanteService {
    private final InscripcionRepository inscripciones;
    private final ComprobanteRepository comprobantes;
    public ComprobanteService(InscripcionRepository inscripciones,ComprobanteRepository comprobantes) {
        this.inscripciones=inscripciones; this.comprobantes=comprobantes;
    }
    @Transactional
    public void generar(UUID id) {
        // Bloqueo por inscripcion + PK: las entregas repetidas no generan otro comprobante.
        inscripciones.findForComprobante(id).orElseThrow(() -> new IllegalArgumentException("Inscripcion inexistente"));
        if(!comprobantes.existsById(id)) comprobantes.saveAndFlush(new Comprobante(id));
    }
    @Transactional(readOnly=true)
    public Map<String,Object> consultar(UUID id,String sub) {
        var inscripcion=inscripciones.findById(id)
            .filter(i -> i.getUsuarioSub().equals(sub))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Inscripcion no encontrada"));
        return comprobantes.findById(inscripcion.getId())
            .<Map<String,Object>>map(c -> Map.of("estado","GENERADO","inscripcionId",id,
                "folio",c.getFolio(),"generado",c.getGenerado()))
            .orElseGet(() -> Map.of("estado","PENDIENTE","inscripcionId",id));
    }
}
