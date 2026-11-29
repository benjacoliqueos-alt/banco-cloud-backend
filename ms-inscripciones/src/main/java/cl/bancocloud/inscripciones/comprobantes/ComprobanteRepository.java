package cl.bancocloud.inscripciones.comprobantes;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ComprobanteRepository extends JpaRepository<Comprobante,UUID> { }
