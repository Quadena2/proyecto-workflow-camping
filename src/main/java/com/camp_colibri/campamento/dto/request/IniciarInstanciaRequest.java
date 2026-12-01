package com.camp_colibri.campamento.dto.request;

import java.util.Map;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Entrada JSON para iniciar una nueva instancia en estado BORRADOR
public record IniciarInstanciaRequest(
        @NotNull Long flujoId,
        @Size(max = 150) String titulo,
        Map<String, Object> datos,
        @Min(1) Integer pasoFormulario) {
}
