package com.camp_colibri.campamento.repository;

import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.camp_colibri.campamento.model.Borrador;

import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class BorradorRepository {

    private final JdbcClient jdbcClient;

    private static final String SELECT_BASE = """
            SELECT id, usuario_id, tipo, referencia_id, paso_actual, datos, creado_en, actualizado_en
            FROM borradores
            """;

    // Traduce una fila de Postgres al modelo Borrador
    private static final RowMapper<Borrador> BORRADOR_MAPPER = (rs, rowNum) -> Borrador.builder()
            .id(rs.getLong("id"))
            .usuarioId(rs.getLong("usuario_id"))
            .tipo(rs.getString("tipo"))
            .referenciaId(rs.getObject("referencia_id", Long.class))
            .pasoActual(rs.getInt("paso_actual"))
            .datos(rs.getString("datos"))
            .creadoEn(rs.getObject("creado_en", OffsetDateTime.class))
            .actualizadoEn(rs.getObject("actualizado_en", OffsetDateTime.class))
            .build();

    // Listar todos los borradores de un usuario ordenados por modificacion reciente
    public List<Borrador> findByUsuarioId(Long usuarioId) {
        String sql = SELECT_BASE + " WHERE usuario_id = :usuarioId ORDER BY actualizado_en DESC";
        return jdbcClient.sql(sql)
                .param("usuarioId", usuarioId)
                .query(BORRADOR_MAPPER)
                .list();
    }

    // Buscar borrador por ID
    public Optional<Borrador> findById(Long id) {
        String sql = SELECT_BASE + " WHERE id = :id";
        return jdbcClient.sql(sql)
                .param("id", id)
                .query(BORRADOR_MAPPER)
                .optional();
    }

    // Buscar borrador por usuario, tipo y referencia (IS NOT DISTINCT FROM compara bien NULL con NULL)
    public Optional<Borrador> findByUsuarioTipoRef(Long usuarioId, String tipo, Long referenciaId) {
        String sql = SELECT_BASE + """
                 WHERE usuario_id = :usuarioId
                   AND tipo = :tipo
                   AND referencia_id IS NOT DISTINCT FROM :referenciaId
                """;
        return jdbcClient.sql(sql)
                .param("usuarioId", usuarioId)
                .param("tipo", tipo)
                .param("referenciaId", referenciaId, Types.BIGINT)
                .query(BORRADOR_MAPPER)
                .optional();
    }

    // Insertar nuevo borrador convirtiendo datos de texto a JSONB
    public Long save(Borrador b) {
        String sql = """
                INSERT INTO borradores (usuario_id, tipo, referencia_id, paso_actual, datos)
                VALUES (:usuarioId, :tipo, :referenciaId, :pasoActual, CAST(:datos AS jsonb))
                RETURNING id
                """;
        return jdbcClient.sql(sql)
                .param("usuarioId", b.getUsuarioId())
                .param("tipo", b.getTipo())
                .param("referenciaId", b.getReferenciaId(), Types.BIGINT)
                .param("pasoActual", b.getPasoActual())
                .param("datos", normalizarDatos(b.getDatos()), Types.VARCHAR)
                .query(Long.class)
                .single();
    }

    // Actualizar paso actual y datos JSONB de un borrador existente
    public boolean update(Borrador b) {
        String sql = """
                UPDATE borradores
                SET paso_actual = :pasoActual,
                    datos = CAST(:datos AS jsonb),
                    actualizado_en = NOW()
                WHERE id = :id
                """;
        int filas = jdbcClient.sql(sql)
                .param("pasoActual", b.getPasoActual())
                .param("datos", normalizarDatos(b.getDatos()), Types.VARCHAR)
                .param("id", b.getId())
                .update();
        return filas > 0;
    }

    // Eliminar el borrador cuando el usuario confirma o cancela el asistente
    public boolean deleteByUsuarioTipoRef(Long usuarioId, String tipo, Long referenciaId) {
        String sql = """
                DELETE FROM borradores
                WHERE usuario_id = :usuarioId
                  AND tipo = :tipo
                  AND referencia_id IS NOT DISTINCT FROM :referenciaId
                """;
        int filas = jdbcClient.sql(sql)
                .param("usuarioId", usuarioId)
                .param("tipo", tipo)
                .param("referenciaId", referenciaId, Types.BIGINT)
                .update();
        return filas > 0;
    }

    // Evita enviar null o vacio a una columna JSONB
    private static String normalizarDatos(String datos) {
        return (datos == null || datos.isBlank()) ? "{}" : datos;
    }
}
