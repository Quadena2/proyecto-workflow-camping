package com.camp_colibri.campamento.dto.response;

import java.time.OffsetDateTime;
import java.util.List;

import com.camp_colibri.campamento.model.Condicion;
import com.camp_colibri.campamento.model.CondicionOpcion;
import com.camp_colibri.campamento.model.enums.TipoEvaluacion;

// Salida JSON de una condicion incluyendo su lista de ramas
public record CondicionResponse(
        Long id,
        Long flujoId,
        String codigo,
        String pregunta,
        TipoEvaluacion tipoEvaluacion,
        String campoEvaluado,
        Long procesoOrigenId,
        boolean activa,
        List<CondicionOpcionResponse> opciones,
        OffsetDateTime creadoEn,
        OffsetDateTime actualizadoEn) {

    // Convierte el modelo Condicion y sus opciones a DTO de respuesta
    public static CondicionResponse from(Condicion c, List<CondicionOpcion> opciones) {
        List<CondicionOpcionResponse> opcionesDto = opciones.stream()
                .map(CondicionOpcionResponse::from)
                .toList();
        return new CondicionResponse(
                c.getId(),
                c.getFlujoId(),
                c.getCodigo(),
                c.getPregunta(),
                c.getTipoEvaluacion(),
                c.getCampoEvaluado(),
                c.getProcesoOrigenId(),
                c.isActiva(),
                opcionesDto,
                c.getCreadoEn(),
                c.getActualizadoEn());
    }
}
