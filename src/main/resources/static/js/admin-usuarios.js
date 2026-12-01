// CRUD de usuarios desde el panel Admin (consume /api/admin/usuarios)
const rolActual = document.body.dataset.rol;
let listaUsuarios = [];

// Carga todos los usuarios y rellena la tabla
async function cargarUsuarios() {
    const tbody = document.getElementById("tbody-usuarios");
    try {
        listaUsuarios = await apiJson("/api/admin/usuarios");
        if (!listaUsuarios || listaUsuarios.length === 0) {
            tbody.innerHTML = `<tr><td colspan="7" class="texto-suave">No hay usuarios registrados.</td></tr>`;
            return;
        }
        tbody.innerHTML = listaUsuarios.map(u => `
            <tr>
                <td>${u.id}</td>
                <td><strong>${escaparHtml(u.username)}</strong></td>
                <td>${escaparHtml(u.nombreCompleto)}</td>
                <td>${escaparHtml(u.email)}</td>
                <td><span class="badge">${escaparHtml(u.rol)}</span></td>
                <td><span class="badge ${u.activo ? "badge-ACTIVO" : "badge-INACTIVO"}">${u.activo ? "Activo" : "Inactivo"}</span></td>
                <td>
                    <button type="button" class="btn-secundario btn-chico" onclick="editarUsuario(${u.id})">Editar</button>
                    <button type="button" class="${u.activo ? "btn-peligro" : ""} btn-chico"
                            onclick="cambiarEstado(${u.id}, ${!u.activo})">${u.activo ? "Desactivar" : "Activar"}</button>
                </td>
            </tr>
        `).join("");
    } catch (err) {
        mostrarAlerta("alerta-usuarios", "error", err.message);
    }
}

// Carga los datos de un usuario en el formulario para editarlo
function editarUsuario(id) {
    const u = listaUsuarios.find(x => x.id === id);
    if (!u) return;

    document.getElementById("usuario-id").value = u.id;
    document.getElementById("usuario-username").value = u.username;
    document.getElementById("usuario-nombre").value = u.nombreCompleto;
    document.getElementById("usuario-email").value = u.email;
    document.getElementById("usuario-rol").value = u.rol;
    document.getElementById("usuario-activo").value = String(u.activo);

    // En edicion ocultamos password y mostramos el selector activo/inactivo
    document.getElementById("grupo-password").style.display = "none";
    document.getElementById("usuario-password").required = false;
    document.getElementById("grupo-activo").style.display = "block";
    document.getElementById("titulo-form-usuario").textContent = "Editar usuario #" + u.id;
    document.getElementById("btn-cancelar-usuario").style.display = "inline-block";
    ocultarAlerta("alerta-usuarios");
}

// Vuelve el formulario al modo "Crear usuario"
function limpiarFormulario() {
    document.getElementById("form-usuario").reset();
    document.getElementById("usuario-id").value = "";
    document.getElementById("grupo-password").style.display = "block";
    document.getElementById("usuario-password").required = true;
    document.getElementById("grupo-activo").style.display = "none";
    document.getElementById("titulo-form-usuario").textContent = "Crear usuario";
    document.getElementById("btn-cancelar-usuario").style.display = "none";
}

// Crea (POST) o actualiza (PUT) segun si existe usuario-id
async function guardarUsuario(ev) {
    ev.preventDefault();
    ocultarAlerta("alerta-usuarios");

    const id = document.getElementById("usuario-id").value;
    const username = document.getElementById("usuario-username").value.trim();
    const nombreCompleto = document.getElementById("usuario-nombre").value.trim();
    const email = document.getElementById("usuario-email").value.trim();
    const rol = document.getElementById("usuario-rol").value;

    try {
        if (id) {
            const activo = document.getElementById("usuario-activo").value === "true";
            await apiJson("/api/admin/usuarios/" + id, {
                method: "PUT",
                body: JSON.stringify({ username, nombreCompleto, email, activo, rol })
            });
            mostrarAlerta("alerta-usuarios", "ok", "Usuario #" + id + " actualizado.");
        } else {
            const password = document.getElementById("usuario-password").value;
            await apiJson("/api/admin/usuarios", {
                method: "POST",
                body: JSON.stringify({ username, password, nombreCompleto, email, rol })
            });
            mostrarAlerta("alerta-usuarios", "ok", "Usuario '" + username + "' creado.");
        }
        limpiarFormulario();
        cargarUsuarios();
    } catch (err) {
        mostrarAlerta("alerta-usuarios", "error", err.message);
    }
}

// Activa o desactiva un usuario con PATCH
async function cambiarEstado(id, nuevoActivo) {
    ocultarAlerta("alerta-usuarios");
    try {
        await apiJson("/api/admin/usuarios/" + id + "/estado?activo=" + nuevoActivo, {
            method: "PATCH"
        });
        mostrarAlerta("alerta-usuarios", "ok", "Estado actualizado.");
        cargarUsuarios();
    } catch (err) {
        mostrarAlerta("alerta-usuarios", "error", err.message);
    }
}

document.addEventListener("DOMContentLoaded", function () {
    document.getElementById("usuario-password").required = true;
    document.getElementById("form-usuario").addEventListener("submit", guardarUsuario);
    cargarUsuarios();
    conectarBandejaWs(rolActual);
});
