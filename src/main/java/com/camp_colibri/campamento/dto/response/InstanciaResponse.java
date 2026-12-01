package com.camp_colibri.campamento.dto.response;

import java.time.OffsetDateTime;
import java.util.Map;

import com.camp_colibri.campamento.model.Instancia;
import com.camp_colibri.campamento.model.enums.EstadoInstancia;
import com.camp_colibri.campamento.model.enums.Rol;
import com.camp_colibri.campamento.model.enums.TipoProceso;

// Salida JSON completa de una instancia incluyendo datos parseados y condicion manual activa
public record InstanciaResponse(
        Long id,
        Long flujoId,
        String flujoCodigo,
        String flujoNombre,
        Long procesoActualId,
        String procesoCodigo,
        String procesoNombre,
        TipoProceso procesoTipo,
        Rol procesoRolResponsable,
        String procesoEtiquetaAccion,
        String procesoFormulario,
        String titulo,
        EstadoInstancia estado,
        String resultadoFinal,
        Map<String, Object> datos,
        int pasoFormulario,
        Long creadoPorUsuarioId,
        String creadoPorUsername,
        String creadoPorNombre,
        int version,
        boolean puedeActuar,
        CondicionResponse condicionActiva,
        OffsetDateTime creadoEn,
        OffsetDateTime actualizadoEn,
        OffsetDateTime iniciadoEn,
        OffsetDateTime finalizadoEn) {

    // Convierte el modelo Instancia a DTO de respuesta
    public static InstanciaResponse from(
            Instancia i,
            Map<String, Object> datosMap,
            boolean puedeActuar,
            CondicionResponse condicionActiva) {
        return new InstanciaResponse(
                i.getId(),
                i.getFlujoId(),
                i.getFlujoCodigo(),
                i.getFlujoNombre(),
                i.getProcesoActualId(),
                i.getProcesoCodigo(),
                i.getProcesoNombre(),
                i.getProcesoTipo(),
                i.getProcesoRolResponsable(),
                i.getProcesoEtiquetaAccion(),
                i.getProcesoFormulario(),
                i.getTitulo(),
                i.getEstado(),
                i.getResultadoFinal(),
                datosMap,
                i.getPasoFormulario(),
                i.getCreadoPorUsuarioId(),
                i.getCreadoPorUsername(),
                i.getCreadoPorNombre(),
                i.getVersion(),
                puedeActuar,
                condicionActiva,
                i.getCreadoEn(),
                i.getActualizadoEn(),
                i.getIniciadoEn(),
                i.getFinalizadoEn());
    }
}
