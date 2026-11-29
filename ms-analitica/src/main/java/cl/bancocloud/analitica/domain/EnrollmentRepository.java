package cl.bancocloud.analitica.domain;

import org.springframework.data.jpa.repository.*;
import java.util.*;
public interface EnrollmentRepository extends JpaRepository<Enrollment,UUID>{
    interface Demand {UUID getBeneficioId();Long getInscripciones();}
    @Query("select e.beneficioId as beneficioId, count(e) as inscripciones from Enrollment e group by e.beneficioId")
    List<Demand> demand();
}
