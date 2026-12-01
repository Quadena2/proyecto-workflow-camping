package com.camp_colibri.campamento.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CondicionOpcion {
    private Long id;
    private Long condicionId;
    private String valor;
    private String etiqueta;
    private int orden;
    private Long procesoDestinoId;
    private Long condicionDestinoId;
    private boolean requiereComentario;
}
