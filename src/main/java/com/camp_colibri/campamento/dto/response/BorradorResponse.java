package com.camp_colibri.campamento.dto.response;

import java.time.OffsetDateTime;

import com.camp_colibri.campamento.model.Borrador;

// Salida JSON de un borrador persistido
public record BorradorResponse(
        Long id,
        String tipo,
        Long referenciaId,
        int pasoActual,
        String datos,
        OffsetDateTime creadoEn,
        OffsetDateTime actualizadoEn) {

    // Convierte el modelo Borrador a DTO de respuesta
    public static BorradorResponse from(Borrador b) {
        return new BorradorResponse(
                b.getId(),
                b.getTipo(),
                b.getReferenciaId(),
                b.getPasoActual(),
                b.getDatos(),
                b.getCreadoEn(),
                b.getActualizadoEn());
    }
}
