package com.camp_colibri.campamento.dto.response;

import java.time.OffsetDateTime;
import jakarta.validation.constraints.*;
import com.camp_colibri.campamento.model.Usuario;
import com.camp_colibri.campamento.model.enums.Rol;

// Salida JSON
public record UsuarioResponse(
        Long id,
        String username,
        String nombreCompleto,
        String email,
        Rol rol,
        boolean activo,
        OffsetDateTime creadoEn,
        OffsetDateTime actualizadoEn) {
    public static UsuarioResponse from(Usuario u) {
        return new UsuarioResponse(u.getId(), u.getUsername(), u.getNombreCompleto(), u.getEmail(), u.getRol(),
                u.isActivo(), u.getCreadoEn(), u.getActualizadoEn());
    }
}
