package cl.bancocloud.streaming;

import java.util.List;
import org.springframework.data.jpa.repository.*;
import jakarta.persistence.LockModeType;
public interface KafkaOutboxRepository extends JpaRepository<KafkaOutboxEntry,Long>{
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<KafkaOutboxEntry> findTop20ByPublishedAtIsNullOrderByIdAsc();
}
