package com.camp_colibri.campamento.dto.response;

import java.time.OffsetDateTime;

import com.camp_colibri.campamento.model.LogAuditoria;
import com.camp_colibri.campamento.model.enums.Rol;

// Salida JSON de un registro inmutable de bitacora
public record LogAuditoriaResponse(
        Long id,
        Long instanciaId,
        Long usuarioId,
        String usuarioUsername,
        String usuarioNombre,
        Rol rolUsuario,
        String accion,
        Long procesoOrigenId,
        String procesoOrigenNombre,
        Long procesoDestinoId,
        String procesoDestinoNombre,
        String decision,
        String comentario,
        String datosPaso,
        OffsetDateTime fecha) {

    // Convierte el modelo LogAuditoria a DTO de respuesta
    public static LogAuditoriaResponse from(LogAuditoria l) {
        return new LogAuditoriaResponse(
                l.getId(),
                l.getInstanciaId(),
                l.getUsuarioId(),
                l.getUsuarioUsername(),
                l.getUsuarioNombre(),
                l.getRolUsuario(),
                l.getAccion(),
                l.getProcesoOrigenId(),
                l.getProcesoOrigenNombre(),
                l.getProcesoDestinoId(),
                l.getProcesoDestinoNombre(),
                l.getDecision(),
                l.getComentario(),
                l.getDatosPaso(),
                l.getFecha());
    }
}
