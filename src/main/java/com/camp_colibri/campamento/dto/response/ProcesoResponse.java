package com.camp_colibri.campamento.dto.response;

import java.time.OffsetDateTime;

import com.camp_colibri.campamento.model.Proceso;
import com.camp_colibri.campamento.model.enums.Rol;
import com.camp_colibri.campamento.model.enums.TipoProceso;

// Salida JSON de un proceso con indicador de si esta bloqueado por condicion
public record ProcesoResponse(
        Long id,
        Long flujoId,
        String codigo,
        String nombre,
        String descripcion,
        TipoProceso tipo,
        Rol rolResponsable,
        int orden,
        boolean esInicial,
        Long siguienteProcesoId,
        String resultadoFinal,
        String etiquetaAccion,
        String formulario,
        boolean activo,
        boolean condicionado,
        OffsetDateTime creadoEn,
        OffsetDateTime actualizadoEn) {

    // Convierte el modelo Proceso a DTO de respuesta
    public static ProcesoResponse from(Proceso p, boolean condicionado) {
        return new ProcesoResponse(
                p.getId(),
                p.getFlujoId(),
                p.getCodigo(),
                p.getNombre(),
                p.getDescripcion(),
                p.getTipo(),
                p.getRolResponsable(),
                p.getOrden(),
                p.isEsInicial(),
                p.getSiguienteProcesoId(),
                p.getResultadoFinal(),
                p.getEtiquetaAccion(),
                p.getFormulario(),
                p.isActivo(),
                condicionado,
                p.getCreadoEn(),
                p.getActualizadoEn());
    }
}
