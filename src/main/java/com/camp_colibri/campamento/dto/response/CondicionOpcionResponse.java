package com.camp_colibri.campamento.dto.response;

import com.camp_colibri.campamento.model.CondicionOpcion;

// Salida JSON de una rama de condicion
public record CondicionOpcionResponse(
        Long id,
        Long condicionId,
        String valor,
        String etiqueta,
        int orden,
        Long procesoDestinoId,
        Long condicionDestinoId,
        boolean requiereComentario) {

    // Convierte el modelo CondicionOpcion a DTO de respuesta
    public static CondicionOpcionResponse from(CondicionOpcion o) {
        return new CondicionOpcionResponse(
                o.getId(),
                o.getCondicionId(),
                o.getValor(),
                o.getEtiqueta(),
                o.getOrden(),
                o.getProcesoDestinoId(),
                o.getCondicionDestinoId(),
                o.isRequiereComentario());
    }
}
