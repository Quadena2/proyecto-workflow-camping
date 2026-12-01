// Panel de monitoreo del Admin: Flujos Iniciados, Finalizados y Bitacora en tiempo real
const rolActual = document.body.dataset.rol;

// Carga las instancias actualmente EN_CURSO
async function cargarIniciados() {
    const tbody = document.getElementById("tbody-iniciados");
    try {
        const lista = await apiJson("/api/admin/instancias?estado=EN_CURSO");
        if (!lista || lista.length === 0) {
            tbody.innerHTML = `<tr><td colspan="8" class="texto-suave">No hay flujos en curso.</td></tr>`;
            return;
        }
        tbody.innerHTML = lista.map(i => `
            <tr>
                <td>#${i.id}</td>
                <td>${escaparHtml(i.titulo)}</td>
                <td>${escaparHtml(i.flujoNombre)}</td>
                <td><strong>${escaparHtml(i.procesoCodigo)}</strong> - ${escaparHtml(i.procesoNombre)}</td>
                <td>${escaparHtml(i.procesoRolResponsable || "-")}</td>
                <td>${escaparHtml(i.creadoPorNombre)}</td>
                <td>${formatearFecha(i.iniciadoEn)}</td>
                <td><a class="btn btn-secundario btn-chico" href="/bandeja/instancias/${i.id}">Ver</a></td>
            </tr>
        `).join("");
    } catch (err) {
        mostrarAlerta("alerta-monitoreo", "error", err.message);
    }
}

// Carga las instancias ya FINALIZADAS con su resultado final
async function cargarFinalizados() {
    const tbody = document.getElementById("tbody-finalizados");
    try {
        const lista = await apiJson("/api/admin/instancias?estado=FINALIZADO");
        if (!lista || lista.length === 0) {
            tbody.innerHTML = `<tr><td colspan="7" class="texto-suave">No hay flujos finalizados todavia.</td></tr>`;
            return;
        }
        tbody.innerHTML = lista.map(i => `
            <tr>
                <td>#${i.id}</td>
                <td>${escaparHtml(i.titulo)}</td>
                <td>${escaparHtml(i.flujoNombre)}</td>
                <td><span class="badge badge-FINALIZADO">${escaparHtml(i.resultadoFinal || "FINALIZADO")}</span></td>
                <td>${escaparHtml(i.creadoPorNombre)}</td>
                <td>${formatearFecha(i.finalizadoEn)}</td>
                <td><a class="btn btn-secundario btn-chico" href="/bandeja/instancias/${i.id}">Ver</a></td>
            </tr>
        `).join("");
    } catch (err) {
        mostrarAlerta("alerta-monitoreo", "error", err.message);
    }
}

// Carga la bitacora inmutable global (ultimos 100 eventos)
async function cargarLogs() {
    const tbody = document.getElementById("tbody-logs");
    try {
        const logs = await apiJson("/api/admin/logs?limite=100");
        if (!logs || logs.length === 0) {
            tbody.innerHTML = `<tr><td colspan="7" class="texto-suave">Sin registros en la bitacora.</td></tr>`;
            return;
        }
        tbody.innerHTML = logs.map(l => `
            <tr>
                <td>${formatearFecha(l.fecha)}</td>
                <td><a href="/bandeja/instancias/${l.instanciaId}">#${l.instanciaId}</a></td>
                <td>${escaparHtml(l.usuarioNombre)} (${escaparHtml(l.rolUsuario)})</td>
                <td><strong>${escaparHtml(l.accion)}</strong></td>
                <td>${escaparHtml(l.procesoOrigenNombre || "-")} &rarr; ${escaparHtml(l.procesoDestinoNombre || "-")}</td>
                <td>${escaparHtml(l.decision || "-")}</td>
                <td>${escaparHtml(l.comentario || "-")}</td>
            </tr>
        `).join("");
    } catch (err) {
        mostrarAlerta("alerta-monitoreo", "error", err.message);
    }
}

function cargarTodo() {
    cargarIniciados();
    cargarFinalizados();
    cargarLogs();
}

// Arranque inicial y suscripcion WebSocket a /topic/bandeja/ADMIN
document.addEventListener("DOMContentLoaded", function () {
    cargarTodo();
    conectarBandejaWs(rolActual, function (evento) {
        mostrarAlerta("alerta-monitoreo", "info",
            "Movimiento en vivo: #" + evento.instanciaId + " (" + evento.titulo + ") -> " + evento.mensaje);
        cargarTodo();
    });
});
