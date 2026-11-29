package cl.bancocloud.streaming;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="kafka_outbox")
public class KafkaOutboxEntry {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false,unique=true) private UUID eventId;
    @Column(nullable=false) private String topic;
    @Column(nullable=false) private String eventKey;
    @Column(nullable=false,columnDefinition="text") private String payload;
    @Column(nullable=false) private Instant createdAt;
    private Instant publishedAt;
    protected KafkaOutboxEntry(){}
    public KafkaOutboxEntry(UUID eventId,String topic,String key,String payload){
        this.eventId=eventId;this.topic=topic;this.eventKey=key;this.payload=payload;createdAt=Instant.now();
    }
    public UUID getEventId(){return eventId;} public String getTopic(){return topic;}
    public String getEventKey(){return eventKey;} public String getPayload(){return payload;}
    public Instant getPublishedAt(){return publishedAt;} public void confirmed(){publishedAt=Instant.now();}
}
