package com.camp_colibri.campamento.dto.response;

import java.time.OffsetDateTime;

// Mensaje enviado por WebSocket STOMP a /topic/bandeja/{ROL} para refrescar ventanas en tiempo real
public record EventoBandejaWs(
        String tipo,
        Long instanciaId,
        String titulo,
        String rolAfectado,
        String procesoCodigo,
        String procesoNombre,
        String estado,
        String resultadoFinal,
        String mensaje,
        OffsetDateTime fecha) {
}
