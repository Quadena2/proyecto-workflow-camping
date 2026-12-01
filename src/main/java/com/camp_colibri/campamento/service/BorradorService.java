package com.camp_colibri.campamento.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.camp_colibri.campamento.dto.request.BorradorRequest;
import com.camp_colibri.campamento.dto.response.BorradorResponse;
import com.camp_colibri.campamento.exception.RecursoNoEncontradoException;
import com.camp_colibri.campamento.model.Borrador;
import com.camp_colibri.campamento.model.Usuario;
import com.camp_colibri.campamento.repository.BorradorRepository;
import com.camp_colibri.campamento.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BorradorService {

    private final BorradorRepository borradorRepository;
    private final UsuarioRepository usuarioRepository;

    // Resuelve el usuario logueado desde su username
    private Usuario buscarUsuario(String username) {
        return usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado: " + username));
    }

    // Listar todos los borradores del usuario autenticado
    public List<BorradorResponse> listarMisBorradores(String username) {
        Usuario usuario = buscarUsuario(username);
        return borradorRepository.findByUsuarioId(usuario.getId()).stream()
                .map(BorradorResponse::from)
                .toList();
    }

    // Recuperar un borrador especifico para retomar al pulsar Atras/Siguiente o reabrir la pantalla
    public BorradorResponse obtenerBorrador(String username, String tipo, Long referenciaId) {
        Usuario usuario = buscarUsuario(username);
        Borrador borrador = borradorRepository.findByUsuarioTipoRef(usuario.getId(), tipo, referenciaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe borrador guardado para tipo: " + tipo));
        return BorradorResponse.from(borrador);
    }

    // Crear o actualizar el borrador en cada cambio de paso (Atras/Siguiente)
    @Transactional
    public BorradorResponse guardarPaso(String username, BorradorRequest req) {
        Usuario usuario = buscarUsuario(username);
        Optional<Borrador> existente = borradorRepository.findByUsuarioTipoRef(
                usuario.getId(), req.tipo(), req.referenciaId());

        Long borradorId;
        if (existente.isPresent()) {
            // Si ya existe, actualiza paso y datos conservando el mismo registro
            Borrador actualizar = Borrador.builder()
                    .id(existente.get().getId())
                    .pasoActual(req.pasoActual())
                    .datos(req.datos())
                    .build();
            borradorRepository.update(actualizar);
            borradorId = actualizar.getId();
        } else {
            // Si no existe, inserta el borrador inicial
            Borrador nuevo = Borrador.builder()
                    .usuarioId(usuario.getId())
                    .tipo(req.tipo())
                    .referenciaId(req.referenciaId())
                    .pasoActual(req.pasoActual())
                    .datos(req.datos())
                    .build();
            borradorId = borradorRepository.save(nuevo);
        }

        Borrador guardado = borradorRepository.findById(borradorId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Borrador no encontrado con id: " + borradorId));
        return BorradorResponse.from(guardado);
    }

    // Eliminar el borrador una vez confirmado o descartado el formulario
    @Transactional
    public void eliminarBorrador(String username, String tipo, Long referenciaId) {
        Usuario usuario = buscarUsuario(username);
        borradorRepository.deleteByUsuarioTipoRef(usuario.getId(), tipo, referenciaId);
    }
}
