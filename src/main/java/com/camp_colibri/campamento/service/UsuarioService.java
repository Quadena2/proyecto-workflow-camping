package com.camp_colibri.campamento.service;

import java.util.List;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.camp_colibri.campamento.dto.request.ActualizarUsuarioRequest;
import com.camp_colibri.campamento.dto.request.CrearUsuarioRequest;
import com.camp_colibri.campamento.dto.response.UsuarioResponse;
import com.camp_colibri.campamento.exception.RecursoNoEncontradoException;
import com.camp_colibri.campamento.exception.ReglaNegocioException;
import com.camp_colibri.campamento.model.Usuario;
import com.camp_colibri.campamento.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UsuarioService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    // Spring security login
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Usuario u = usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado: " + username));
        return org.springframework.security.core.userdetails.User.builder()
                .username(u.getUsername())
                .password(u.getPasswordHash())
                .roles(u.getRol().name()) // Sprin crea el rol de ADMIN
                .disabled(!u.isActivo()) // Impide login si esta desactivado
                .build();
    }

    // Listar todos los usuarios
    public List<UsuarioResponse> listarTodos() {
        return usuarioRepository.findAll().stream()
                .map(UsuarioResponse::from)
                .toList();
    }

    // Obtener usuario por id
    public UsuarioResponse obtenerPorId(Long id) {
        Usuario u = usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado con id: " + id));
        return UsuarioResponse.from(u);
    }

    // Crear un Usuario
    @Transactional
    public UsuarioResponse crear(CrearUsuarioRequest req) {
        if (usuarioRepository.exitsByUsername(req.username())) {
            throw new ReglaNegocioException("El username ya esta en uso");
        }
        if (usuarioRepository.exitsByEmail(req.email())) {
            throw new ReglaNegocioException("El email ya se encuentra registrado");
        }

        Usuario nuevo = Usuario.builder()
                .username(req.username())
                .passwordHash(passwordEncoder.encode(req.password())) // Hashea la password
                .nombreCompleto(req.nombreCompleto())
                .email(req.email())
                .rol(req.rol())
                .activo(true)
                .build();

        Long idGenerado = usuarioRepository.save(nuevo);
        return obtenerPorId(idGenerado);
    }

    @Transactional
    // Actualizar un Usuario
    public UsuarioResponse actualizar(Long id, ActualizarUsuarioRequest req) {

        // Verificar si existe el id
        Usuario actual = usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado con el id: " + id));

        if (!actual.getUsername().equals(req.username()) && usuarioRepository.exitsByUsername(req.username())) {
            throw new ReglaNegocioException("El username ya esta en uso");
        }

        if (!actual.getEmail().equals(req.email()) && usuarioRepository.exitsByEmail(req.email())) {
            throw new ReglaNegocioException("El email ya se encuentra registrado");
        }

        Usuario nuevo = Usuario.builder()
                .id(id)
                .username(req.username())
                .nombreCompleto(req.nombreCompleto())
                .email(req.email())
                .rol(req.rol())
                .activo(req.activo())
                .build();

        usuarioRepository.update(nuevo);
        return obtenerPorId(id);
    }

    @Transactional
    public void cambiarEstado(Long id, boolean activo) {
        if (usuarioRepository.findById(id).isEmpty()) {
            throw new RecursoNoEncontradoException("Usuario no encontrado con id: " + id);
        }

        usuarioRepository.updateActivo(id, activo);
    }
}
