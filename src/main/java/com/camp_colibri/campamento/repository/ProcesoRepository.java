package com.camp_colibri.campamento.repository;

import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.camp_colibri.campamento.model.Proceso;
import com.camp_colibri.campamento.model.enums.Rol;
import com.camp_colibri.campamento.model.enums.TipoProceso;

import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class ProcesoRepository {

    private final JdbcClient jdbcClient;

    private static final String SELECT_BASE = """
            SELECT id, flujo_id, codigo, nombre, descripcion, tipo, rol_responsable,
                   orden, es_inicial, siguiente_proceso_id, resultado_final,
                   etiqueta_accion, formulario, activo, creado_en, actualizado_en
            FROM procesos
            """;

    private static final RowMapper<Proceso> PROCESO_MAPPER = (rs, rowNum) -> {
        String rolStr = rs.getString("rol_responsable");
        return Proceso.builder()
                .id(rs.getLong("id"))
                .flujoId(rs.getLong("flujo_id"))
                .codigo(rs.getString("codigo"))
                .nombre(rs.getString("nombre"))
                .descripcion(rs.getString("descripcion"))
                .tipo(TipoProceso.valueOf(rs.getString("tipo")))
                .rolResponsable(rolStr != null ? Rol.valueOf(rolStr) : null)
                .orden(rs.getInt("orden"))
                .esInicial(rs.getBoolean("es_inicial"))
                .siguienteProcesoId(rs.getObject("siguiente_proceso_id", Long.class))
                .resultadoFinal(rs.getString("resultado_final"))
                .etiquetaAccion(rs.getString("etiqueta_accion"))
                .formulario(rs.getString("formulario"))
                .activo(rs.getBoolean("activo"))
                .creadoEn(rs.getObject("creado_en", OffsetDateTime.class))
                .actualizadoEn(rs.getObject("actualizado_en", OffsetDateTime.class))
                .build();
    };

    // Listar procesos de un flujo ordenados por secuencia
    public List<Proceso> findByFlujoId(Long flujoId) {
        String sql = SELECT_BASE + " WHERE flujo_id = :flujoId ORDER BY orden, id";
        return jdbcClient.sql(sql)
                .param("flujoId", flujoId)
                .query(PROCESO_MAPPER)
                .list();
    }

    // Buscar proceso por ID
    public Optional<Proceso> findById(Long id) {
        String sql = SELECT_BASE + " WHERE id = :id";
        return jdbcClient.sql(sql)
                .param("id", id)
                .query(PROCESO_MAPPER)
                .optional();
    }

    // Buscar el proceso inicial de un flujo (clave para iniciar instancias)
    public Optional<Proceso> findInicialByFlujoId(Long flujoId) {
        String sql = SELECT_BASE + " WHERE flujo_id = :flujoId AND es_inicial = TRUE";
        return jdbcClient.sql(sql)
                .param("flujoId", flujoId)
                .query(PROCESO_MAPPER)
                .optional();
    }

    // Validar codigo unico dentro del flujo
    public boolean existsByFlujoIdAndCodigo(Long flujoId, String codigo) {
        String sql = """
                SELECT EXISTS (
                    SELECT 1 FROM procesos WHERE flujo_id = :flujoId AND codigo = :codigo
                )
                """;
        return jdbcClient.sql(sql)
                .param("flujoId", flujoId)
                .param("codigo", codigo)
                .query(Boolean.class)
                .single();
    }

    // Validar si el flujo ya tiene proceso inicial (al crear)
    public boolean existsInicialByFlujoId(Long flujoId) {
        String sql = """
                SELECT EXISTS (
                    SELECT 1 FROM procesos WHERE flujo_id = :flujoId AND es_inicial = TRUE
                )
                """;
        return jdbcClient.sql(sql)
                .param("flujoId", flujoId)
                .query(Boolean.class)
                .single();
    }

    // Validar si otro proceso del flujo ya es inicial (al actualizar)
    public boolean existsInicialByFlujoIdAndIdNot(Long flujoId, Long id) {
        String sql = """
                SELECT EXISTS (
                    SELECT 1 FROM procesos WHERE flujo_id = :flujoId AND es_inicial = TRUE AND id <> :id
                )
                """;
        return jdbcClient.sql(sql)
                .param("flujoId", flujoId)
                .param("id", id)
                .query(Boolean.class)
                .single();
    }

    // Verificar si otro proceso apunta a este como siguiente_proceso_id
    public boolean esSiguienteDeOtroProceso(Long procesoId) {
        String sql = """
                SELECT EXISTS (
                    SELECT 1 FROM procesos WHERE siguiente_proceso_id = :procesoId
                )
                """;
        return jdbcClient.sql(sql)
                .param("procesoId", procesoId)
                .query(Boolean.class)
                .single();
    }

    // Verificar si alguna instancia esta parada en este proceso
    public boolean tieneInstanciasEnEsteProceso(Long procesoId) {
        String sql = """
                SELECT EXISTS (
                    SELECT 1 FROM instancias WHERE proceso_actual_id = :procesoId
                )
                """;
        return jdbcClient.sql(sql)
                .param("procesoId", procesoId)
                .query(Boolean.class)
                .single();
    }

    // Insertar proceso (nota el CAST(:formulario AS jsonb) en VALUES)
    public Long save(Proceso p) {
        String sql = """
                INSERT INTO procesos (
                    flujo_id, codigo, nombre, descripcion, tipo, rol_responsable,
                    orden, es_inicial, siguiente_proceso_id, resultado_final,
                    etiqueta_accion, formulario, activo
                )
                VALUES (
                    :flujoId, :codigo, :nombre, :descripcion, :tipo, :rolResponsable,
                    :orden, :esInicial, :siguienteProcesoId, :resultadoFinal,
                    :etiquetaAccion, CAST(:formulario AS jsonb), :activo
                )
                RETURNING id
                """;
        return jdbcClient.sql(sql)
                .param("flujoId", p.getFlujoId())
                .param("codigo", p.getCodigo())
                .param("nombre", p.getNombre())
                .param("descripcion", p.getDescripcion(), Types.VARCHAR)
                .param("tipo", p.getTipo().name())
                .param("rolResponsable", p.getRolResponsable() != null ? p.getRolResponsable().name() : null, Types.VARCHAR)
                .param("orden", p.getOrden())
                .param("esInicial", p.isEsInicial())
                .param("siguienteProcesoId", p.getSiguienteProcesoId(), Types.BIGINT)
                .param("resultadoFinal", p.getResultadoFinal(), Types.VARCHAR)
                .param("etiquetaAccion", p.getEtiquetaAccion(), Types.VARCHAR)
                .param("formulario", normalizarFormulario(p.getFormulario()), Types.VARCHAR)
                .param("activo", p.isActivo())
                .query(Long.class)
                .single();
    }

    // Actualizar proceso (nota el formulario = CAST(:formulario AS jsonb) en SET)
    public boolean update(Proceso p) {
        String sql = """
                UPDATE procesos
                SET codigo = :codigo,
                    nombre = :nombre,
                    descripcion = :descripcion,
                    tipo = :tipo,
                    rol_responsable = :rolResponsable,
                    orden = :orden,
                    es_inicial = :esInicial,
                    siguiente_proceso_id = :siguienteProcesoId,
                    resultado_final = :resultadoFinal,
                    etiqueta_accion = :etiquetaAccion,
                    formulario = CAST(:formulario AS jsonb),
                    activo = :activo,
                    actualizado_en = NOW()
                WHERE id = :id
                """;
        int filas = jdbcClient.sql(sql)
                .param("codigo", p.getCodigo())
                .param("nombre", p.getNombre())
                .param("descripcion", p.getDescripcion(), Types.VARCHAR)
                .param("tipo", p.getTipo().name())
                .param("rolResponsable", p.getRolResponsable() != null ? p.getRolResponsable().name() : null, Types.VARCHAR)
                .param("orden", p.getOrden())
                .param("esInicial", p.isEsInicial())
                .param("siguienteProcesoId", p.getSiguienteProcesoId(), Types.BIGINT)
                .param("resultadoFinal", p.getResultadoFinal(), Types.VARCHAR)
                .param("etiquetaAccion", p.getEtiquetaAccion(), Types.VARCHAR)
                .param("formulario", normalizarFormulario(p.getFormulario()), Types.VARCHAR)
                .param("activo", p.isActivo())
                .param("id", p.getId())
                .update();
        return filas > 0;
    }

    // Eliminar proceso por ID
    public boolean deleteById(Long id) {
        String sql = "DELETE FROM procesos WHERE id = :id";
        int filas = jdbcClient.sql(sql)
                .param("id", id)
                .update();
        return filas > 0;
    }

    private static String normalizarFormulario(String formulario) {
        return (formulario == null || formulario.isBlank()) ? "{}" : formulario;
    }
}
