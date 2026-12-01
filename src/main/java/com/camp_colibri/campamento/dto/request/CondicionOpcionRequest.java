package com.camp_colibri.campamento.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Entrada JSON para cada rama/opcion de una condicion
public record CondicionOpcionRequest(
        @NotBlank @Size(max = 40) String valor,
        @NotBlank @Size(max = 80) String etiqueta,
        int orden,
        Long procesoDestinoId,
        Long condicionDestinoId,
        boolean requiereComentario) {
}
