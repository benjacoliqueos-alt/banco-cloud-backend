package cl.bancocloud.kafkaadmin.api;

import jakarta.validation.constraints.*;
public final class Requests {
    private Requests(){}
    public record Topic(@NotBlank @Pattern(regexp="banco\\.admin\\.[a-z0-9-]{1,60}")String name,
        @Min(1) @Max(12) int partitions,@Min(3) @Max(3) short replicas,
        @Min(60000) @Max(2592000000L) long retentionMs,@NotNull @Pattern(regexp="delete|compact|compact,delete") String cleanupPolicy){}
    public record Settings(@Min(60000) @Max(2592000000L) long retentionMs,
        @NotNull @Pattern(regexp="delete|compact|compact,delete")String cleanupPolicy){}
    public record Partitions(@Min(1) @Max(12) int count){}
}
