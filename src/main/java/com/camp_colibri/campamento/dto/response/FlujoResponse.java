package com.camp_colibri.campamento.dto.response;

import java.time.OffsetDateTime;

import com.camp_colibri.campamento.model.Flujo;
import com.camp_colibri.campamento.model.enums.EstadoFlujo;

// Salida JSON de un flujo con indicador de bloqueo por instancias en curso
public record FlujoResponse(
        Long id,
        String codigo,
        String nombre,
        String descripcion,
        EstadoFlujo estado,
        Long creadoPor,
        boolean tieneInstanciasEnCurso,
        OffsetDateTime creadoEn,
        OffsetDateTime actualizadoEn) {

    // Convierte el modelo Flujo a DTO de respuesta
    public static FlujoResponse from(Flujo f, boolean tieneInstanciasEnCurso) {
        return new FlujoResponse(
                f.getId(),
                f.getCodigo(),
                f.getNombre(),
                f.getDescripcion(),
                f.getEstado(),
                f.getCreadoPor(),
                tieneInstanciasEnCurso,
                f.getCreadoEn(),
                f.getActualizadoEn());
    }
}
