package com.camp_colibri.campamento.model;

import java.time.OffsetDateTime;

import com.camp_colibri.campamento.model.enums.Rol;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LogAuditoria {

    private Long id;
    private Long instanciaId;
    private Long usuarioId;
    private String usuarioUsername;
    private String usuarioNombre;
    private Rol rolUsuario;
    private String accion;
    private Long procesoOrigenId;
    private String procesoOrigenNombre;
    private Long procesoDestinoId;
    private String procesoDestinoNombre;
    private String decision;
    private String comentario;
    private String datosPaso;
    private OffsetDateTime fecha;
}
