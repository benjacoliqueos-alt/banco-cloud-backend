package cl.bancocloud.streaming;

import java.time.Instant;
import java.util.UUID;
import java.math.BigDecimal;
import jakarta.validation.constraints.*;
/** Snapshot completo. aggregateVersion permite descartar reentregas antiguas. */
public record BeneficioActualizado(@Min(1) @Max(1) int schemaVersion,
    @NotNull UUID eventId, @NotNull UUID beneficioId, @PositiveOrZero long aggregateVersion,
    @NotBlank @Size(max=150) String nombre,
    @NotNull @DecimalMin(value="0",inclusive=false) @DecimalMax("100") BigDecimal descuento,
    boolean disponible, UUID categoriaId, @NotNull Instant occurredAt) { }
