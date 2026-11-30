package com.camp_colibri.campamento.repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.camp_colibri.campamento.model.Usuario;
import com.camp_colibri.campamento.model.enums.Rol;

import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class UsuarioRepository {

        private final JdbcClient jdbcClient;

        // Traduce 1 fila del result de Postgres al Modelo que manejo "Usuario"
        private static final RowMapper<Usuario> USUARIO_MAPPER = (rs, rowNum) -> Usuario.builder()
                        .id(rs.getLong("id"))
                        .username(rs.getString("username"))
                        .passwordHash(rs.getString("password_hash"))
                        .nombreCompleto(rs.getString("nombre_completo"))
                        .email(rs.getString("email"))
                        .rol(Rol.valueOf(rs.getString("rol")))
                        .activo(rs.getBoolean("activo"))
                        .creadoEn(rs.getObject("creado_en", OffsetDateTime.class))
                        .actualizadoEn(rs.getObject("actualizado_en", OffsetDateTime.class))
                        .build();

        // Select devuelve optional
        public Optional<Usuario> findByUsername(String username) {
                String sql = "SELECT  id, username, password_hash, nombre_completo, email, rol, activo, creado_en, actualizado_en "
                                +
                                "FROM usuarios WHERE username = :username";
                return jdbcClient.sql(sql)
                                .param("username", username)
                                .query(USUARIO_MAPPER)
                                .optional();
        }

        // Consultar un usuario por id
        public Optional<Usuario> findById(Long id) {
                String sql = """
                                SELECT id, username, password_hash, nombre_completo, email, rol, activo, creado_en, actualizado_en
                                FROM usuarios WHERE id = :id
                                """;
                return jdbcClient.sql(sql)
                                .param("id", id)
                                .query(USUARIO_MAPPER)
                                .optional();
        }

        // Insertar un usuario
        public Long save(Usuario u) {
                String sql = """
                                INSERT INTO usuarios (username, password_hash, nombre_completo, email, rol, activo)
                                VALUES (:username, :passwordHash, :nombreCompleto, :email, :rol, :activo)
                                RETURNING id
                                """;
                return jdbcClient.sql(sql)
                                .param("username", u.getUsername())
                                .param("passwordHash", u.getPasswordHash())
                                .param("nombreCompleto", u.getNombreCompleto())
                                .param("email", u.getEmail())
                                .param("rol", u.getRol().name())
                                .param("activo", u.isActivo())
                                .query(Long.class)
                                .single();
        }

        // Listar todos los usuarios
        public List<Usuario> findAll() {
                String sql = """
                                SELECT id, username, password_hash, nombre_completo, email, rol, activo, creado_en, actualizado_en
                                FROM usuarios
                                ORDER BY id
                                """;
                return jdbcClient.sql(sql)
                                .query(USUARIO_MAPPER)
                                .list();
        }

        // verificar si existe un usuario opr username
        public boolean exitsByUsername(String username) {
                String sql = """
                                SELECT EXISTS (SELECT 1 FROM usuarios WHERE username = :username)
                                """;
                return jdbcClient.sql(sql)
                                .param("username", username)
                                .query(Boolean.class)
                                .single();
        }

        // verificar si existe un usuario por correo
        public boolean exitsByEmail(String email) {
                String sql = """
                                SELECT EXISTS (SELECT 1 FROM usuarios WHERE email = :email)
                                """;
                return jdbcClient.sql(sql)
                                .param("email", email)
                                .query(Boolean.class)
                                .single();
        }

        // UPDATE USUARIO
        public boolean update(Usuario u) {
                String sql = """
                                UPDATE usuarios
                                SET username = :usernameNuevo,
                                    nombre_completo = :nombreNuevo,
                                    email = :emailNuevo,
                                    rol = :rolNuevo,
                                    activo = :activoNuevo,
                                    actualizado_en = now()
                                WHERE id = :id
                                """;
                int filasAfectadas = jdbcClient.sql(sql)
                                .param("usernameNuevo", u.getUsername())
                                .param("nombreNuevo", u.getNombreCompleto())
                                .param("emailNuevo", u.getEmail())
                                .param("rolNuevo", u.getRol().name())
                                .param("activoNuevo", u.isActivo())
                                .param("id", u.getId())
                                .update();

                return filasAfectadas > 0;
        }

        // UPDATE USUARIO ESTADO
        public boolean updateActivo(Long id, boolean activo) {
                String sql = """
                                UPDATE usuarios
                                SET activo = :activoNuevo,
                                    actualizado_en = now()
                                WHERE id = :id
                                """;
                int filasAfectadas = jdbcClient.sql(sql)
                                .param("activoNuevo", activo)
                                .param("id", id)
                                .update();

                return filasAfectadas > 0;
        }
}
