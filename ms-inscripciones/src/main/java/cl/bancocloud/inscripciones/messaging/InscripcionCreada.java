package cl.bancocloud.inscripciones.messaging;

import java.util.UUID;

// Contrato v1 sin JWT, contrasenas ni datos personales del cliente.
public record InscripcionCreada(int version, UUID inscripcionId) {
    public InscripcionCreada {
        if (version != 1 || inscripcionId == null)
            throw new IllegalArgumentException("Evento de inscripcion invalido");
    }
}
