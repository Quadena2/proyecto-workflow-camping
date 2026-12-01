// Logica de ejecucion de una tarea (formulario dinamico, Atras/Siguiente en BD y decisiones)
const instanciaId = Number(document.body.dataset.instanciaId);
const rolActual = document.body.dataset.rol;

let instancia = null;
let pasosFormulario = [];
let pasoActual = 1;
let datosEnMemoria = {};

// Carga el detalle de la instancia y su historial de auditoria
async function cargarDetalle() {
    try {
        instancia = await apiJson("/api/workflow/instancias/" + instanciaId);
        datosEnMemoria = { ...(instancia.datos || {}) };
        pasosFormulario = extraerPasos(instancia.procesoFormulario);
        pasoActual = Math.min(Math.max(instancia.pasoFormulario || 1, 1), Math.max(pasosFormulario.length, 1));

        pintarCabecera();
        pintarDatosAcumulados();
        pintarAreaAccion();
        cargarHistorial();
    } catch (err) {
        mostrarAlerta("alerta-tarea", "error", err.message);
    }
}

// Lee el JSON de formulario guardado en la tabla procesos
function extraerPasos(jsonTexto) {
    if (!jsonTexto) return [];
    try {
        const obj = JSON.parse(jsonTexto);
        return Array.isArray(obj.pasos) ? obj.pasos : [];
    } catch (e) {
        return [];
    }
}

// Pinta los datos generales de la instancia arriba
function pintarCabecera() {
    document.getElementById("titulo-instancia").textContent =
        "#" + instancia.id + " - " + (instancia.titulo || instancia.flujoNombre);
    document.getElementById("meta-flujo").textContent = instancia.flujoNombre;
    document.getElementById("meta-proceso").textContent =
        instancia.procesoCodigo + " - " + instancia.procesoNombre;
    document.getElementById("meta-rol").textContent = instancia.procesoRolResponsable || "Fin del flujo";
    document.getElementById("meta-creador").textContent =
        instancia.creadoPorNombre + " (" + instancia.creadoPorUsername + ")";

    const badgeEstado = document.getElementById("meta-estado");
    badgeEstado.textContent = instancia.resultadoFinal
        ? (instancia.estado + " - " + instancia.resultadoFinal)
        : instancia.estado;
    badgeEstado.className = "badge badge-" + instancia.estado;
}

// Pinta todos los datos ingresados hasta ahora en una tabla simple clave -> valor
function pintarDatosAcumulados() {
    const tbody = document.getElementById("tbody-datos");
    const entradas = Object.entries(datosEnMemoria);
    if (entradas.length === 0) {
        tbody.innerHTML = `<tr><td colspan="2" class="texto-suave">Todavia no se han registrado datos en esta instancia.</td></tr>`;
        return;
    }

    tbody.innerHTML = entradas.map(([clave, valor]) => {
        const texto = Array.isArray(valor) ? valor.join(", ") : String(valor);
        return `<tr><th>${escaparHtml(clave)}</th><td>${escaparHtml(texto)}</td></tr>`;
    }).join("");
}

// Muestra el formulario solo si el usuario logueado puede actuar en la etapa actual
function pintarAreaAccion() {
    const cajaAccion = document.getElementById("caja-accion");
    const avisoEspera = document.getElementById("aviso-espera");

    if (!instancia.puedeActuar) {
        cajaAccion.style.display = "none";
        avisoEspera.style.display = "block";
        avisoEspera.textContent = instancia.estado === "FINALIZADO"
            ? "Esta instancia ya finalizo con resultado: " + (instancia.resultadoFinal || "FINALIZADO")
            : "Esta solicitud esta en espera de " + (instancia.procesoRolResponsable || "otro rol") + ".";
        return;
    }

    cajaAccion.style.display = "block";
    avisoEspera.style.display = "none";
    document.getElementById("input-titulo-instancia").value = instancia.titulo || "";
    pintarPasoActual();
}

// Dibuja la barra de pasos, los campos del paso actual, la condicion manual (si existe) y los botones
function pintarPasoActual() {
    const barraPasos = document.getElementById("barra-pasos");
    const contenedorCampos = document.getElementById("campos-paso");
    const cajaCondicion = document.getElementById("caja-condicion");

    const totalPasos = pasosFormulario.length;
    const esUltimoPaso = (totalPasos === 0) || (pasoActual >= totalPasos);

    // Barra visual de pasos cuando el formulario es multipaso (ej. P1 con 3 pasos)
    if (totalPasos > 1) {
        barraPasos.style.display = "flex";
        barraPasos.innerHTML = pasosFormulario.map((p, idx) => {
            const num = idx + 1;
            const clase = (num === pasoActual) ? "paso-item activo" : "paso-item";
            return `<div class="${clase}">Paso ${num}: ${escaparHtml(p.titulo || "")}</div>`;
        }).join("");
    } else {
        barraPasos.style.display = "none";
    }

    // Campos del paso actual
    if (totalPasos === 0) {
        const obs = datosEnMemoria.observaciones || "";
        contenedorCampos.innerHTML = `
            <div class="campo">
                <label for="campo-observaciones">Observaciones del paso</label>
                <textarea id="campo-observaciones" data-campo="observaciones">${escaparHtml(obs)}</textarea>
            </div>`;
    } else {
        const paso = pasosFormulario[pasoActual - 1];
        const campos = paso.campos || [];
        contenedorCampos.innerHTML = `<h3>${escaparHtml(paso.titulo || ("Paso " + pasoActual))}</h3>`
            + campos.map(renderizarCampo).join("");
    }

    // Si es el ultimo paso y el proceso actual tiene una condicion MANUAL (ej. C1 o C3), pintamos sus opciones
    if (esUltimoPaso && instancia.condicionActiva) {
        cajaCondicion.style.display = "block";
        document.getElementById("pregunta-condicion").textContent =
            instancia.condicionActiva.codigo + " - " + instancia.condicionActiva.pregunta;

        const contOpciones = document.getElementById("opciones-condicion");
        contOpciones.innerHTML = instancia.condicionActiva.opciones.map(op => `
            <label class="opcion-radio">
                <input type="radio" name="decision" value="${escaparHtml(op.valor)}"
                       data-requiere-comentario="${op.requiereComentario}">
                ${escaparHtml(op.etiqueta)}
                ${op.requiereComentario ? '<span class="texto-suave"> (requiere comentario)</span>' : ''}
            </label>
        `).join("");
    } else {
        cajaCondicion.style.display = "none";
    }

    // Botones Atras / Siguiente / Confirmar
    document.getElementById("btn-atras").style.display = (totalPasos > 1 && pasoActual > 1) ? "inline-block" : "none";
    document.getElementById("btn-siguiente").style.display = (totalPasos > 1 && !esUltimoPaso) ? "inline-block" : "none";
    const btnCompletar = document.getElementById("btn-completar");
    btnCompletar.style.display = esUltimoPaso ? "inline-block" : "none";
    btnCompletar.textContent = instancia.procesoEtiquetaAccion || "Confirmar y avanzar";
}

// Genera el HTML de un campo segun su tipo definido en el JSON del proceso
function renderizarCampo(c) {
    const val = datosEnMemoria[c.nombre];
    const reqAttr = c.requerido ? "required" : "";
    const asterisco = c.requerido ? " *" : "";

    if (c.tipo === "textarea") {
        return `
            <div class="campo">
                <label>${escaparHtml(c.etiqueta)}${asterisco}</label>
                <textarea data-campo="${escaparHtml(c.nombre)}" data-tipo="textarea" ${reqAttr}>${escaparHtml(val || "")}</textarea>
            </div>`;
    }

    if (c.tipo === "select") {
        const opcionesHtml = (c.opciones || []).map(op => {
            const sel = (String(val) === String(op)) ? "selected" : "";
            return `<option value="${escaparHtml(op)}" ${sel}>${escaparHtml(op)}</option>`;
        }).join("");
        return `
            <div class="campo">
                <label>${escaparHtml(c.etiqueta)}${asterisco}</label>
                <select data-campo="${escaparHtml(c.nombre)}" data-tipo="select" ${reqAttr}>
                    <option value="">-- Selecciona --</option>
                    ${opcionesHtml}
                </select>
            </div>`;
    }

    if (c.tipo === "boolean") {
        const strVal = (val === true || val === "true") ? "true" : (val === false || val === "false" ? "false" : "");
        return `
            <div class="campo">
                <label>${escaparHtml(c.etiqueta)}${asterisco}</label>
                <select data-campo="${escaparHtml(c.nombre)}" data-tipo="boolean" ${reqAttr}>
                    <option value="">-- Selecciona --</option>
                    <option value="true" ${strVal === "true" ? "selected" : ""}>Si</option>
                    <option value="false" ${strVal === "false" ? "selected" : ""}>No</option>
                </select>
            </div>`;
    }

    if (c.tipo === "multiselect") {
        const seleccionados = Array.isArray(val) ? val : [];
        const checks = (c.opciones || []).map(op => {
            const checked = seleccionados.includes(op) ? "checked" : "";
            return `
                <label style="font-weight: normal; margin-right: 12px; display: inline-block;">
                    <input type="checkbox" data-multiselect="${escaparHtml(c.nombre)}" value="${escaparHtml(op)}" ${checked}>
                    ${escaparHtml(op)}
                </label>`;
        }).join("");
        return `
            <div class="campo">
                <label>${escaparHtml(c.etiqueta)}${asterisco}</label>
                <div>${checks}</div>
            </div>`;
    }

    // Tipos input estandar: text, number, date, datetime-local
    const minAttr = (c.min !== undefined) ? `min="${c.min}"` : "";
    const maxAttr = (c.max !== undefined) ? `max="${c.max}"` : "";
    return `
        <div class="campo">
            <label>${escaparHtml(c.etiqueta)}${asterisco}</label>
            <input type="${escaparHtml(c.tipo || "text")}" data-campo="${escaparHtml(c.nombre)}"
                   data-tipo="${escaparHtml(c.tipo || "text")}" value="${escaparHtml(val ?? "")}"
                   ${minAttr} ${maxAttr} ${reqAttr}>
        </div>`;
}

// Recoge los valores ingresados en el paso visible y los guarda en datosEnMemoria
function leerCamposVisibles(validarRequeridos) {
    const contenedor = document.getElementById("campos-paso");
    const cambios = {};

    const inputs = contenedor.querySelectorAll("[data-campo]");
    for (const el of inputs) {
        const nombre = el.dataset.campo;
        const tipo = el.dataset.tipo;
        const raw = el.value.trim();

        if (validarRequeridos && el.required && raw === "") {
            throw new Error("Completa el campo obligatorio: " + nombre);
        }

        if (raw === "") {
            continue;
        }
        if (tipo === "boolean") {
            cambios[nombre] = (raw === "true");
        } else if (tipo === "number") {
            cambios[nombre] = Number(raw);
        } else {
            cambios[nombre] = raw;
        }
    }

    // Recoge grupos multiselect (checkboxes)
    const grupos = new Set();
    contenedor.querySelectorAll("[data-multiselect]").forEach(cb => grupos.add(cb.dataset.multiselect));
    for (const nombre of grupos) {
        const marcados = [];
        contenedor.querySelectorAll(`[data-multiselect="${nombre}"]:checked`).forEach(cb => marcados.push(cb.value));
        cambios[nombre] = marcados;
    }

    datosEnMemoria = { ...datosEnMemoria, ...cambios };
    return cambios;
}

// Persiste el borrador en PostgreSQL al pulsar Atras, Siguiente o Guardar borrador
async function guardarYCambiarPaso(nuevoPaso, validar) {
    ocultarAlerta("alerta-tarea");
    try {
        leerCamposVisibles(validar);
        const titulo = document.getElementById("input-titulo-instancia").value.trim();
        instancia = await apiJson("/api/workflow/instancias/" + instanciaId + "/borrador", {
            method: "PUT",
            body: JSON.stringify({
                titulo: titulo || instancia.titulo,
                datos: datosEnMemoria,
                pasoFormulario: nuevoPaso
            })
        });
        datosEnMemoria = { ...(instancia.datos || {}) };
        pasoActual = nuevoPaso;
        pintarCabecera();
        pintarDatosAcumulados();
        pintarPasoActual();
        mostrarAlerta("alerta-tarea", "ok", "Borrador guardado en el paso " + pasoActual + ".");
    } catch (err) {
        mostrarAlerta("alerta-tarea", "error", err.message);
    }
}

// Completa la tarea actual y dispara el motor de workflow en el backend
async function completarTareaActual() {
    ocultarAlerta("alerta-tarea");
    try {
        const datosPaso = leerCamposVisibles(true);
        const titulo = document.getElementById("input-titulo-instancia").value.trim();

        // Si el titulo cambio, lo guardamos rapido en el borrador antes de completar
        if (titulo && titulo !== instancia.titulo) {
            instancia = await apiJson("/api/workflow/instancias/" + instanciaId + "/borrador", {
                method: "PUT",
                body: JSON.stringify({ titulo: titulo, datos: datosEnMemoria, pasoFormulario: pasoActual })
            });
        }

        let decision = null;
        let comentario = null;
        if (instancia.condicionActiva) {
            const radio = document.querySelector('input[name="decision"]:checked');
            if (!radio) {
                throw new Error("Debes elegir una opcion para: " + instancia.condicionActiva.pregunta);
            }
            decision = radio.value;
            comentario = document.getElementById("input-comentario").value.trim();
            if (radio.dataset.requiereComentario === "true" && !comentario) {
                throw new Error("Esta opcion requiere escribir un comentario obligatorio.");
            }
        }

        const actualizada = await apiJson("/api/workflow/instancias/" + instanciaId + "/completar", {
            method: "POST",
            body: JSON.stringify({
                datosPaso: { ...datosEnMemoria, ...datosPaso },
                decision: decision,
                comentario: comentario || null
            })
        });

        instancia = actualizada;
        datosEnMemoria = { ...(instancia.datos || {}) };
        pintarCabecera();
        pintarDatosAcumulados();
        pintarAreaAccion();
        cargarHistorial();
        mostrarAlerta("alerta-tarea", "ok",
            "Tarea completada. Estado actual: " + instancia.procesoCodigo + " - " + instancia.procesoNombre);
    } catch (err) {
        mostrarAlerta("alerta-tarea", "error", err.message);
    }
}

// Carga la tabla de bitacora inmutable de esta instancia
async function cargarHistorial() {
    const tbody = document.getElementById("tbody-logs");
    try {
        const logs = await apiJson("/api/workflow/instancias/" + instanciaId + "/logs");
        if (!logs || logs.length === 0) {
            tbody.innerHTML = `<tr><td colspan="6" class="texto-suave">Sin movimientos registrados.</td></tr>`;
            return;
        }
        tbody.innerHTML = logs.map(l => `
            <tr>
                <td>${formatearFecha(l.fecha)}</td>
                <td>${escaparHtml(l.usuarioNombre)} (${escaparHtml(l.rolUsuario)})</td>
                <td><strong>${escaparHtml(l.accion)}</strong></td>
                <td>${escaparHtml(l.procesoOrigenNombre || "-")} &rarr; ${escaparHtml(l.procesoDestinoNombre || "-")}</td>
                <td>${escaparHtml(l.decision || "-")}</td>
                <td>${escaparHtml(l.comentario || "-")}</td>
            </tr>
        `).join("");
    } catch (err) {
        tbody.innerHTML = `<tr><td colspan="6" class="texto-suave">${escaparHtml(err.message)}</td></tr>`;
    }
}

// Eventos de botones y WebSocket
document.addEventListener("DOMContentLoaded", function () {
    document.getElementById("btn-atras").addEventListener("click", () => guardarYCambiarPaso(pasoActual - 1, false));
    document.getElementById("btn-siguiente").addEventListener("click", () => guardarYCambiarPaso(pasoActual + 1, true));
    document.getElementById("btn-guardar-borrador").addEventListener("click", () => guardarYCambiarPaso(pasoActual, false));
    document.getElementById("btn-completar").addEventListener("click", completarTareaActual);

    cargarDetalle();

    // Si otro usuario mueve esta misma instancia, refresca la vista en vivo
    conectarBandejaWs(rolActual, function (evento) {
        if (evento.instanciaId === instanciaId) {
            cargarDetalle();
        }
    });
});
