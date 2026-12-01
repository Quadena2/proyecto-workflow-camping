package com.camp_colibri.campamento.model;

import java.time.OffsetDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Borrador {

    private Long id;
    private Long usuarioId;
    private String tipo;
    private Long referenciaId;
    private int pasoActual;
    private String datos;
    private OffsetDateTime creadoEn;
    private OffsetDateTime actualizadoEn;
}
