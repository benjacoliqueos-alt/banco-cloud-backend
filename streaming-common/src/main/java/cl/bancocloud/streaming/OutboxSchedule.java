package cl.bancocloud.streaming;

import org.springframework.scheduling.annotation.Scheduled;
public class OutboxSchedule {
    private final StreamingOutbox outbox;
    public OutboxSchedule(StreamingOutbox outbox){this.outbox=outbox;}
    @Scheduled(fixedDelayString="${banco.streaming.publish-delay-ms:1000}") public void tick(){outbox.publish();}
}
