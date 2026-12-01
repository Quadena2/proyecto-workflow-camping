package com.camp_colibri.campamento.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.camp_colibri.campamento.dto.response.LogAuditoriaResponse;
import com.camp_colibri.campamento.model.LogAuditoria;
import com.camp_colibri.campamento.model.Proceso;
import com.camp_colibri.campamento.model.Usuario;
import com.camp_colibri.campamento.repository.LogRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class LogAuditoriaService {

    private final LogRepository logRepository;

    // Registra una transicion dentro de la misma transaccion del motor de workflow
    @Transactional
    public Long registrarTransicion(
            Long instanciaId,
            Usuario usuario,
            String accion,
            Proceso origen,
            Proceso destino,
            String decision,
            String comentario,
            String datosPaso) {

        LogAuditoria log = LogAuditoria.builder()
                .instanciaId(instanciaId)
                .usuarioId(usuario.getId())
                .rolUsuario(usuario.getRol())
                .accion(accion)
                .procesoOrigenId(origen != null ? origen.getId() : null)
                .procesoOrigenNombre(origen != null ? origen.getCodigo() + " - " + origen.getNombre() : null)
                .procesoDestinoId(destino != null ? destino.getId() : null)
                .procesoDestinoNombre(destino != null ? destino.getCodigo() + " - " + destino.getNombre() : null)
                .decision(decision)
                .comentario(comentario)
                .datosPaso(datosPaso)
                .build();

        return logRepository.save(log);
    }

    // Obtener la linea de tiempo completa de una instancia
    public List<LogAuditoriaResponse> listarPorInstancia(Long instanciaId) {
        return logRepository.findByInstanciaId(instanciaId).stream()
                .map(LogAuditoriaResponse::from)
                .toList();
    }

    // Listar ultimos registros globales de auditoria (acotando el limite entre 1 y 500)
    public List<LogAuditoriaResponse> listarRecientes(int limite) {
        int limiteSeguro = Math.max(1, Math.min(limite, 500));
        return logRepository.findRecientes(limiteSeguro).stream()
                .map(LogAuditoriaResponse::from)
                .toList();
    }
}
