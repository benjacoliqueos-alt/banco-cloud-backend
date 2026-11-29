package cl.bancocloud.inscripciones.service;
import java.time.Instant;
import java.util.UUID;
import cl.bancocloud.inscripciones.api.*;
import cl.bancocloud.inscripciones.domain.Inscripcion;
import cl.bancocloud.inscripciones.repository.InscripcionRepository;
import cl.bancocloud.inscripciones.messaging.outbox.EventoPendiente;
import cl.bancocloud.inscripciones.messaging.outbox.EventoPendienteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
@Service
@Transactional
public class InscripcionService {
    private final org.springframework.context.ApplicationEventPublisher publisher;
    private final InscripcionRepository repository;
    private final EventoPendienteRepository eventos;
    public InscripcionService(InscripcionRepository repository, EventoPendienteRepository eventos, org.springframework.context.ApplicationEventPublisher publisher) {
        this.publisher=publisher;
        this.repository=repository; this.eventos=eventos;
    }
    public InscripcionDto crear(String sub, UUID id) {
        if(repository.existsByUsuarioSubAndBeneficioId(sub,id))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"El cliente ya está inscrito");
        var inscripcion=repository.saveAndFlush(new Inscripcion(sub,id,Instant.now()));
        // Misma transaccion: si falla la escritura del evento tampoco queda la inscripcion.
        eventos.save(new EventoPendiente(inscripcion.getId()));
        publisher.publishEvent(new cl.bancocloud.streaming.InscripcionRegistrada(1,UUID.randomUUID(),inscripcion.getId(),id,inscripcion.getFechaInscripcion()));
        return InscripcionDto.from(inscripcion);
    }
    @Transactional(readOnly=true)
    public Pagina<InscripcionDto> propias(String sub,int pagina,int tamano) {
        return Pagina.from(repository.findByUsuarioSub(sub,Pagina.request(pagina,tamano)).map(InscripcionDto::from));
    }
}
