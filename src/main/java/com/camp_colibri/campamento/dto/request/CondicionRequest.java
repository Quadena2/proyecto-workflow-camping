package com.camp_colibri.campamento.dto.request;

import java.util.List;

import com.camp_colibri.campamento.model.enums.TipoEvaluacion;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Entrada JSON para crear o actualizar una condicion junto con sus opciones
public record CondicionRequest(
        @NotBlank @Size(max = 20) String codigo,
        @NotBlank @Size(max = 200) String pregunta,
        @NotNull TipoEvaluacion tipoEvaluacion,
        @Size(max = 60) String campoEvaluado,
        Long procesoOrigenId,
        Boolean activa,
        @NotEmpty @Valid List<CondicionOpcionRequest> opciones) {
}
