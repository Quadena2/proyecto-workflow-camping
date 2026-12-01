package com.camp_colibri.campamento.service;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.camp_colibri.campamento.dto.request.CompletarTareaRequest;
import com.camp_colibri.campamento.dto.request.GuardarBorradorInstanciaRequest;
import com.camp_colibri.campamento.dto.request.IniciarInstanciaRequest;
import com.camp_colibri.campamento.dto.response.CondicionResponse;
import com.camp_colibri.campamento.dto.response.FlujoResponse;
import com.camp_colibri.campamento.dto.response.InstanciaResponse;
import com.camp_colibri.campamento.dto.response.LogAuditoriaResponse;
import com.camp_colibri.campamento.exception.RecursoNoEncontradoException;
import com.camp_colibri.campamento.exception.ReglaNegocioException;
import com.camp_colibri.campamento.model.Condicion;
import com.camp_colibri.campamento.model.CondicionOpcion;
import com.camp_colibri.campamento.model.Flujo;
import com.camp_colibri.campamento.model.Instancia;
import com.camp_colibri.campamento.model.Proceso;
import com.camp_colibri.campamento.model.Usuario;
import com.camp_colibri.campamento.model.enums.EstadoFlujo;
import com.camp_colibri.campamento.model.enums.EstadoInstancia;
import com.camp_colibri.campamento.model.enums.Rol;
import com.camp_colibri.campamento.model.enums.TipoEvaluacion;
import com.camp_colibri.campamento.model.enums.TipoProceso;
import com.camp_colibri.campamento.repository.CondicionRepository;
import com.camp_colibri.campamento.repository.FlujoRepository;
import com.camp_colibri.campamento.repository.InstanciaRepository;
import com.camp_colibri.campamento.repository.ProcesoRepository;
import com.camp_colibri.campamento.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
public class WorkflowEngineService {

    private final InstanciaRepository instanciaRepository;
    private final FlujoRepository flujoRepository;
    private final ProcesoRepository procesoRepository;
    private final CondicionRepository condicionRepository;
    private final UsuarioRepository usuarioRepository;
    private final LogAuditoriaService logAuditoriaService;
    private final NotificacionWsService notificacionWsService;
    private final ObjectMapper objectMapper;

    // Lista flujos activos cuyo proceso inicial corresponde al rol del usuario logueado
    public List<FlujoResponse> listarFlujosDisponibles(String username) {
        Usuario usuario = buscarUsuario(username);
        return flujoRepository.findAll().stream()
                .filter(f -> f.getEstado() == EstadoFlujo.ACTIVO)
                .filter(f -> {
                    Optional<Proceso> inicial = procesoRepository.findInicialByFlujoId(f.getId());
                    if (inicial.isEmpty()) {
                        return false;
                    }
                    return usuario.getRol() == Rol.ADMIN
                            || inicial.get().getRolResponsable() == usuario.getRol();
                })
                .map(f -> FlujoResponse.from(f, flujoRepository.tieneInstanciasEnCurso(f.getId())))
                .toList();
    }

    // Devuelve la bandeja aplicando la regla de visibilidad por rol
    public List<InstanciaResponse> obtenerMiBandeja(String username) {
        Usuario usuario = buscarUsuario(username);
        List<Instancia> instancias;

        if (usuario.getRol() == Rol.CAMPISTA) {
            // CAMPISTA solo ve sus propias instancias (borradores y en curso)
            instancias = instanciaRepository.findBandejaCampista(usuario.getId());
        } else if (usuario.getRol() == Rol.ADMIN) {
            // ADMIN ve todas las instancias en curso
            instancias = instanciaRepository.findByEstado(EstadoInstancia.EN_CURSO);
        } else {
            // RECEPCION, ALMACEN y GUARDAPARQUE ven su bandeja compartida por rol
            instancias = instanciaRepository.findBandejaPorRol(usuario.getRol());
        }

        return instancias.stream()
                .map(i -> construirRespuesta(i, usuario))
                .toList();
    }

    // Devuelve las instancias finalizadas del usuario (util para historial del CAMPISTA)
    public List<InstanciaResponse> obtenerMisFinalizadas(String username) {
        Usuario usuario = buscarUsuario(username);
        return instanciaRepository.findFinalizadasPorUsuario(usuario.getId()).stream()
                .map(i -> construirRespuesta(i, usuario))
                .toList();
    }

    // Monitoreo Admin: lista instancias por estado (EN_CURSO, FINALIZADO o todas si estado es null)
    public List<InstanciaResponse> listarInstanciasAdmin(EstadoInstancia estado, String usernameAdmin) {
        Usuario admin = buscarUsuario(usernameAdmin);
        List<Instancia> lista = (estado == null)
                ? instanciaRepository.findAll()
                : instanciaRepository.findByEstado(estado);
        return lista.stream()
                .map(i -> construirRespuesta(i, admin))
                .toList();
    }

    // Obtiene el detalle de una instancia validando permisos de visibilidad
    public InstanciaResponse obtenerDetalle(Long instanciaId, String username) {
        Usuario usuario = buscarUsuario(username);
        Instancia instancia = buscarInstancia(instanciaId);
        validarVisibilidad(instancia, usuario);
        return construirRespuesta(instancia, usuario);
    }

    // Obtiene la bitacora de una instancia validando visibilidad
    public List<LogAuditoriaResponse> obtenerLogsInstancia(Long instanciaId, String username) {
        Usuario usuario = buscarUsuario(username);
        Instancia instancia = buscarInstancia(instanciaId);
        validarVisibilidad(instancia, usuario);
        return logAuditoriaService.listarPorInstancia(instanciaId);
    }

    // Crea una instancia en estado BORRADOR en el proceso inicial del flujo
    @Transactional
    public InstanciaResponse iniciarBorrador(IniciarInstanciaRequest req, String username) {
        Usuario usuario = buscarUsuario(username);
        Flujo flujo = flujoRepository.findById(req.flujoId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Flujo no encontrado con id: " + req.flujoId()));

        if (flujo.getEstado() != EstadoFlujo.ACTIVO) {
            throw new ReglaNegocioException("Solo se pueden iniciar instancias de flujos en estado ACTIVO");
        }

        Proceso procesoInicial = procesoRepository.findInicialByFlujoId(flujo.getId())
                .orElseThrow(() -> new ReglaNegocioException("El flujo no tiene un proceso inicial configurado"));

        if (usuario.getRol() != procesoInicial.getRolResponsable() && usuario.getRol() != Rol.ADMIN) {
            throw new ReglaNegocioException("Tu rol no esta autorizado para iniciar este flujo");
        }

        String titulo = (req.titulo() == null || req.titulo().isBlank())
                ? flujo.getNombre() + " - " + usuario.getNombreCompleto()
                : req.titulo().trim();
        int pasoInicial = (req.pasoFormulario() != null) ? req.pasoFormulario() : 1;
        Map<String, Object> datosIniciales = (req.datos() != null) ? new LinkedHashMap<>(req.datos()) : new LinkedHashMap<>();
        String datosJson = serializarDatos(datosIniciales);

        Instancia nueva = Instancia.builder()
                .flujoId(flujo.getId())
                .procesoActualId(procesoInicial.getId())
                .titulo(titulo)
                .estado(EstadoInstancia.BORRADOR)
                .datos(datosJson)
                .pasoFormulario(pasoInicial)
                .creadoPorUsuarioId(usuario.getId())
                .build();

        Long instanciaId = instanciaRepository.save(nueva);

        logAuditoriaService.registrarTransicion(
                instanciaId, usuario, "BORRADOR_CREADO",
                null, procesoInicial, "Borrador iniciado", null, datosJson);

        Instancia creada = buscarInstancia(instanciaId);
        return construirRespuesta(creada, usuario);
    }

    // Guarda el avance al pulsar Atras/Siguiente fusionando datos para no perder nada
    @Transactional
    public InstanciaResponse guardarAvanceBorrador(
            Long instanciaId,
            GuardarBorradorInstanciaRequest req,
            String username) {

        Usuario usuario = buscarUsuario(username);
        Instancia instancia = buscarInstancia(instanciaId);

        if (instancia.getEstado() != EstadoInstancia.BORRADOR && instancia.getEstado() != EstadoInstancia.EN_CURSO) {
            throw new ReglaNegocioException("No se puede guardar borrador en una instancia finalizada o cancelada");
        }
        if (!puedeUsuarioActuar(instancia, usuario)) {
            throw new ReglaNegocioException("No tienes permiso para editar esta instancia en su etapa actual");
        }

        // Fusiona los campos enviados con los ya existentes para conservar todos los pasos
        Map<String, Object> datosCombinados = parsearDatos(instancia.getDatos());
        if (req.datos() != null) {
            datosCombinados.putAll(req.datos());
        }

        String nuevoTitulo = (req.titulo() != null && !req.titulo().isBlank())
                ? req.titulo().trim()
                : instancia.getTitulo();
        String datosJson = serializarDatos(datosCombinados);

        boolean actualizado = instanciaRepository.actualizarBorrador(
                instancia.getId(), nuevoTitulo, datosJson, req.pasoFormulario(), instancia.getVersion());

        if (!actualizado) {
            throw new ReglaNegocioException("La instancia fue modificada por otro usuario; recarga e intenta nuevamente");
        }

        return construirRespuesta(buscarInstancia(instanciaId), usuario);
    }

    // Motor generico: evalua procesos/condiciones de BD, avanza la instancia, audita y notifica por WebSocket
    @Transactional
    public InstanciaResponse completarTarea(Long instanciaId, CompletarTareaRequest req, String username) {
        Usuario usuario = buscarUsuario(username);
        Instancia instancia = buscarInstancia(instanciaId);

        if (instancia.getEstado() != EstadoInstancia.BORRADOR && instancia.getEstado() != EstadoInstancia.EN_CURSO) {
            throw new ReglaNegocioException("La instancia ya se encuentra en estado " + instancia.getEstado());
        }

        Proceso procesoOrigen = procesoRepository.findById(instancia.getProcesoActualId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Proceso actual no encontrado"));

        if (procesoOrigen.getTipo() == TipoProceso.FIN) {
            throw new ReglaNegocioException("La instancia ya se encuentra en un nodo final");
        }
        if (!puedeUsuarioActuar(instancia, usuario)) {
            throw new ReglaNegocioException("No tienes permiso para completar la tarea actual (" + procesoOrigen.getCodigo() + ")");
        }

        // Fusiona los datos capturados en este paso dentro del JSONB acumulado de la instancia
        Map<String, Object> datosAcumulados = parsearDatos(instancia.getDatos());
        String datosPasoJson = null;
        if (req != null && req.datosPaso() != null && !req.datosPaso().isEmpty()) {
            datosAcumulados.putAll(req.datosPaso());
            datosPasoJson = serializarDatos(req.datosPaso());
        }
        String datosFinalesJson = serializarDatos(datosAcumulados);

        String decisionUsuario = (req != null) ? req.decision() : null;
        String comentarioUsuario = (req != null) ? req.comentario() : null;

        // Resuelve la ruta leyendo dinamicamente las tablas procesos y condiciones
        ResultadoEvaluacion ruta = resolverSiguienteProceso(
                procesoOrigen, datosAcumulados, decisionUsuario, comentarioUsuario, instancia.getEstado());

        Proceso procesoDestino = ruta.procesoDestino();
        boolean esFin = procesoDestino.getTipo() == TipoProceso.FIN;
        EstadoInstancia nuevoEstado = esFin ? EstadoInstancia.FINALIZADO : EstadoInstancia.EN_CURSO;
        String resultadoFinal = esFin ? procesoDestino.getResultadoFinal() : null;
        OffsetDateTime ahora = OffsetDateTime.now();
        OffsetDateTime iniciadoEn = (instancia.getEstado() == EstadoInstancia.BORRADOR) ? ahora : instancia.getIniciadoEn();
        OffsetDateTime finalizadoEn = esFin ? ahora : null;

        // Determina la accion de auditoria segun el tipo de salto
        String accionLog;
        if (esFin) {
            accionLog = "FINALIZACION";
        } else if (instancia.getEstado() == EstadoInstancia.BORRADOR) {
            accionLog = "INICIO";
        } else if (procesoDestino.getOrden() < procesoOrigen.getOrden()) {
            accionLog = "DEVOLUCION";
        } else {
            accionLog = "TRANSICION";
        }

        // Actualiza la instancia con bloqueo optimista (version)
        boolean actualizado = instanciaRepository.avanzarProceso(
                instancia.getId(),
                procesoDestino.getId(),
                nuevoEstado,
                resultadoFinal,
                datosFinalesJson,
                1,
                iniciadoEn,
                finalizadoEn,
                instancia.getVersion());

        if (!actualizado) {
            throw new ReglaNegocioException("Conflicto de concurrencia: otro usuario ya completo esta tarea");
        }

        // Inserta en la bitacora inmutable dentro de la misma transaccion @Transactional
        logAuditoriaService.registrarTransicion(
                instancia.getId(),
                usuario,
                accionLog,
                procesoOrigen,
                procesoDestino,
                ruta.resumenDecision(),
                comentarioUsuario,
                datosPasoJson);

        Instancia instanciaActualizada = buscarInstancia(instancia.getId());
        InstanciaResponse respuesta = construirRespuesta(instanciaActualizada, usuario);

        // Envia notificaciones WebSocket (se ejecutan justo despues del COMMIT)
        String mensajeWs = procesoOrigen.getCodigo() + " -> " + procesoDestino.getCodigo()
                + " (" + ruta.resumenDecision() + ")";
        notificacionWsService.notificarTransicion(
                procesoOrigen.getRolResponsable(),
                procesoDestino.getRolResponsable(),
                respuesta,
                mensajeWs);

        return respuesta;
    }

    // Evalua transicion directa o cadena de condiciones (MANUAL y AUTOMATICA) sin hardcodear rutas
    private ResultadoEvaluacion resolverSiguienteProceso(
            Proceso procesoOrigen,
            Map<String, Object> datosInstancia,
            String decisionUsuario,
            String comentarioUsuario,
            EstadoInstancia estadoAnterior) {

        Optional<Condicion> condicionInicial = condicionRepository.findActivaByProcesoOrigenId(procesoOrigen.getId());

        // Camino 1: transicion directa sin condicion (ej. P1->P2, P3->P4, P4->P5, P6->FIN)
        if (condicionInicial.isEmpty()) {
            if (procesoOrigen.getSiguienteProcesoId() == null) {
                throw new ReglaNegocioException(
                        "El proceso " + procesoOrigen.getCodigo() + " no tiene siguiente proceso ni condicion activa");
            }
            Proceso destino = procesoRepository.findById(procesoOrigen.getSiguienteProcesoId())
                    .orElseThrow(() -> new ReglaNegocioException("El siguiente proceso configurado no existe"));
            String resumen = (estadoAnterior == EstadoInstancia.BORRADOR)
                    ? "Solicitud confirmada"
                    : "Tarea completada";
            return new ResultadoEvaluacion(destino, resumen);
        }

        // Camino 2: evaluar condicion y seguir encadenamientos (ej. C1 manual -> C2 automatica -> P3 o P4)
        Condicion condicionActual = condicionInicial.get();
        Set<Long> condicionesVisitadas = new HashSet<>();
        List<String> historialDecisiones = new ArrayList<>();

        while (condicionActual != null) {
            if (!condicionesVisitadas.add(condicionActual.getId())) {
                throw new ReglaNegocioException("Se detecto un ciclo infinito en las condiciones del flujo");
            }

            String codigoCondicion = condicionActual.getCodigo();
            CondicionOpcion opcionElegida;

            if (condicionActual.getTipoEvaluacion() == TipoEvaluacion.MANUAL) {
                if (decisionUsuario == null || decisionUsuario.isBlank()) {
                    throw new ReglaNegocioException(
                            "Debes seleccionar una decision para: " + condicionActual.getPregunta());
                }
                opcionElegida = buscarOpcionPorValor(condicionActual.getId(), decisionUsuario.trim())
                        .orElseThrow(() -> new ReglaNegocioException(
                                "Decision no valida '" + decisionUsuario + "' para " + codigoCondicion));

                if (opcionElegida.isRequiereComentario()
                        && (comentarioUsuario == null || comentarioUsuario.isBlank())) {
                    throw new ReglaNegocioException(
                            "La decision '" + opcionElegida.getEtiqueta() + "' requiere un comentario obligatorio");
                }
                historialDecisiones.add(codigoCondicion + ": " + opcionElegida.getEtiqueta());
            } else {
                // Condicion AUTOMATICA: lee el campo configurado desde instancias.datos
                String campo = condicionActual.getCampoEvaluado();
                Object valorRaw = datosInstancia.get(campo);
                if (valorRaw == null) {
                    throw new ReglaNegocioException(
                            "Falta el campo '" + campo + "' en los datos para evaluar " + codigoCondicion);
                }
                String valorTexto = String.valueOf(valorRaw).trim();
                opcionElegida = buscarOpcionPorValor(condicionActual.getId(), valorTexto)
                        .orElseThrow(() -> new ReglaNegocioException(
                                "No existe una rama en " + codigoCondicion
                                        + " para el valor " + campo + "=" + valorTexto));
                historialDecisiones.add(codigoCondicion
                        + " (" + campo + "=" + valorTexto + "): " + opcionElegida.getEtiqueta());
            }

            // Si la rama apunta a un proceso (TAREA o FIN), terminamos la evaluacion
            if (opcionElegida.getProcesoDestinoId() != null) {
                Proceso destino = procesoRepository.findById(opcionElegida.getProcesoDestinoId())
                        .orElseThrow(() -> new ReglaNegocioException("El proceso destino configurado no existe"));
                return new ResultadoEvaluacion(destino, String.join(" -> ", historialDecisiones));
            }

            // Si la rama apunta a otra condicion, continuamos el bucle evaluandola automaticamente
            if (opcionElegida.getCondicionDestinoId() != null) {
                condicionActual = condicionRepository.findById(opcionElegida.getCondicionDestinoId())
                        .orElseThrow(() -> new ReglaNegocioException("La condicion encadenada no existe"));
            } else {
                throw new ReglaNegocioException("La opcion seleccionada no tiene destino configurado");
            }
        }

        throw new ReglaNegocioException("No se pudo resolver el destino de la transicion");
    }

    // Busca una opcion por valor exacto y, si no coincide, compara ignorando mayusculas/minusculas
    private Optional<CondicionOpcion> buscarOpcionPorValor(Long condicionId, String valor) {
        Optional<CondicionOpcion> exacta = condicionRepository.findOpcionByCondicionIdAndValor(condicionId, valor);
        if (exacta.isPresent()) {
            return exacta;
        }
        return condicionRepository.findOpcionesByCondicionId(condicionId).stream()
                .filter(op -> op.getValor().equalsIgnoreCase(valor))
                .findFirst();
    }

    // Regla de visibilidad: CAMPISTA solo puede ver sus propias instancias
    private void validarVisibilidad(Instancia instancia, Usuario usuario) {
        if (usuario.getRol() == Rol.CAMPISTA
                && !instancia.getCreadoPorUsuarioId().equals(usuario.getId())) {
            throw new ReglaNegocioException("No tienes permiso para ver reservas de otros campistas");
        }
    }

    // Regla de accion: el usuario solo actua si el paso actual pertenece a su rol (y si es CAMPISTA, si es el dueno)
    private boolean puedeUsuarioActuar(Instancia instancia, Usuario usuario) {
        if (instancia.getEstado() == EstadoInstancia.FINALIZADO
                || instancia.getEstado() == EstadoInstancia.CANCELADO) {
            return false;
        }
        if (instancia.getProcesoTipo() == TipoProceso.FIN) {
            return false;
        }
        if (instancia.getEstado() == EstadoInstancia.BORRADOR) {
            return instancia.getCreadoPorUsuarioId().equals(usuario.getId());
        }
        if (instancia.getProcesoRolResponsable() == Rol.CAMPISTA) {
            return usuario.getRol() == Rol.CAMPISTA
                    && instancia.getCreadoPorUsuarioId().equals(usuario.getId());
        }
        return usuario.getRol() == instancia.getProcesoRolResponsable();
    }

    // Arma el DTO de respuesta con datos parseados y condicion manual activa si corresponde
    private InstanciaResponse construirRespuesta(Instancia instancia, Usuario usuario) {
        Map<String, Object> datosMap = parsearDatos(instancia.getDatos());
        boolean puedeActuar = puedeUsuarioActuar(instancia, usuario);
        CondicionResponse condicionManual = null;

        if (instancia.getEstado() == EstadoInstancia.EN_CURSO || instancia.getEstado() == EstadoInstancia.BORRADOR) {
            Optional<Condicion> cond = condicionRepository.findActivaByProcesoOrigenId(instancia.getProcesoActualId());
            if (cond.isPresent() && cond.get().getTipoEvaluacion() == TipoEvaluacion.MANUAL) {
                List<CondicionOpcion> opciones = condicionRepository.findOpcionesByCondicionId(cond.get().getId());
                condicionManual = CondicionResponse.from(cond.get(), opciones);
            }
        }

        return InstanciaResponse.from(instancia, datosMap, puedeActuar, condicionManual);
    }

    private Usuario buscarUsuario(String username) {
        return usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado: " + username));
    }

    private Instancia buscarInstancia(Long id) {
        return instanciaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Instancia no encontrada con id: " + id));
    }

    private Map<String, Object> parsearDatos(String json) {
        if (json == null || json.isBlank()) {
            return new LinkedHashMap<>();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<LinkedHashMap<String, Object>>() {});
        } catch (JacksonException ex) {
            throw new ReglaNegocioException("Error al leer los datos JSON de la instancia");
        }
    }

    private String serializarDatos(Map<String, Object> datos) {
        try {
            return objectMapper.writeValueAsString(datos != null ? datos : Map.of());
        } catch (JacksonException ex) {
            throw new ReglaNegocioException("Error al serializar los datos JSON de la instancia");
        }
    }

    // Estructura interna para devolver el proceso destino y el texto de decision evaluado
    private record ResultadoEvaluacion(Proceso procesoDestino, String resumenDecision) {
    }
}
