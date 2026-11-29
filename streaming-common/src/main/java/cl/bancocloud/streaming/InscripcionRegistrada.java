package cl.bancocloud.streaming;

import java.time.Instant;
import java.util.UUID;
import jakarta.validation.constraints.*;
/** Evento sin RUT, nombre del cliente ni credenciales. La key es beneficioId. */
public record InscripcionRegistrada(@Min(1) @Max(1) int schemaVersion,
    @NotNull UUID eventId, @NotNull UUID inscripcionId, @NotNull UUID beneficioId,
    @NotNull Instant occurredAt) { }
