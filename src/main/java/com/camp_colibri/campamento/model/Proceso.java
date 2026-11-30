package com.camp_colibri.campamento.model;

import java.time.OffsetDateTime;

import com.camp_colibri.campamento.model.enums.Rol;
import com.camp_colibri.campamento.model.enums.TipoProceso;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Proceso {

    private Long id;
    private Long flujoId;
    private String codigo;
    private String nombre;
    private String descripcion;
    private TipoProceso tipo;
    private Rol rolResponsable;
    private int orden;
    private boolean esInicial;
    private Long siguienteProcesoId;
    private String resultadoFinal;
    private String etiquetaAccion;
    private String formulario;
    private boolean activo;
    private OffsetDateTime creadoEn;
    private OffsetDateTime actualizadoEn;
}
