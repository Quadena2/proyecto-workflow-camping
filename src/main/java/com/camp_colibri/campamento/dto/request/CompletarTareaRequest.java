package com.camp_colibri.campamento.dto.request;

import java.util.Map;

// Entrada JSON para confirmar/completar la tarea actual y disparar el motor de workflow
public record CompletarTareaRequest(
        Map<String, Object> datosPaso,
        String decision,
        String comentario) {
}
