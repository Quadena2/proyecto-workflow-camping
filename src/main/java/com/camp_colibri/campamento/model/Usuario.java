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
public class Usuario {
    private Long id;
    private String username;
    private String passwordHash;
    private String nombreCompleto;
    private String email;
    private Rol rol;
    private boolean activo;
    private OffsetDateTime creadoEn;
    private OffsetDateTime actualizadoEn;
}