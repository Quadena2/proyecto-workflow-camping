package com.camp_colibri.campamento.repository;

import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.camp_colibri.campamento.model.Condicion;
import com.camp_colibri.campamento.model.CondicionOpcion;
import com.camp_colibri.campamento.model.enums.TipoEvaluacion;

import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class CondicionRepository {

    private final JdbcClient jdbcClient;

    private static final String SELECT_CONDICION_BASE = """
            SELECT id, flujo_id, codigo, pregunta, tipo_evaluacion, campo_evaluado,
                   proceso_origen_id, activa, creado_en, actualizado_en
            FROM condiciones
            """;

    private static final String SELECT_OPCION_BASE = """
            SELECT id, condicion_id, valor, etiqueta, orden,
                   proceso_destino_id, condicion_destino_id, requiere_comentario
            FROM condicion_opciones
            """;

    private static final RowMapper<Condicion> CONDICION_MAPPER = (rs, rowNum) -> Condicion.builder()
            .id(rs.getLong("id"))
            .flujoId(rs.getLong("flujo_id"))
            .codigo(rs.getString("codigo"))
            .pregunta(rs.getString("pregunta"))
            .tipoEvaluacion(TipoEvaluacion.valueOf(rs.getString("tipo_evaluacion")))
            .campoEvaluado(rs.getString("campo_evaluado"))
            .procesoOrigenId(rs.getObject("proceso_origen_id", Long.class))
            .activa(rs.getBoolean("activa"))
            .creadoEn(rs.getObject("creado_en", OffsetDateTime.class))
            .actualizadoEn(rs.getObject("actualizado_en", OffsetDateTime.class))
            .build();

    private static final RowMapper<CondicionOpcion> OPCION_MAPPER = (rs, rowNum) -> CondicionOpcion.builder()
            .id(rs.getLong("id"))
            .condicionId(rs.getLong("condicion_id"))
            .valor(rs.getString("valor"))
            .etiqueta(rs.getString("etiqueta"))
            .orden(rs.getInt("orden"))
            .procesoDestinoId(rs.getObject("proceso_destino_id", Long.class))
            .condicionDestinoId(rs.getObject("condicion_destino_id", Long.class))
            .requiereComentario(rs.getBoolean("requiere_comentario"))
            .build();

    // Listar todas las condiciones de un flujo
    public List<Condicion> findByFlujoId(Long flujoId) {
        String sql = SELECT_CONDICION_BASE + " WHERE flujo_id = :flujoId ORDER BY id";
        return jdbcClient.sql(sql)
                .param("flujoId", flujoId)
                .query(CONDICION_MAPPER)
                .list();
    }

    // Buscar una condicion por ID
    public Optional<Condicion> findById(Long id) {
        String sql = SELECT_CONDICION_BASE + " WHERE id = :id";
        return jdbcClient.sql(sql)
                .param("id", id)
                .query(CONDICION_MAPPER)
                .optional();
    }

    // Buscar la condicion activa que se dispara al completar un proceso (usado por
    // el Motor)
    public Optional<Condicion> findActivaByProcesoOrigenId(Long procesoOrigenId) {
        String sql = SELECT_CONDICION_BASE + " WHERE proceso_origen_id = :procesoOrigenId AND activa = TRUE";
        return jdbcClient.sql(sql)
                .param("procesoOrigenId", procesoOrigenId)
                .query(CONDICION_MAPPER)
                .optional();
    }

    // Validar codigo unico de condicion dentro del flujo
    public boolean existsByFlujoIdAndCodigo(Long flujoId, String codigo) {
        String sql = """
                SELECT EXISTS (
                    SELECT 1 FROM condiciones WHERE flujo_id = :flujoId AND codigo = :codigo
                )
                """;
        return jdbcClient.sql(sql)
                .param("flujoId", flujoId)
                .param("codigo", codigo)
                .query(Boolean.class)
                .single();
    }

    // Validar si un proceso ya tiene una condicion activa saliente (al crear)
    public boolean existsActivaByProcesoOrigenId(Long procesoOrigenId) {
        String sql = """
                SELECT EXISTS (
                    SELECT 1 FROM condiciones WHERE proceso_origen_id = :procesoOrigenId AND activa = TRUE
                )
                """;
        return jdbcClient.sql(sql)
                .param("procesoOrigenId", procesoOrigenId)
                .query(Boolean.class)
                .single();
    }

    // Validar si otro registro de condicion ya sale activa del mismo proceso (al
    // actualizar)
    public boolean existsActivaByProcesoOrigenIdAndIdNot(Long procesoOrigenId, Long id) {
        String sql = """
                SELECT EXISTS (
                    SELECT 1 FROM condiciones
                    WHERE proceso_origen_id = :procesoOrigenId AND activa = TRUE AND id <> :id
                )
                """;
        return jdbcClient.sql(sql)
                .param("procesoOrigenId", procesoOrigenId)
                .param("id", id)
                .query(Boolean.class)
                .single();
    }

    // Insertar nueva condicion y devolver su ID generado
    public Long save(Condicion c) {
        String sql = """
                INSERT INTO condiciones (
                    flujo_id, codigo, pregunta, tipo_evaluacion,
                    campo_evaluado, proceso_origen_id, activa
                )
                VALUES (
                    :flujoId, :codigo, :pregunta, :tipoEvaluacion,
                    :campoEvaluado, :procesoOrigenId, :activa
                )
                RETURNING id
                """;
        return jdbcClient.sql(sql)
                .param("flujoId", c.getFlujoId())
                .param("codigo", c.getCodigo())
                .param("pregunta", c.getPregunta())
                .param("tipoEvaluacion", c.getTipoEvaluacion().name())
                .param("campoEvaluado", c.getCampoEvaluado(), Types.VARCHAR)
                .param("procesoOrigenId", c.getProcesoOrigenId(), Types.BIGINT)
                .param("activa", c.isActiva())
                .query(Long.class)
                .single();
    }

    // Actualizar datos de una condicion existente
    public boolean update(Condicion c) {
        String sql = """
                UPDATE condiciones
                SET codigo = :codigo,
                    pregunta = :pregunta,
                    tipo_evaluacion = :tipoEvaluacion,
                    campo_evaluado = :campoEvaluado,
                    proceso_origen_id = :procesoOrigenId,
                    activa = :activa,
                    actualizado_en = NOW()
                WHERE id = :id
                """;
        int filas = jdbcClient.sql(sql)
                .param("codigo", c.getCodigo())
                .param("pregunta", c.getPregunta())
                .param("tipoEvaluacion", c.getTipoEvaluacion().name())
                .param("campoEvaluado", c.getCampoEvaluado(), Types.VARCHAR)
                .param("procesoOrigenId", c.getProcesoOrigenId(), Types.BIGINT)
                .param("activa", c.isActiva())
                .param("id", c.getId())
                .update();
        return filas > 0;
    }

    // Eliminar condicion (sus opciones se eliminan en cascada por ON DELETE
    // CASCADE)
    public boolean deleteById(Long id) {
        String sql = "DELETE FROM condiciones WHERE id = :id";
        int filas = jdbcClient.sql(sql)
                .param("id", id)
                .update();
        return filas > 0;
    }

    // Listar las ramas de una condicion ordenadas por orden e ID
    public List<CondicionOpcion> findOpcionesByCondicionId(Long condicionId) {
        String sql = SELECT_OPCION_BASE + " WHERE condicion_id = :condicionId ORDER BY orden, id";
        return jdbcClient.sql(sql)
                .param("condicionId", condicionId)
                .query(OPCION_MAPPER)
                .list();
    }

    // Buscar una rama especifica por valor (ej. "APROBAR", "true", "SI" -> usado
    // por el Motor)
    public Optional<CondicionOpcion> findOpcionByCondicionIdAndValor(Long condicionId, String valor) {
        String sql = SELECT_OPCION_BASE + " WHERE condicion_id = :condicionId AND valor = :valor";
        return jdbcClient.sql(sql)
                .param("condicionId", condicionId)
                .param("valor", valor)
                .query(OPCION_MAPPER)
                .optional();
    }

    // Insertar una rama de condicion (uno de los dos destinos siempre sera null por
    // regla XOR)
    public Long saveOpcion(CondicionOpcion o) {
        String sql = """
                INSERT INTO condicion_opciones (
                    condicion_id, valor, etiqueta, orden,
                    proceso_destino_id, condicion_destino_id, requiere_comentario
                )
                VALUES (
                    :condicionId, :valor, :etiqueta, :orden,
                    :procesoDestinoId, :condicionDestinoId, :requiereComentario
                )
                RETURNING id
                """;
        return jdbcClient.sql(sql)
                .param("condicionId", o.getCondicionId())
                .param("valor", o.getValor())
                .param("etiqueta", o.getEtiqueta())
                .param("orden", o.getOrden())
                .param("procesoDestinoId", o.getProcesoDestinoId(), Types.BIGINT)
                .param("condicionDestinoId", o.getCondicionDestinoId(), Types.BIGINT)
                .param("requiereComentario", o.isRequiereComentario())
                .query(Long.class)
                .single();
    }

    // Borrar todas las ramas de una condicion (util al reemplazar ramas en un
    // UPDATE transaccional)
    public int deleteOpcionesByCondicionId(Long condicionId) {
        String sql = "DELETE FROM condicion_opciones WHERE condicion_id = :condicionId";
        return jdbcClient.sql(sql)
                .param("condicionId", condicionId)
                .update();
    }

    // Verificar si un proceso esta condicionado (tiene condicion saliente activa o
    // es destino de una condicion activa)
    public boolean estaProcesoCondicionado(Long procesoId) {
        String sql = """
                SELECT (
                    EXISTS (
                        SELECT 1 FROM condiciones
                        WHERE proceso_origen_id = :procesoId AND activa = TRUE
                    )
                    OR EXISTS (
                        SELECT 1 FROM condicion_opciones co
                        JOIN condiciones c ON c.id = co.condicion_id
                        WHERE co.proceso_destino_id = :procesoId AND c.activa = TRUE
                    )
                )
                """;
        return jdbcClient.sql(sql)
                .param("procesoId", procesoId)
                .query(Boolean.class)
                .single();
    }

    // Verificar si otra condicion apunta a esta condicion (ej. C1 -> C2; impide
    // borrar C2 antes de desconectar C1)
    public boolean esDestinoDeOtraCondicion(Long condicionId) {
        String sql = """
                SELECT EXISTS (
                    SELECT 1 FROM condicion_opciones WHERE condicion_destino_id = :condicionId
                )
                """;
        return jdbcClient.sql(sql)
                .param("condicionId", condicionId)
                .query(Boolean.class)
                .single();
    }
}
