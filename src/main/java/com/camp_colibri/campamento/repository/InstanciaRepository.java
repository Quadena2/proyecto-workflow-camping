package com.camp_colibri.campamento.repository;

import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.camp_colibri.campamento.model.Instancia;
import com.camp_colibri.campamento.model.enums.EstadoInstancia;
import com.camp_colibri.campamento.model.enums.Rol;
import com.camp_colibri.campamento.model.enums.TipoProceso;

import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class InstanciaRepository {

    private final JdbcClient jdbcClient;

    // Consulta base con JOIN a flujos, procesos y usuarios para alimentar bandejas y monitoreo
    private static final String SELECT_BASE = """
            SELECT i.id, i.flujo_id, i.proceso_actual_id, i.titulo, i.estado,
                   i.resultado_final, i.datos, i.paso_formulario, i.creado_por_usuario_id,
                   i.version, i.creado_en, i.actualizado_en, i.iniciado_en, i.finalizado_en,
                   f.codigo AS flujo_codigo, f.nombre AS flujo_nombre,
                   p.codigo AS proceso_codigo, p.nombre AS proceso_nombre,
                   p.tipo AS proceso_tipo, p.rol_responsable AS proceso_rol,
                   p.etiqueta_accion AS proceso_etiqueta_accion, p.formulario AS proceso_formulario,
                   u.username AS creador_username, u.nombre_completo AS creador_nombre
            FROM instancias i
            JOIN flujos f ON f.id = i.flujo_id
            JOIN procesos p ON p.id = i.proceso_actual_id
            JOIN usuarios u ON u.id = i.creado_por_usuario_id
            """;

    // Traduce una fila con JOIN al modelo Instancia
    private static final RowMapper<Instancia> INSTANCIA_MAPPER = (rs, rowNum) -> {
        String rolStr = rs.getString("proceso_rol");
        return Instancia.builder()
                .id(rs.getLong("id"))
                .flujoId(rs.getLong("flujo_id"))
                .procesoActualId(rs.getLong("proceso_actual_id"))
                .titulo(rs.getString("titulo"))
                .estado(EstadoInstancia.valueOf(rs.getString("estado")))
                .resultadoFinal(rs.getString("resultado_final"))
                .datos(rs.getString("datos"))
                .pasoFormulario(rs.getInt("paso_formulario"))
                .creadoPorUsuarioId(rs.getLong("creado_por_usuario_id"))
                .version(rs.getInt("version"))
                .creadoEn(rs.getObject("creado_en", OffsetDateTime.class))
                .actualizadoEn(rs.getObject("actualizado_en", OffsetDateTime.class))
                .iniciadoEn(rs.getObject("iniciado_en", OffsetDateTime.class))
                .finalizadoEn(rs.getObject("finalizado_en", OffsetDateTime.class))
                .flujoCodigo(rs.getString("flujo_codigo"))
                .flujoNombre(rs.getString("flujo_nombre"))
                .procesoCodigo(rs.getString("proceso_codigo"))
                .procesoNombre(rs.getString("proceso_nombre"))
                .procesoTipo(TipoProceso.valueOf(rs.getString("proceso_tipo")))
                .procesoRolResponsable(rolStr != null ? Rol.valueOf(rolStr) : null)
                .procesoEtiquetaAccion(rs.getString("proceso_etiqueta_accion"))
                .procesoFormulario(rs.getString("proceso_formulario"))
                .creadoPorUsername(rs.getString("creador_username"))
                .creadoPorNombre(rs.getString("creador_nombre"))
                .build();
    };

    // Buscar una instancia por ID
    public Optional<Instancia> findById(Long id) {
        String sql = SELECT_BASE + " WHERE i.id = :id";
        return jdbcClient.sql(sql)
                .param("id", id)
                .query(INSTANCIA_MAPPER)
                .optional();
    }

    // Bandeja del CAMPISTA: solo sus propias instancias en BORRADOR o EN_CURSO
    public List<Instancia> findBandejaCampista(Long usuarioId) {
        String sql = SELECT_BASE + """
                 WHERE i.creado_por_usuario_id = :usuarioId
                   AND i.estado IN ('BORRADOR', 'EN_CURSO')
                 ORDER BY i.actualizado_en DESC, i.id DESC
                """;
        return jdbcClient.sql(sql)
                .param("usuarioId", usuarioId)
                .query(INSTANCIA_MAPPER)
                .list();
    }

    // Historial de instancias finalizadas de un usuario especifico
    public List<Instancia> findFinalizadasPorUsuario(Long usuarioId) {
        String sql = SELECT_BASE + """
                 WHERE i.creado_por_usuario_id = :usuarioId
                   AND i.estado = 'FINALIZADO'
                 ORDER BY i.finalizado_en DESC, i.id DESC
                """;
        return jdbcClient.sql(sql)
                .param("usuarioId", usuarioId)
                .query(INSTANCIA_MAPPER)
                .list();
    }

    // Bandeja compartida para roles operativos (RECEPCION, ALMACEN, GUARDAPARQUE)
    public List<Instancia> findBandejaPorRol(Rol rol) {
        String sql = SELECT_BASE + """
                 WHERE i.estado = 'EN_CURSO'
                   AND p.rol_responsable = :rol
                 ORDER BY i.actualizado_en DESC, i.id DESC
                """;
        return jdbcClient.sql(sql)
                .param("rol", rol.name())
                .query(INSTANCIA_MAPPER)
                .list();
    }

    // Monitoreo Admin: filtrar instancias por estado (EN_CURSO = Iniciados, FINALIZADO = Finalizados)
    public List<Instancia> findByEstado(EstadoInstancia estado) {
        String sql = SELECT_BASE + " WHERE i.estado = :estado ORDER BY i.actualizado_en DESC, i.id DESC";
        return jdbcClient.sql(sql)
                .param("estado", estado.name())
                .query(INSTANCIA_MAPPER)
                .list();
    }

    // Monitoreo Admin: listar todas las instancias del sistema
    public List<Instancia> findAll() {
        String sql = SELECT_BASE + " ORDER BY i.actualizado_en DESC, i.id DESC";
        return jdbcClient.sql(sql)
                .query(INSTANCIA_MAPPER)
                .list();
    }

    // Insertar nueva instancia (normalmente nace en BORRADOR en el proceso inicial)
    public Long save(Instancia i) {
        String sql = """
                INSERT INTO instancias (
                    flujo_id, proceso_actual_id, titulo, estado, datos,
                    paso_formulario, creado_por_usuario_id, iniciado_en
                )
                VALUES (
                    :flujoId, :procesoActualId, :titulo, :estado, CAST(:datos AS jsonb),
                    :pasoFormulario, :creadoPorUsuarioId, :iniciadoEn
                )
                RETURNING id
                """;
        return jdbcClient.sql(sql)
                .param("flujoId", i.getFlujoId())
                .param("procesoActualId", i.getProcesoActualId())
                .param("titulo", i.getTitulo(), Types.VARCHAR)
                .param("estado", i.getEstado().name())
                .param("datos", normalizarDatos(i.getDatos()), Types.VARCHAR)
                .param("pasoFormulario", i.getPasoFormulario())
                .param("creadoPorUsuarioId", i.getCreadoPorUsuarioId())
                .param("iniciadoEn", i.getIniciadoEn(), Types.TIMESTAMP_WITH_TIMEZONE)
                .query(Long.class)
                .single();
    }

    // Guardar progreso de Atras/Siguiente con bloqueo optimista (version)
    public boolean actualizarBorrador(Long id, String titulo, String datos, int pasoFormulario, int versionEsperada) {
        String sql = """
                UPDATE instancias
                SET titulo = :titulo,
                    datos = CAST(:datos AS jsonb),
                    paso_formulario = :pasoFormulario,
                    version = version + 1,
                    actualizado_en = NOW()
                WHERE id = :id
                  AND version = :versionEsperada
                """;
        int filas = jdbcClient.sql(sql)
                .param("titulo", titulo, Types.VARCHAR)
                .param("datos", normalizarDatos(datos), Types.VARCHAR)
                .param("pasoFormulario", pasoFormulario)
                .param("id", id)
                .param("versionEsperada", versionEsperada)
                .update();
        return filas > 0;
    }

    // Mover la instancia al siguiente proceso (o nodo FIN) verificando version para evitar doble envio
    public boolean avanzarProceso(
            Long id,
            Long nuevoProcesoId,
            EstadoInstancia nuevoEstado,
            String resultadoFinal,
            String datos,
            int pasoFormulario,
            OffsetDateTime iniciadoEn,
            OffsetDateTime finalizadoEn,
            int versionEsperada) {

        String sql = """
                UPDATE instancias
                SET proceso_actual_id = :nuevoProcesoId,
                    estado = :nuevoEstado,
                    resultado_final = :resultadoFinal,
                    datos = CAST(:datos AS jsonb),
                    paso_formulario = :pasoFormulario,
                    iniciado_en = COALESCE(iniciado_en, :iniciadoEn),
                    finalizado_en = :finalizadoEn,
                    version = version + 1,
                    actualizado_en = NOW()
                WHERE id = :id
                  AND version = :versionEsperada
                """;
        int filas = jdbcClient.sql(sql)
                .param("nuevoProcesoId", nuevoProcesoId)
                .param("nuevoEstado", nuevoEstado.name())
                .param("resultadoFinal", resultadoFinal, Types.VARCHAR)
                .param("datos", normalizarDatos(datos), Types.VARCHAR)
                .param("pasoFormulario", pasoFormulario)
                .param("iniciadoEn", iniciadoEn, Types.TIMESTAMP_WITH_TIMEZONE)
                .param("finalizadoEn", finalizadoEn, Types.TIMESTAMP_WITH_TIMEZONE)
                .param("id", id)
                .param("versionEsperada", versionEsperada)
                .update();
        return filas > 0;
    }

    // Evita enviar null o vacio a la columna JSONB datos
    private static String normalizarDatos(String datos) {
        return (datos == null || datos.isBlank()) ? "{}" : datos;
    }
}
