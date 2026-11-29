package cl.bancocloud.analitica.domain;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;
public interface BenefitRepository extends JpaRepository<Benefit,UUID>{}
