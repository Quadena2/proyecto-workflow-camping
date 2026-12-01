package com.camp_colibri.campamento.dto.request;

import com.camp_colibri.campamento.model.enums.EstadoFlujo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Entrada JSON para crear o actualizar un flujo
public record FlujoRequest(
        @NotBlank @Size(max = 40) String codigo,
        @NotBlank @Size(max = 120) String nombre,
        String descripcion,
        EstadoFlujo estado) {
}
