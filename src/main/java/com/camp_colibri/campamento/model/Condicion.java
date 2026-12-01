package com.camp_colibri.campamento.model;

import java.time.OffsetDateTime;

import org.springframework.jdbc.core.simple.JdbcClient;

import com.camp_colibri.campamento.model.enums.TipoEvaluacion;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Condicion {

    private Long id;
    private Long flujoId;
    private String codigo;
    private String pregunta;
    private TipoEvaluacion tipoEvaluacion;
    private String campoEvaluado;
    private Long procesoOrigenId;
    private boolean activa;
    private OffsetDateTime creadoEn;
    private OffsetDateTime actualizadoEn;
}
