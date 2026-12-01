package com.camp_colibri.campamento.dto.request;

import com.camp_colibri.campamento.model.enums.Rol;
import com.camp_colibri.campamento.model.enums.TipoProceso;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Entrada JSON para crear o actualizar un proceso dentro de un flujo
public record ProcesoRequest(
        @NotBlank @Size(max = 20) String codigo,
        @NotBlank @Size(max = 120) String nombre,
        String descripcion,
        @NotNull TipoProceso tipo,
        Rol rolResponsable,
        int orden,
        boolean esInicial,
        Long siguienteProcesoId,
        @Size(max = 30) String resultadoFinal,
        @Size(max = 60) String etiquetaAccion,
        String formulario,
        Boolean activo) {
}
