package com.camp_colibri.campamento.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Entrada JSON para guardar el paso actual de un asistente multipaso
public record BorradorRequest(
        @NotBlank @Size(max = 30) String tipo,
        Long referenciaId,
        @Min(1) int pasoActual,
        String datos) {
}
