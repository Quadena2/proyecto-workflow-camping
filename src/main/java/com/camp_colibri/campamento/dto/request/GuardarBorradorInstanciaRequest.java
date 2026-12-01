package com.camp_colibri.campamento.dto.request;

import java.util.Map;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Entrada JSON para persistir el progreso al navegar Atras/Siguiente sin perder datos
public record GuardarBorradorInstanciaRequest(
        @Size(max = 150) String titulo,
        Map<String, Object> datos,
        @NotNull @Min(1) Integer pasoFormulario) {
}
