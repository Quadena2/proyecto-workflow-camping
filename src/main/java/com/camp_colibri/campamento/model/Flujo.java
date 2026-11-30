package com.camp_colibri.campamento.model;

import java.time.OffsetDateTime;

import com.camp_colibri.campamento.model.enums.EstadoFlujo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Flujo {

    private Long id;
    private String codigo;
    private String nombre;
    private String descripcion;
    private EstadoFlujo estado;
    private Long creadoPor;
    private OffsetDateTime creadoEn;
    private OffsetDateTime actualizadoEn;
}
