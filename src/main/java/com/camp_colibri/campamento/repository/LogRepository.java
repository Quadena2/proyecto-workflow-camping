package com.camp_colibri.campamento.repository;

import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.camp_colibri.campamento.model.LogAuditoria;
import com.camp_colibri.campamento.model.enums.Rol;

import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class LogRepository {

    private final JdbcClient jdbcClient;

    // Consulta base uniendo usuarios para mostrar username y nombre en la bitacora
    private static final String SELECT_BASE = """
            SELECT l.id, l.instancia_id, l.usuario_id,
                   u.username AS usuario_username,
                   u.nombre_completo AS usuario_nombre,
                   l.rol_usuario, l.accion,
                   l.proceso_origen_id, l.proceso_origen_nombre,
                   l.proceso_destino_id, l.proceso_destino_nombre,
                   l.decision, l.comentario, l.datos_paso, l.fecha
            FROM log_auditoria l
            JOIN usuarios u ON u.id = l.usuario_id
            """;

    // Traduce una fila de log_auditoria al modelo LogAuditoria
    private static final RowMapper<LogAuditoria> LOG_MAPPER = (rs, rowNum) -> LogAuditoria.builder()
            .id(rs.getLong("id"))
            .instanciaId(rs.getLong("instancia_id"))
            .usuarioId(rs.getLong("usuario_id"))
            .usuarioUsername(rs.getString("usuario_username"))
            .usuarioNombre(rs.getString("usuario_nombre"))
            .rolUsuario(Rol.valueOf(rs.getString("rol_usuario")))
            .accion(rs.getString("accion"))
            .procesoOrigenId(rs.getObject("proceso_origen_id", Long.class))
            .procesoOrigenNombre(rs.getString("proceso_origen_nombre"))
            .procesoDestinoId(rs.getObject("proceso_destino_id", Long.class))
            .procesoDestinoNombre(rs.getString("proceso_destino_nombre"))
            .decision(rs.getString("decision"))
            .comentario(rs.getString("comentario"))
            .datosPaso(rs.getString("datos_paso"))
            .fecha(rs.getObject("fecha", OffsetDateTime.class))
            .build();

    // Insertar registro inmutable en la bitacora (nunca existe UPDATE ni DELETE)
    public Long save(LogAuditoria log) {
        String sql = """
                INSERT INTO log_auditoria (
                    instancia_id, usuario_id, rol_usuario, accion,
                    proceso_origen_id, proceso_origen_nombre,
                    proceso_destino_id, proceso_destino_nombre,
                    decision, comentario, datos_paso
                )
                VALUES (
                    :instanciaId, :usuarioId, :rolUsuario, :accion,
                    :procesoOrigenId, :procesoOrigenNombre,
                    :procesoDestinoId, :procesoDestinoNombre,
                    :decision, :comentario, CAST(:datosPaso AS jsonb)
                )
                RETURNING id
                """;
        String datosLimpios = (log.getDatosPaso() == null || log.getDatosPaso().isBlank())
                ? null
                : log.getDatosPaso();

        return jdbcClient.sql(sql)
                .param("instanciaId", log.getInstanciaId())
                .param("usuarioId", log.getUsuarioId())
                .param("rolUsuario", log.getRolUsuario().name())
                .param("accion", log.getAccion())
                .param("procesoOrigenId", log.getProcesoOrigenId(), Types.BIGINT)
                .param("procesoOrigenNombre", log.getProcesoOrigenNombre(), Types.VARCHAR)
                .param("procesoDestinoId", log.getProcesoDestinoId(), Types.BIGINT)
                .param("procesoDestinoNombre", log.getProcesoDestinoNombre(), Types.VARCHAR)
                .param("decision", log.getDecision(), Types.VARCHAR)
                .param("comentario", log.getComentario(), Types.VARCHAR)
                .param("datosPaso", datosLimpios, Types.VARCHAR)
                .query(Long.class)
                .single();
    }

    // Listar historial cronologico completo de una instancia
    public List<LogAuditoria> findByInstanciaId(Long instanciaId) {
        String sql = SELECT_BASE + " WHERE l.instancia_id = :instanciaId ORDER BY l.fecha ASC, l.id ASC";
        return jdbcClient.sql(sql)
                .param("instanciaId", instanciaId)
                .query(LOG_MAPPER)
                .list();
    }

    // Listar las ultimas transiciones registradas en todo el sistema
    public List<LogAuditoria> findRecientes(int limite) {
        String sql = SELECT_BASE + " ORDER BY l.fecha DESC, l.id DESC LIMIT :limite";
        return jdbcClient.sql(sql)
                .param("limite", limite)
                .query(LOG_MAPPER)
                .list();
    }
}
