package cl.bancocloud.analitica.service;

import cl.bancocloud.analitica.domain.*;
import cl.bancocloud.streaming.*;
import java.time.Instant;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service @Transactional
public class AnalyticsService {
    private final EnrollmentRepository enrollments;private final BenefitRepository benefits;private final AuditEventRepository audit;
    public AnalyticsService(EnrollmentRepository e,BenefitRepository b,AuditEventRepository a){enrollments=e;benefits=b;audit=a;}
    public void enroll(InscripcionRegistrada e){if(!enrollments.existsById(e.inscripcionId()))enrollments.saveAndFlush(new Enrollment(e));}
    public void catalog(BeneficioActualizado e){var b=benefits.findById(e.beneficioId()).orElseGet(()->new Benefit(e));b.apply(e);benefits.saveAndFlush(b);}
    public void audit(UUID id,String topic){if(!audit.existsById(id))audit.saveAndFlush(new AuditEvent(id,topic));}
    @Transactional(readOnly=true)
    public Map<String,Object> summary(){
        var counts=new HashMap<UUID,Long>();enrollments.demand().forEach(d->counts.put(d.getBeneficioId(),d.getInscripciones()));
        var rows=new ArrayList<Map<String,Object>>();
        for(var b:benefits.findAll()){long count=counts.getOrDefault(b.getId(),0L);counts.remove(b.getId());rows.add(Map.of("beneficioId",b.getId(),"nombre",b.getNombre(),"descuento",b.getDescuento(),"disponible",b.isDisponible(),"inscripciones",count));}
        counts.forEach((id,n)->rows.add(Map.of("beneficioId",id,"nombre","Catálogo pendiente","inscripciones",n,"disponible",false)));
        rows.sort(Comparator.comparingLong((Map<String,Object> m)->((Number)m.get("inscripciones")).longValue()).reversed());
        return Map.of("totalInscripciones",enrollments.count(),"totalBeneficios",benefits.count(),"eventosAuditados",audit.count(),"consultadoEn",Instant.now(),"beneficios",rows);
    }
    private long enrollmentCount(UUID id){return enrollments.demand().stream().filter(d->d.getBeneficioId().equals(id)).mapToLong(EnrollmentRepository.Demand::getInscripciones).findFirst().orElse(0);}
}
