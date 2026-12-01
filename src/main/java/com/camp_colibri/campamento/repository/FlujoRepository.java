package com.camp_colibri.campamento.repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.camp_colibri.campamento.model.Flujo;
import com.camp_colibri.campamento.model.enums.EstadoFlujo;

import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class FlujoRepository {

    private final JdbcClient jdbcClient;

    // RowMapper Flujo
    private static final RowMapper<Flujo> FLUJO_MAPPER = (rs, rowNum) -> Flujo.builder()
            .id(rs.getLong("id"))
            .codigo(rs.getString("codigo"))
            .nombre(rs.getString("nombre"))
            .descripcion(rs.getString("descripcion"))
            .estado(EstadoFlujo.valueOf(rs.getString("estado")))
            .creadoPor(rs.getObject("creado_por", Long.class))
            .creadoEn(rs.getObject("creado_en", OffsetDateTime.class))
            .actualizadoEn(rs.getObject("actualizado_en", OffsetDateTime.class))
            .build();

    // Mostrar todos los flujos
    public List<Flujo> findAll() {
        String sql = """
                SELECT id, codigo, nombre, descripcion, estado, creado_por, creado_en, actualizado_en
                FROM flujos ORDER BY id
                """;
        return jdbcClient.sql(sql)
                .query(FLUJO_MAPPER)
                .list();
    }

    // Mostrar un flujo por id
    public Optional<Flujo> findById(Long id) {
        String sql = """
                SELECT id, codigo, nombre, descripcion, estado, creado_por, creado_en, actualizado_en
                FROM flujos WHERE id = :id
                """;
        return jdbcClient.sql(sql)
                .param("id", id)
                .query(FLUJO_MAPPER)
                .optional();
    }

    // Existe el flujo por codigo
    public boolean existsByCodigo(String codigo) {
        String sql = """
                SELECT EXISTS (SELECT 1 FROM flujos WHERE codigo = :codigo)
                """;
        return jdbcClient.sql(sql)
                .param("codigo", codigo)
                .query(Boolean.class)
                .single();
    }

    // Guardar flujo
    public Long save(Flujo f) {
        String sql = """
                INSERT INTO flujos (codigo, nombre, descripcion, estado, creado_por)
                VALUES (:codigo, :nombre, :descripcion, :estado, :creadoPor)
                RETURNING id
                """;
        return jdbcClient.sql(sql)
                .param("codigo", f.getCodigo())
                .param("nombre", f.getNombre())
                .param("descripcion", f.getDescripcion())
                .param("estado", f.getEstado().name())
                .param("creadoPor", f.getCreadoPor())
                .query(Long.class)
                .single();
    }

    // Actualizar flujo
    public boolean update(Flujo f) {
        String sql = """
                UPDATE flujos
                SET codigo = :codigo,
                    nombre = :nombre,
                    descripcion = :descripcion,
                    estado = :estado,
                    actualizado_en = now()
                WHERE id = :id
                """;
        int filasAfectadas = jdbcClient.sql(sql)
                .param("codigo", f.getCodigo())
                .param("nombre", f.getNombre())
                .param("descripcion", f.getDescripcion())
                .param("estado", f.getEstado().name())
                .param("id", f.getId())
                .update();
        return filasAfectadas > 0;
    }

    // Borrar flujo
    public boolean deleteById(Long id) {
        String sql = """
                DELETE FROM flujos WHERE id = :id
                """;
        int filasAfectadas = jdbcClient.sql(sql)
                .param("id", id)
                .update();

        return filasAfectadas > 0;
    }

    // Consultas auxiliares
    // Verificar si el flujo tiene instancia en curso
    public boolean tieneInstanciasEnCurso(Long flujoId) {
        String sql = """
                SELECT EXISTS (SELECT 1 FROM instancias WHERE flujo_id = :flujoId AND estado = 'EN_CURSO')
                """;
        return jdbcClient.sql(sql)
                .param("flujoId", flujoId)
                .query(Boolean.class)
                .single();
    }

    // Verificar si tiene instancias
    public boolean tieneInstancias(Long flujoId) {
        String sql = """
                SELECT EXISTS (SELECT 1 FROM instancias WHERE flujo_id = :flujoId)
                """;
        return jdbcClient.sql(sql)
                .param("flujoId", flujoId)
                .query(Boolean.class)
                .single();
    }
}
