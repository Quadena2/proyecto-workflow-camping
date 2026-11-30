package com.camp_colibri.campamento.dto.request;

import com.camp_colibri.campamento.model.enums.Rol;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CrearUsuarioRequest(
        @NotBlank @Size(min = 3, max = 30) String username,
        @NotBlank @Size(min = 6, max = 100) String password,
        @NotBlank @Size(max = 120) String nombreCompleto,
        @NotBlank @Email String email,
        @NotNull Rol rol) {
}
