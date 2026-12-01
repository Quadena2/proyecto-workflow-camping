package com.camp_colibri.campamento.model;

import java.time.OffsetDateTime;

import com.camp_colibri.campamento.model.enums.EstadoInstancia;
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
public class Instancia {

    private Long id;
    private Long flujoId;
    private Long procesoActualId;
    private String titulo;
    private EstadoInstancia estado;
    private String resultadoFinal;
    private String datos;
    private int pasoFormulario;
    private Long creadoPorUsuarioId;
    private int version;
    private OffsetDateTime creadoEn;
    private OffsetDateTime actualizadoEn;
    private OffsetDateTime iniciadoEn;
    private OffsetDateTime finalizadoEn;

    // Campos de lectura traidos por JOIN para mostrar contexto en bandejas y monitoreo
    private String flujoCodigo;
    private String flujoNombre;
    private String procesoCodigo;
    private String procesoNombre;
    private TipoProceso procesoTipo;
    private Rol procesoRolResponsable;
    private String procesoEtiquetaAccion;
    private String procesoFormulario;
    private String creadoPorUsername;
    private String creadoPorNombre;
}
