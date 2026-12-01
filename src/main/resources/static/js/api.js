// Helper simple para llamar a los endpoints /api/** con fetch() y manejar errores JSON
async function apiJson(url, opciones = {}) {
    const config = {
        headers: { "Content-Type": "application/json" },
        ...opciones
    };
    const resp = await fetch(url, config);

    // 204 No Content no trae cuerpo JSON
    if (resp.status === 204) {
        return null;
    }

    const texto = await resp.text();
    let data = null;
    if (texto) {
        try {
            data = JSON.parse(texto);
        } catch (e) {
            data = { error: texto };
        }
    }

    if (!resp.ok) {
        const msg = (data && data.error) ? data.error : ("Error HTTP " + resp.status);
        throw new Error(msg);
    }
    return data;
}

// Muestra un aviso sencillo y hace scroll suave si quedo fuera de la pantalla
function mostrarAlerta(idElemento, tipo, mensaje) {
    const el = document.getElementById(idElemento);
    if (!el) return;
    el.className = "alerta visible alerta-" + tipo;
    el.textContent = mensaje;
    el.scrollIntoView({ behavior: "smooth", block: "nearest" });
}

// Oculta una alerta
function ocultarAlerta(idElemento) {
    const el = document.getElementById(idElemento);
    if (!el) return;
    el.className = "alerta";
    el.textContent = "";
}

// Escapa caracteres HTML para insertar texto seguro dentro de tablas
function escaparHtml(valor) {
    if (valor === null || valor === undefined) return "";
    return String(valor)
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll('"', "&quot;");
}

// Da formato legible a fechas ISO que devuelve el backend
function formatearFecha(iso) {
    if (!iso) return "-";
    const d = new Date(iso);
    return Number.isNaN(d.getTime()) ? iso : d.toLocaleString();
}
