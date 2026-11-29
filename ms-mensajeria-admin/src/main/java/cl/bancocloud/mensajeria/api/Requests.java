package cl.bancocloud.mensajeria.api;
import jakarta.validation.constraints.*;
import cl.bancocloud.mensajeria.config.ResourceNames;

public final class Requests {
    private Requests() { }
    public record Queue(@NotBlank @Pattern(regexp=ResourceNames.PATTERN) String name,
            @NotNull @Min(1) @Max(100000) Integer maxLength) { }
    public record Exchange(@NotBlank @Pattern(regexp=ResourceNames.PATTERN) String name,
            @NotBlank @Pattern(regexp="direct|topic|fanout") String type) { }
    public record Binding(@NotBlank @Pattern(regexp=ResourceNames.PATTERN) String exchange,
            @NotBlank @Pattern(regexp=ResourceNames.PATTERN) String queue,
            @NotNull @Pattern(regexp=ResourceNames.ROUTING_KEY) String routingKey) { }
}
