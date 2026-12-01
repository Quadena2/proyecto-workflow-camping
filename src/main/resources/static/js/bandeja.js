// Logica de la bandeja operativa por rol (consume /api/workflow/** y escucha WebSocket)
const rolActual = document.body.dataset.rol;

// Carga flujos activos que este rol puede iniciar (ej. CAMPISTA -> Flujo de reserva)
async function cargarFlujosDisponibles() {
    const caja = document.getElementById("caja-iniciar");
    const select = document.getElementById("select-flujo");
    try {
        const flujos = await apiJson("/api/workflow/flujos-disponibles");
        if (!flujos || flujos.length === 0) {
            caja.style.display = "none";
            return;
        }
        caja.style.display = "block";
        select.innerHTML = flujos.map(f =>
            `<option value="${f.id}">${escaparHtml(f.nombre)} (${escaparHtml(f.codigo)})</option>`
        ).join("");
    } catch (err) {
        mostrarAlerta("alerta-bandeja", "error", err.message);
    }
}

// Inicia una nueva instancia en estado BORRADOR y abre su pantalla de formulario
async function iniciarNuevaSolicitud(ev) {
    ev.preventDefault();
    ocultarAlerta("alerta-bandeja");
    const flujoId = Number(document.getElementById("select-flujo").value);
    const titulo = document.getElementById("input-titulo").value.trim();

    try {
        const creada = await apiJson("/api/workflow/instancias", {
            method: "POST",
            body: JSON.stringify({
                flujoId: flujoId,
                titulo: titulo || null,
                datos: {},
                pasoFormulario: 1
            })
        });
        window.location.href = "/bandeja/instancias/" + creada.id;
    } catch (err) {
        mostrarAlerta("alerta-bandeja", "error", err.message);
    }
}

// Carga la bandeja principal de tareas activas del rol
async function cargarBandeja() {
    const tbody = document.getElementById("tbody-bandeja");
    try {
        const lista = await apiJson("/api/workflow/bandeja");
        if (!lista || lista.length === 0) {
            tbody.innerHTML = `<tr><td colspan="7" class="texto-suave">No tienes tareas pendientes en este momento.</td></tr>`;
            return;
        }

        tbody.innerHTML = lista.map(item => {
            const textoBtn = item.puedeActuar ? "Atender" : "Ver detalle";
            const claseBtn = item.puedeActuar ? "btn btn-chico" : "btn btn-secundario btn-chico";
            return `
                <tr>
                    <td>#${item.id}</td>
                    <td>${escaparHtml(item.titulo)}</td>
                    <td>${escaparHtml(item.flujoNombre)}</td>
                    <td><strong>${escaparHtml(item.procesoCodigo)}</strong> - ${escaparHtml(item.procesoNombre)}</td>
                    <td>${escaparHtml(item.procesoRolResponsable || "-")}</td>
                    <td><span class="badge badge-${item.estado}">${escaparHtml(item.estado)}</span></td>
                    <td><a class="${claseBtn}" href="/bandeja/instancias/${item.id}">${textoBtn}</a></td>
                </tr>
            `;
        }).join("");
    } catch (err) {
        mostrarAlerta("alerta-bandeja", "error", err.message);
    }
}

// Para CAMPISTA: carga tambien su tabla de reservas ya finalizadas
async function cargarFinalizadas() {
    const caja = document.getElementById("caja-finalizadas");
    const tbody = document.getElementById("tbody-finalizadas");
    if (rolActual !== "CAMPISTA") {
        caja.style.display = "none";
        return;
    }

    caja.style.display = "block";
    try {
        const lista = await apiJson("/api/workflow/mis-finalizadas");
        if (!lista || lista.length === 0) {
            tbody.innerHTML = `<tr><td colspan="6" class="texto-suave">Aun no tienes solicitudes finalizadas.</td></tr>`;
            return;
        }
        tbody.innerHTML = lista.map(item => `
            <tr>
                <td>#${item.id}</td>
                <td>${escaparHtml(item.titulo)}</td>
                <td>${escaparHtml(item.flujoNombre)}</td>
                <td><span class="badge badge-FINALIZADO">${escaparHtml(item.resultadoFinal || "FINALIZADO")}</span></td>
                <td>${formatearFecha(item.finalizadoEn)}</td>
                <td><a class="btn btn-secundario btn-chico" href="/bandeja/instancias/${item.id}">Ver detalle</a></td>
            </tr>
        `).join("");
    } catch (err) {
        mostrarAlerta("alerta-bandeja", "error", err.message);
    }
}

// Arranque inicial de la vista y suscripcion al WebSocket del rol
document.addEventListener("DOMContentLoaded", function () {
    document.getElementById("form-iniciar").addEventListener("submit", iniciarNuevaSolicitud);
    cargarFlujosDisponibles();
    cargarBandeja();
    cargarFinalizadas();

    conectarBandejaWs(rolActual, function (evento) {
        mostrarAlerta("alerta-bandeja", "info",
            "Tiempo real: #" + evento.instanciaId + " (" + evento.titulo + ") -> " + evento.mensaje);
        cargarBandeja();
        cargarFinalizadas();
    });
});
