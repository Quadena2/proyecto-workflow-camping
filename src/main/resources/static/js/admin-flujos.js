// Panel Admin de Diseno: Flujos (con asistente Atras/Siguiente en /api/borradores), Procesos y Condiciones
const rolActual = document.body.dataset.rol;
const TIPO_BORRADOR = "FLUJO_WIZARD";

let listaFlujos = [];
let flujoSeleccionado = null;
let listaProcesos = [];
let listaCondiciones = [];
let pasoWizard = 1;

// Recupera el borrador del asistente de flujo si el Admin dejo algo a medias
async function recuperarBorradorFlujo() {
    try {
        const borrador = await apiJson("/api/borradores/" + TIPO_BORRADOR);
        const datos = JSON.parse(borrador.datos || "{}");
        document.getElementById("flujo-edit-id").value = datos.editId || "";
        document.getElementById("flujo-codigo").value = datos.codigo || "";
        document.getElementById("flujo-nombre").value = datos.nombre || "";
        document.getElementById("flujo-descripcion").value = datos.descripcion || "";
        document.getElementById("flujo-estado").value = datos.estado || "BORRADOR";
        mostrarPasoWizard(borrador.pasoActual || 1);
        mostrarAlerta("alerta-diseno", "info", "Se recupero tu borrador guardado del asistente de flujo.");
    } catch (err) {
        mostrarPasoWizard(1);
    }
}

// Guarda el estado del asistente en /api/borradores al pulsar Atras o Siguiente
async function irPasoFlujo(nuevoPaso) {
    ocultarAlerta("alerta-diseno");
    const datos = {
        editId: document.getElementById("flujo-edit-id").value || null,
        codigo: document.getElementById("flujo-codigo").value.trim(),
        nombre: document.getElementById("flujo-nombre").value.trim(),
        descripcion: document.getElementById("flujo-descripcion").value.trim(),
        estado: document.getElementById("flujo-estado").value
    };

    if (nuevoPaso === 2 && (!datos.codigo || !datos.nombre)) {
        mostrarAlerta("alerta-diseno", "error", "Completa codigo y nombre antes de pasar al Paso 2.");
        return;
    }

    try {
        await apiJson("/api/borradores", {
            method: "PUT",
            body: JSON.stringify({
                tipo: TIPO_BORRADOR,
                referenciaId: null,
                pasoActual: nuevoPaso,
                datos: JSON.stringify(datos)
            })
        });
        mostrarPasoWizard(nuevoPaso);
        mostrarAlerta("alerta-diseno", "ok", "Borrador guardado en Paso " + nuevoPaso + ".");
    } catch (err) {
        mostrarAlerta("alerta-diseno", "error", err.message);
    }
}

// Muestra Paso 1 o Paso 2 del asistente de flujos
function mostrarPasoWizard(paso) {
    pasoWizard = paso;
    document.getElementById("wiz-paso-1").style.display = (paso === 1) ? "block" : "none";
    document.getElementById("wiz-paso-2").style.display = (paso === 2) ? "block" : "none";
    document.getElementById("wiz-ind-1").className = (paso === 1) ? "paso-item activo" : "paso-item";
    document.getElementById("wiz-ind-2").className = (paso === 2) ? "paso-item activo" : "paso-item";

    if (paso === 2) {
        document.getElementById("wiz-resumen-codigo").textContent = document.getElementById("flujo-codigo").value.trim();
        document.getElementById("wiz-resumen-nombre").textContent = document.getElementById("flujo-nombre").value.trim();
    }
}

// Confirma el asistente: crea o actualiza el flujo real y limpia el borrador
async function confirmarGuardarFlujo() {
    ocultarAlerta("alerta-diseno");
    const editId = document.getElementById("flujo-edit-id").value;
    const payload = {
        codigo: document.getElementById("flujo-codigo").value.trim(),
        nombre: document.getElementById("flujo-nombre").value.trim(),
        descripcion: document.getElementById("flujo-descripcion").value.trim() || null,
        estado: document.getElementById("flujo-estado").value
    };

    try {
        let flujoGuardado;
        if (editId) {
            flujoGuardado = await apiJson("/api/admin/flujos/" + editId, { method: "PUT", body: JSON.stringify(payload) });
            mostrarAlerta("alerta-diseno", "ok", "Flujo #" + editId + " actualizado.");
        } else {
            flujoGuardado = await apiJson("/api/admin/flujos", { method: "POST", body: JSON.stringify(payload) });
            mostrarAlerta("alerta-diseno", "ok", "Flujo '" + payload.nombre + "' creado. Ahora puedes agregar sus procesos abajo.");
        }
        await descartarBorradorFlujo(true);
        await cargarFlujos();
        // Si se creo un flujo nuevo, abre automaticamente su panel de diseno
        if (!editId && flujoGuardado) {
            seleccionarFlujo(flujoGuardado.id);
        }
    } catch (err) {
        mostrarAlerta("alerta-diseno", "error", err.message);
    }
}

// Limpia el formulario del asistente y elimina el borrador de la BD
async function descartarBorradorFlujo(silencioso = false) {
    try {
        await apiJson("/api/borradores/" + TIPO_BORRADOR, { method: "DELETE" });
    } catch (e) {
        // Ignora si no existia borrador
    }
    document.getElementById("flujo-edit-id").value = "";
    document.getElementById("flujo-codigo").value = "";
    document.getElementById("flujo-nombre").value = "";
    document.getElementById("flujo-descripcion").value = "";
    document.getElementById("flujo-estado").value = "BORRADOR";
    document.getElementById("titulo-wizard-flujo").textContent = "Asistente de Flujo (con Borrador Atras / Siguiente)";
    mostrarPasoWizard(1);
    if (!silencioso) {
        mostrarAlerta("alerta-diseno", "info", "Borrador descartado.");
    }
}

// Carga un flujo existente dentro del asistente para editarlo
function cargarFlujoEnWizard(id) {
    const f = listaFlujos.find(x => x.id === id);
    if (!f) return;
    document.getElementById("flujo-edit-id").value = f.id;
    document.getElementById("flujo-codigo").value = f.codigo;
    document.getElementById("flujo-nombre").value = f.nombre;
    document.getElementById("flujo-descripcion").value = f.descripcion || "";
    document.getElementById("flujo-estado").value = f.estado;
    document.getElementById("titulo-wizard-flujo").textContent = "Editando Flujo #" + f.id;
    mostrarPasoWizard(1);
    window.scrollTo({ top: 0, behavior: "smooth" });
}

// Carga la lista de todos los flujos
async function cargarFlujos() {
    const tbody = document.getElementById("tbody-flujos");
    try {
        listaFlujos = await apiJson("/api/admin/flujos");
        if (!listaFlujos || listaFlujos.length === 0) {
            tbody.innerHTML = `<tr><td colspan="6" class="texto-suave">No hay flujos creados.</td></tr>`;
            return;
        }
        tbody.innerHTML = listaFlujos.map(f => `
            <tr>
                <td>${f.id}</td>
                <td><strong>${escaparHtml(f.codigo)}</strong></td>
                <td>${escaparHtml(f.nombre)}</td>
                <td><span class="badge badge-${f.estado}">${escaparHtml(f.estado)}</span></td>
                <td>${f.tieneInstanciasEnCurso ? '<span class="badge badge-BORRADOR">Bloqueado (en curso)</span>' : '<span class="texto-suave">Editable</span>'}</td>
                <td>
                    <button type="button" class="btn-chico" onclick="seleccionarFlujo(${f.id})">Disenar</button>
                    <button type="button" class="btn-secundario btn-chico" onclick="cargarFlujoEnWizard(${f.id})">Editar</button>
                    <button type="button" class="btn-peligro btn-chico" onclick="eliminarFlujo(${f.id})">Eliminar</button>
                </td>
            </tr>
        `).join("");
    } catch (err) {
        mostrarAlerta("alerta-diseno", "error", err.message);
    }
}

async function eliminarFlujo(id) {
    if (!confirm("Seguro que deseas eliminar el flujo #" + id + "?")) return;
    ocultarAlerta("alerta-diseno");
    try {
        await apiJson("/api/admin/flujos/" + id, { method: "DELETE" });
        if (flujoSeleccionado && flujoSeleccionado.id === id) {
            flujoSeleccionado = null;
            document.getElementById("panel-detalle-flujo").style.display = "none";
        }
        mostrarAlerta("alerta-diseno", "ok", "Flujo eliminado.");
        cargarFlujos();
    } catch (err) {
        mostrarAlerta("alerta-diseno", "error", err.message);
    }
}

// Abre las tablas de Procesos y Condiciones del flujo elegido
async function seleccionarFlujo(flujoId) {
    flujoSeleccionado = listaFlujos.find(f => f.id === flujoId);
    if (!flujoSeleccionado) return;
    document.getElementById("detalle-flujo-titulo").textContent =
        flujoSeleccionado.nombre + " (" + flujoSeleccionado.codigo + ")";
    document.getElementById("panel-detalle-flujo").style.display = "block";
    ocultarAlerta("alerta-proceso");
    ocultarAlerta("alerta-condicion");
    limpiarFormProceso();
    await cargarProcesosYCondiciones();
    limpiarFormCondicion();
}

async function cargarProcesosYCondiciones() {
    if (!flujoSeleccionado) return;
    try {
        listaProcesos = await apiJson("/api/admin/flujos/" + flujoSeleccionado.id + "/procesos");
        listaCondiciones = await apiJson("/api/admin/flujos/" + flujoSeleccionado.id + "/condiciones");
        pintarProcesos();
        pintarCondiciones();
        llenarSelectsDeProcesos();
    } catch (err) {
        mostrarAlerta("alerta-proceso", "error", err.message);
    }
}

function nombreProcesoPorId(id) {
    if (!id) return "-";
    const p = listaProcesos.find(x => x.id === id);
    return p ? (p.codigo + " - " + p.nombre) : ("#" + id);
}

function nombreCondicionPorId(id) {
    if (!id) return "-";
    const c = listaCondiciones.find(x => x.id === id);
    return c ? c.codigo : ("#" + id);
}

// Pinta la tabla de procesos del flujo seleccionado
function pintarProcesos() {
    const tbody = document.getElementById("tbody-procesos");
    if (!listaProcesos || listaProcesos.length === 0) {
        tbody.innerHTML = `<tr><td colspan="10" class="texto-suave">Sin procesos en este flujo. Empieza agregando tu nodo FIN y tus TAREAs abajo.</td></tr>`;
        return;
    }
    tbody.innerHTML = listaProcesos.map(p => `
        <tr>
            <td>${p.id}</td>
            <td><strong>${escaparHtml(p.codigo)}</strong></td>
            <td>${escaparHtml(p.nombre)}</td>
            <td><span class="badge">${escaparHtml(p.tipo)}</span></td>
            <td>${escaparHtml(p.rolResponsable || "-")}</td>
            <td>${p.orden}</td>
            <td>${p.esInicial ? "Si" : "No"}</td>
            <td>${escaparHtml(p.tipo === "FIN" ? ("FIN: " + p.resultadoFinal) : nombreProcesoPorId(p.siguienteProcesoId))}</td>
            <td>${p.condicionado ? '<span class="badge badge-BORRADOR">Condicionado</span>' : '<span class="texto-suave">Libre</span>'}</td>
            <td>
                <button type="button" class="btn-secundario btn-chico" onclick="editarProceso(${p.id})">Editar</button>
                <button type="button" class="btn-peligro btn-chico" onclick="eliminarProceso(${p.id})">Eliminar</button>
            </td>
        </tr>
    `).join("");
}

function llenarSelectsDeProcesos() {
    const opts = '<option value="">(Ninguno)</option>' + listaProcesos.map(p =>
        `<option value="${p.id}">${escaparHtml(p.codigo)} - ${escaparHtml(p.nombre)}</option>`
    ).join("");
    document.getElementById("proc-siguiente").innerHTML = opts;
    document.getElementById("cond-origen").innerHTML = opts;
}

// Oculta y limpia campos incompatibles cuando cambias entre TAREA y FIN
function ajustarCamposTipoProceso() {
    const esFin = document.getElementById("proc-tipo").value === "FIN";
    document.getElementById("bloque-campos-tarea").style.display = esFin ? "none" : "flex";
    document.getElementById("bloque-campos-fin").style.display = esFin ? "flex" : "none";

    document.getElementById("proc-rol").required = !esFin;
    document.getElementById("proc-resultado").required = esFin;

    if (esFin) {
        document.getElementById("proc-rol").value = "";
        document.getElementById("proc-siguiente").value = "";
        document.getElementById("proc-inicial").value = "false";
        document.getElementById("proc-etiqueta").value = "";
    } else {
        document.getElementById("proc-resultado").value = "";
    }
}

// Muestra el campo evaluado solo cuando la condicion es AUTOMATICA
function ajustarCamposTipoCondicion() {
    const esAuto = document.getElementById("cond-tipo").value === "AUTOMATICA";
    document.getElementById("grupo-cond-campo").style.display = esAuto ? "block" : "none";
    document.getElementById("cond-campo").required = esAuto;
    if (!esAuto) {
        document.getElementById("cond-campo").value = "";
    }
}

function editarProceso(procesoId) {
    const p = listaProcesos.find(x => x.id === procesoId);
    if (!p) return;
    ocultarAlerta("alerta-proceso");
    document.getElementById("proc-id").value = p.id;
    document.getElementById("proc-codigo").value = p.codigo;
    document.getElementById("proc-nombre").value = p.nombre;
    document.getElementById("proc-tipo").value = p.tipo;
    ajustarCamposTipoProceso();
    document.getElementById("proc-rol").value = p.rolResponsable || "";
    document.getElementById("proc-orden").value = p.orden;
    document.getElementById("proc-inicial").value = String(p.esInicial);
    document.getElementById("proc-siguiente").value = p.siguienteProcesoId || "";
    document.getElementById("proc-resultado").value = p.resultadoFinal || "";
    document.getElementById("proc-etiqueta").value = p.etiquetaAccion || "";
    document.getElementById("titulo-form-proceso").textContent = "Editar proceso #" + p.id + " (" + p.codigo + ")";
    document.getElementById("btn-cancelar-proceso").style.display = "inline-block";
}

function limpiarFormProceso() {
    document.getElementById("form-proceso").reset();
    document.getElementById("proc-id").value = "";
    document.getElementById("proc-tipo").value = "TAREA";
    ajustarCamposTipoProceso();
    document.getElementById("titulo-form-proceso").textContent = "Agregar proceso";
    document.getElementById("btn-cancelar-proceso").style.display = "none";
}

async function guardarProceso(ev) {
    ev.preventDefault();
    if (!flujoSeleccionado) return;
    ocultarAlerta("alerta-proceso");

    const procId = document.getElementById("proc-id").value;
    const tipo = document.getElementById("proc-tipo").value;
    const esFin = (tipo === "FIN");

    const rolVal = esFin ? "" : document.getElementById("proc-rol").value;
    const sigVal = esFin ? "" : document.getElementById("proc-siguiente").value;
    const resVal = esFin ? document.getElementById("proc-resultado").value.trim() : "";
    const etqVal = esFin ? "" : document.getElementById("proc-etiqueta").value.trim();

    // Conserva el formulario JSON previo si estamos editando un proceso existente
    const existente = procId ? listaProcesos.find(x => x.id === Number(procId)) : null;

    const payload = {
        codigo: document.getElementById("proc-codigo").value.trim(),
        nombre: document.getElementById("proc-nombre").value.trim(),
        descripcion: existente ? existente.descripcion : null,
        tipo: tipo,
        rolResponsable: rolVal || null,
        orden: Number(document.getElementById("proc-orden").value || 0),
        esInicial: esFin ? false : (document.getElementById("proc-inicial").value === "true"),
        siguienteProcesoId: sigVal ? Number(sigVal) : null,
        resultadoFinal: resVal || null,
        etiquetaAccion: etqVal || null,
        formulario: existente ? existente.formulario : "{}",
        activo: true
    };

    try {
        if (procId) {
            await apiJson("/api/admin/flujos/" + flujoSeleccionado.id + "/procesos/" + procId, {
                method: "PUT",
                body: JSON.stringify(payload)
            });
            mostrarAlerta("alerta-proceso", "ok", "Proceso actualizado.");
        } else {
            await apiJson("/api/admin/flujos/" + flujoSeleccionado.id + "/procesos", {
                method: "POST",
                body: JSON.stringify(payload)
            });
            mostrarAlerta("alerta-proceso", "ok", "Proceso creado.");
        }
        limpiarFormProceso();
        await cargarProcesosYCondiciones();
        limpiarFormCondicion();
    } catch (err) {
        mostrarAlerta("alerta-proceso", "error", err.message);
    }
}

async function eliminarProceso(procesoId) {
    if (!flujoSeleccionado) return;
    if (!confirm("Seguro que deseas eliminar el proceso #" + procesoId + "?")) return;
    ocultarAlerta("alerta-proceso");
    try {
        await apiJson("/api/admin/flujos/" + flujoSeleccionado.id + "/procesos/" + procesoId, { method: "DELETE" });
        mostrarAlerta("alerta-proceso", "ok", "Proceso eliminado.");
        await cargarProcesosYCondiciones();
        limpiarFormCondicion();
    } catch (err) {
        mostrarAlerta("alerta-proceso", "error", err.message);
    }
}

// Pinta la tabla de condiciones y sus ramas
function pintarCondiciones() {
    const tbody = document.getElementById("tbody-condiciones");
    if (!listaCondiciones || listaCondiciones.length === 0) {
        tbody.innerHTML = `<tr><td colspan="7" class="texto-suave">Sin condiciones en este flujo.</td></tr>`;
        return;
    }
    tbody.innerHTML = listaCondiciones.map(c => {
        const ramasHtml = (c.opciones || []).map(o => {
            const dest = o.procesoDestinoId
                ? ("Proceso " + nombreProcesoPorId(o.procesoDestinoId))
                : ("Condicion " + nombreCondicionPorId(o.condicionDestinoId));
            return `<div><strong>${escaparHtml(o.valor)}</strong> (${escaparHtml(o.etiqueta)}) &rarr; ${escaparHtml(dest)}</div>`;
        }).join("");
        const origenInfo = c.tipoEvaluacion === "AUTOMATICA"
            ? ("Campo: " + (c.campoEvaluado || "-"))
            : ("Desde: " + nombreProcesoPorId(c.procesoOrigenId));
        return `
            <tr>
                <td>${c.id}</td>
                <td><strong>${escaparHtml(c.codigo)}</strong></td>
                <td>${escaparHtml(c.pregunta)}</td>
                <td><span class="badge">${escaparHtml(c.tipoEvaluacion)}</span></td>
                <td>${escaparHtml(origenInfo)}</td>
                <td>${ramasHtml}</td>
                <td>
                    <button type="button" class="btn-secundario btn-chico" onclick="editarCondicion(${c.id})">Editar</button>
                    <button type="button" class="btn-peligro btn-chico" onclick="eliminarCondicion(${c.id})">Eliminar</button>
                </td>
            </tr>
        `;
    }).join("");
}

// Agrega una fila editable de rama en el formulario de condiciones
function agregarFilaOpcion(op = null) {
    const tbody = document.getElementById("tbody-opciones-form");
    const tr = document.createElement("tr");
    const tipoDest = (op && op.condicionDestinoId) ? "CONDICION" : "PROCESO";
    const destId = op ? (op.procesoDestinoId || op.condicionDestinoId || "") : "";

    tr.innerHTML = `
        <td><input type="text" class="op-valor" value="${escaparHtml(op ? op.valor : "")}" required placeholder="SI / NO"></td>
        <td><input type="text" class="op-etiqueta" value="${escaparHtml(op ? op.etiqueta : "")}" required placeholder="Texto visible"></td>
        <td>
            <select class="op-tipo-destino" onchange="actualizarOpcionesDestino(this)">
                <option value="PROCESO" ${tipoDest === "PROCESO" ? "selected" : ""}>Proceso</option>
                <option value="CONDICION" ${tipoDest === "CONDICION" ? "selected" : ""}>Condicion</option>
            </select>
        </td>
        <td><select class="op-destino" required></select></td>
        <td>
            <select class="op-comentario">
                <option value="false" ${op && op.requiereComentario ? "" : "selected"}>No</option>
                <option value="true" ${op && op.requiereComentario ? "selected" : ""}>Si</option>
            </select>
        </td>
        <td><button type="button" class="btn-peligro btn-chico" onclick="this.closest('tr').remove()">X</button></td>
    `;
    tbody.appendChild(tr);
    actualizarOpcionesDestino(tr.querySelector(".op-tipo-destino"), destId);
}

// Llena el select de destino segun si la rama apunta a un Proceso o a otra Condicion
function actualizarOpcionesDestino(selectTipo, valorSeleccionado = "") {
    const tr = selectTipo.closest("tr");
    const selectDest = tr.querySelector(".op-destino");
    const lista = (selectTipo.value === "PROCESO") ? listaProcesos : listaCondiciones;

    selectDest.innerHTML = '<option value="">-- Selecciona --</option>' + lista.map(item => {
        const texto = item.codigo + " - " + (item.nombre || item.pregunta);
        const sel = (String(item.id) === String(valorSeleccionado)) ? "selected" : "";
        return `<option value="${item.id}" ${sel}>${escaparHtml(texto)}</option>`;
    }).join("");
}

function editarCondicion(condicionId) {
    const c = listaCondiciones.find(x => x.id === condicionId);
    if (!c) return;
    ocultarAlerta("alerta-condicion");
    document.getElementById("cond-id").value = c.id;
    document.getElementById("cond-codigo").value = c.codigo;
    document.getElementById("cond-pregunta").value = c.pregunta;
    document.getElementById("cond-tipo").value = c.tipoEvaluacion;
    ajustarCamposTipoCondicion();
    document.getElementById("cond-campo").value = c.campoEvaluado || "";
    document.getElementById("cond-origen").value = c.procesoOrigenId || "";

    const tbody = document.getElementById("tbody-opciones-form");
    tbody.innerHTML = "";
    (c.opciones || []).forEach(op => agregarFilaOpcion(op));

    document.getElementById("titulo-form-condicion").textContent = "Editar condicion #" + c.id + " (" + c.codigo + ")";
    document.getElementById("btn-cancelar-condicion").style.display = "inline-block";
}

function limpiarFormCondicion() {
    document.getElementById("form-condicion").reset();
    document.getElementById("cond-id").value = "";
    document.getElementById("cond-tipo").value = "MANUAL";
    ajustarCamposTipoCondicion();
    document.getElementById("tbody-opciones-form").innerHTML = "";
    agregarFilaOpcion();
    document.getElementById("titulo-form-condicion").textContent = "Agregar condicion";
    document.getElementById("btn-cancelar-condicion").style.display = "none";
}

async function guardarCondicion(ev) {
    ev.preventDefault();
    if (!flujoSeleccionado) return;
    ocultarAlerta("alerta-condicion");

    const condId = document.getElementById("cond-id").value;
    const filas = document.querySelectorAll("#tbody-opciones-form tr");
    if (filas.length === 0) {
        mostrarAlerta("alerta-condicion", "error", "Agrega al menos una rama/opcion de decision.");
        return;
    }

    const opciones = [];
    for (let idx = 0; idx < filas.length; idx++) {
        const tr = filas[idx];
        const tipoDest = tr.querySelector(".op-tipo-destino").value;
        const rawDest = tr.querySelector(".op-destino").value;
        if (!rawDest) {
            mostrarAlerta("alerta-condicion", "error", "Selecciona un destino en todas las ramas.");
            return;
        }
        const destId = Number(rawDest);
        opciones.push({
            valor: tr.querySelector(".op-valor").value.trim(),
            etiqueta: tr.querySelector(".op-etiqueta").value.trim(),
            orden: idx + 1,
            procesoDestinoId: tipoDest === "PROCESO" ? destId : null,
            condicionDestinoId: tipoDest === "CONDICION" ? destId : null,
            requiereComentario: tr.querySelector(".op-comentario").value === "true"
        });
    }

    const origenVal = document.getElementById("cond-origen").value;
    const campoVal = document.getElementById("cond-campo").value.trim();

    const payload = {
        codigo: document.getElementById("cond-codigo").value.trim(),
        pregunta: document.getElementById("cond-pregunta").value.trim(),
        tipoEvaluacion: document.getElementById("cond-tipo").value,
        campoEvaluado: campoVal || null,
        procesoOrigenId: origenVal ? Number(origenVal) : null,
        activa: true,
        opciones: opciones
    };

    try {
        if (condId) {
            await apiJson("/api/admin/flujos/" + flujoSeleccionado.id + "/condiciones/" + condId, {
                method: "PUT",
                body: JSON.stringify(payload)
            });
            mostrarAlerta("alerta-condicion", "ok", "Condicion actualizada.");
        } else {
            await apiJson("/api/admin/flujos/" + flujoSeleccionado.id + "/condiciones", {
                method: "POST",
                body: JSON.stringify(payload)
            });
            mostrarAlerta("alerta-condicion", "ok", "Condicion creada.");
        }
        limpiarFormCondicion();
        await cargarProcesosYCondiciones();
    } catch (err) {
        mostrarAlerta("alerta-condicion", "error", err.message);
    }
}

async function eliminarCondicion(condicionId) {
    if (!flujoSeleccionado) return;
    if (!confirm("Seguro que deseas eliminar la condicion #" + condicionId + "?")) return;
    ocultarAlerta("alerta-condicion");
    try {
        await apiJson("/api/admin/flujos/" + flujoSeleccionado.id + "/condiciones/" + condicionId, { method: "DELETE" });
        mostrarAlerta("alerta-condicion", "ok", "Condicion eliminada.");
        await cargarProcesosYCondiciones();
    } catch (err) {
        mostrarAlerta("alerta-condicion", "error", err.message);
    }
}

document.addEventListener("DOMContentLoaded", function () {
    document.getElementById("form-proceso").addEventListener("submit", guardarProceso);
    document.getElementById("form-condicion").addEventListener("submit", guardarCondicion);
    ajustarCamposTipoProceso();
    ajustarCamposTipoCondicion();
    cargarFlujos();
    recuperarBorradorFlujo();
    conectarBandejaWs(rolActual);
});
