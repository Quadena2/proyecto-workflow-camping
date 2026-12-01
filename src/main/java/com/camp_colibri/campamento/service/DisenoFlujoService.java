package com.camp_colibri.campamento.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.camp_colibri.campamento.dto.request.CondicionOpcionRequest;
import com.camp_colibri.campamento.dto.request.CondicionRequest;
import com.camp_colibri.campamento.dto.request.FlujoRequest;
import com.camp_colibri.campamento.dto.request.ProcesoRequest;
import com.camp_colibri.campamento.dto.response.CondicionResponse;
import com.camp_colibri.campamento.dto.response.FlujoResponse;
import com.camp_colibri.campamento.dto.response.ProcesoResponse;
import com.camp_colibri.campamento.exception.RecursoNoEncontradoException;
import com.camp_colibri.campamento.exception.ReglaNegocioException;
import com.camp_colibri.campamento.model.Condicion;
import com.camp_colibri.campamento.model.CondicionOpcion;
import com.camp_colibri.campamento.model.Flujo;
import com.camp_colibri.campamento.model.Proceso;
import com.camp_colibri.campamento.model.Usuario;
import com.camp_colibri.campamento.model.enums.EstadoFlujo;
import com.camp_colibri.campamento.model.enums.TipoEvaluacion;
import com.camp_colibri.campamento.model.enums.TipoProceso;
import com.camp_colibri.campamento.repository.CondicionRepository;
import com.camp_colibri.campamento.repository.FlujoRepository;
import com.camp_colibri.campamento.repository.ProcesoRepository;
import com.camp_colibri.campamento.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DisenoFlujoService {

    private final FlujoRepository flujoRepository;
    private final ProcesoRepository procesoRepository;
    private final CondicionRepository condicionRepository;
    private final UsuarioRepository usuarioRepository;

    // Bloqueo 1: impide alterar la estructura de un flujo con instancias en curso
    private void verificarFlujoEditable(Long flujoId) {
        if (flujoRepository.tieneInstanciasEnCurso(flujoId)) {
            throw new ReglaNegocioException("El flujo tiene instancias en curso y su estructura esta bloqueada");
        }
    }

    // Bloqueo 2: impide editar o borrar un proceso vinculado a una condicion activa
    private void verificarProcesoNoCondicionado(Long procesoId) {
        if (condicionRepository.estaProcesoCondicionado(procesoId)) {
            throw new ReglaNegocioException("El proceso esta vinculado a una condicion activa y no puede modificarse ni eliminarse");
        }
    }

    // Busca un flujo por ID o lanza 404
    private Flujo buscarFlujo(Long flujoId) {
        return flujoRepository.findById(flujoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Flujo no encontrado con id: " + flujoId));
    }

    // Busca un proceso verificando que pertenezca al flujo indicado
    private Proceso buscarProcesoEnFlujo(Long flujoId, Long procesoId) {
        Proceso proceso = procesoRepository.findById(procesoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Proceso no encontrado con id: " + procesoId));
        if (!proceso.getFlujoId().equals(flujoId)) {
            throw new RecursoNoEncontradoException("El proceso " + procesoId + " no pertenece al flujo " + flujoId);
        }
        return proceso;
    }

    // Busca una condicion verificando que pertenezca al flujo indicado
    private Condicion buscarCondicionEnFlujo(Long flujoId, Long condicionId) {
        Condicion condicion = condicionRepository.findById(condicionId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Condicion no encontrada con id: " + condicionId));
        if (!condicion.getFlujoId().equals(flujoId)) {
            throw new RecursoNoEncontradoException("La condicion " + condicionId + " no pertenece al flujo " + flujoId);
        }
        return condicion;
    }

    // Listar todos los flujos
    public List<FlujoResponse> listarFlujos() {
        return flujoRepository.findAll().stream()
                .map(f -> FlujoResponse.from(f, flujoRepository.tieneInstanciasEnCurso(f.getId())))
                .toList();
    }

    // Obtener un flujo por ID
    public FlujoResponse obtenerFlujo(Long id) {
        Flujo f = buscarFlujo(id);
        return FlujoResponse.from(f, flujoRepository.tieneInstanciasEnCurso(f.getId()));
    }

    // Crear un flujo nuevo asociandolo al admin logueado
    @Transactional
    public FlujoResponse crearFlujo(FlujoRequest req, String usernameAdmin) {
        if (flujoRepository.existsByCodigo(req.codigo())) {
            throw new ReglaNegocioException("Ya existe un flujo con el codigo: " + req.codigo());
        }

        Usuario admin = usuarioRepository.findByUsername(usernameAdmin)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado: " + usernameAdmin));

        Flujo nuevo = Flujo.builder()
                .codigo(req.codigo())
                .nombre(req.nombre())
                .descripcion(req.descripcion())
                .estado(req.estado() != null ? req.estado() : EstadoFlujo.BORRADOR)
                .creadoPor(admin.getId())
                .build();

        Long idGenerado = flujoRepository.save(nuevo);
        return obtenerFlujo(idGenerado);
    }

    // Actualizar un flujo (bloqueado si tiene instancias en curso)
    @Transactional
    public FlujoResponse actualizarFlujo(Long id, FlujoRequest req) {
        Flujo actual = buscarFlujo(id);
        verificarFlujoEditable(id);

        if (!actual.getCodigo().equals(req.codigo()) && flujoRepository.existsByCodigo(req.codigo())) {
            throw new ReglaNegocioException("Ya existe un flujo con el codigo: " + req.codigo());
        }

        Flujo actualizado = Flujo.builder()
                .id(id)
                .codigo(req.codigo())
                .nombre(req.nombre())
                .descripcion(req.descripcion())
                .estado(req.estado() != null ? req.estado() : actual.getEstado())
                .build();

        flujoRepository.update(actualizado);
        return obtenerFlujo(id);
    }

    // Eliminar un flujo (bloqueado si tiene cualquier instancia registrada)
    @Transactional
    public void eliminarFlujo(Long id) {
        buscarFlujo(id);
        if (flujoRepository.tieneInstancias(id)) {
            throw new ReglaNegocioException("No se puede eliminar un flujo que ya tiene instancias registradas");
        }
        flujoRepository.deleteById(id);
    }

    // Listar los procesos de un flujo
    public List<ProcesoResponse> listarProcesos(Long flujoId) {
        buscarFlujo(flujoId);
        return procesoRepository.findByFlujoId(flujoId).stream()
                .map(p -> ProcesoResponse.from(p, condicionRepository.estaProcesoCondicionado(p.getId())))
                .toList();
    }

    // Obtener un proceso especifico de un flujo
    public ProcesoResponse obtenerProceso(Long flujoId, Long procesoId) {
        Proceso p = buscarProcesoEnFlujo(flujoId, procesoId);
        return ProcesoResponse.from(p, condicionRepository.estaProcesoCondicionado(p.getId()));
    }

    // Crear un proceso dentro de un flujo
    @Transactional
    public ProcesoResponse crearProceso(Long flujoId, ProcesoRequest req) {
        buscarFlujo(flujoId);
        verificarFlujoEditable(flujoId);

        if (procesoRepository.existsByFlujoIdAndCodigo(flujoId, req.codigo())) {
            throw new ReglaNegocioException("Ya existe un proceso con el codigo " + req.codigo() + " en este flujo");
        }

        validarReglasProceso(flujoId, null, req);

        Proceso nuevo = Proceso.builder()
                .flujoId(flujoId)
                .codigo(req.codigo())
                .nombre(req.nombre())
                .descripcion(req.descripcion())
                .tipo(req.tipo())
                .rolResponsable(req.rolResponsable())
                .orden(req.orden())
                .esInicial(req.esInicial())
                .siguienteProcesoId(req.siguienteProcesoId())
                .resultadoFinal(req.resultadoFinal())
                .etiquetaAccion(req.etiquetaAccion())
                .formulario(req.formulario())
                .activo(req.activo() == null || req.activo())
                .build();

        Long idGenerado = procesoRepository.save(nuevo);
        return obtenerProceso(flujoId, idGenerado);
    }

    // Actualizar un proceso (aplica bloqueo de flujo en curso y bloqueo por condicion)
    @Transactional
    public ProcesoResponse actualizarProceso(Long flujoId, Long procesoId, ProcesoRequest req) {
        Proceso actual = buscarProcesoEnFlujo(flujoId, procesoId);
        verificarFlujoEditable(flujoId);
        verificarProcesoNoCondicionado(procesoId);

        if (!actual.getCodigo().equals(req.codigo()) && procesoRepository.existsByFlujoIdAndCodigo(flujoId, req.codigo())) {
            throw new ReglaNegocioException("Ya existe un proceso con el codigo " + req.codigo() + " en este flujo");
        }

        validarReglasProceso(flujoId, procesoId, req);

        Proceso actualizado = Proceso.builder()
                .id(procesoId)
                .flujoId(flujoId)
                .codigo(req.codigo())
                .nombre(req.nombre())
                .descripcion(req.descripcion())
                .tipo(req.tipo())
                .rolResponsable(req.rolResponsable())
                .orden(req.orden())
                .esInicial(req.esInicial())
                .siguienteProcesoId(req.siguienteProcesoId())
                .resultadoFinal(req.resultadoFinal())
                .etiquetaAccion(req.etiquetaAccion())
                .formulario(req.formulario())
                .activo(req.activo() != null ? req.activo() : actual.isActivo())
                .build();

        procesoRepository.update(actualizado);
        return obtenerProceso(flujoId, procesoId);
    }

    // Eliminar un proceso verificando todos los bloqueos de integridad
    @Transactional
    public void eliminarProceso(Long flujoId, Long procesoId) {
        buscarProcesoEnFlujo(flujoId, procesoId);
        verificarFlujoEditable(flujoId);
        verificarProcesoNoCondicionado(procesoId);

        if (procesoRepository.esSiguienteDeOtroProceso(procesoId)) {
            throw new ReglaNegocioException("Otro proceso apunta a este como siguiente proceso; desconectalo primero");
        }
        if (procesoRepository.tieneInstanciasEnEsteProceso(procesoId)) {
            throw new ReglaNegocioException("No se puede eliminar un proceso con instancias asociadas");
        }

        procesoRepository.deleteById(procesoId);
    }

    // Valida las reglas de negocio de TAREA vs FIN, inicial unico y siguiente proceso
    private void validarReglasProceso(Long flujoId, Long procesoIdActual, ProcesoRequest req) {
        if (req.tipo() == TipoProceso.TAREA) {
            if (req.rolResponsable() == null) {
                throw new ReglaNegocioException("Un proceso de tipo TAREA debe tener un rol responsable");
            }
            if (req.resultadoFinal() != null && !req.resultadoFinal().isBlank()) {
                throw new ReglaNegocioException("Un proceso de tipo TAREA no debe tener resultado final");
            }
        } else {
            if (req.resultadoFinal() == null || req.resultadoFinal().isBlank()) {
                throw new ReglaNegocioException("Un proceso de tipo FIN debe indicar un resultado final");
            }
            if (req.rolResponsable() != null) {
                throw new ReglaNegocioException("Un proceso de tipo FIN no lleva rol responsable");
            }
            if (req.siguienteProcesoId() != null) {
                throw new ReglaNegocioException("Un proceso de tipo FIN no puede tener siguiente proceso");
            }
            if (req.esInicial()) {
                throw new ReglaNegocioException("Un proceso de tipo FIN no puede ser el proceso inicial");
            }
        }

        if (req.esInicial()) {
            boolean yaHayInicial = (procesoIdActual == null)
                    ? procesoRepository.existsInicialByFlujoId(flujoId)
                    : procesoRepository.existsInicialByFlujoIdAndIdNot(flujoId, procesoIdActual);
            if (yaHayInicial) {
                throw new ReglaNegocioException("El flujo ya tiene otro proceso marcado como inicial");
            }
        }

        if (req.siguienteProcesoId() != null) {
            if (procesoIdActual != null && procesoIdActual.equals(req.siguienteProcesoId())) {
                throw new ReglaNegocioException("Un proceso no puede apuntarse a si mismo");
            }
            buscarProcesoEnFlujo(flujoId, req.siguienteProcesoId());
        }
    }

    // Listar condiciones de un flujo con sus opciones
    public List<CondicionResponse> listarCondiciones(Long flujoId) {
        buscarFlujo(flujoId);
        return condicionRepository.findByFlujoId(flujoId).stream()
                .map(c -> CondicionResponse.from(c, condicionRepository.findOpcionesByCondicionId(c.getId())))
                .toList();
    }

    // Obtener una condicion con sus opciones
    public CondicionResponse obtenerCondicion(Long flujoId, Long condicionId) {
        Condicion c = buscarCondicionEnFlujo(flujoId, condicionId);
        return CondicionResponse.from(c, condicionRepository.findOpcionesByCondicionId(c.getId()));
    }

    // Crear una condicion junto con todas sus ramas en una sola transaccion
    @Transactional
    public CondicionResponse crearCondicion(Long flujoId, CondicionRequest req) {
        buscarFlujo(flujoId);
        verificarFlujoEditable(flujoId);

        if (condicionRepository.existsByFlujoIdAndCodigo(flujoId, req.codigo())) {
            throw new ReglaNegocioException("Ya existe una condicion con el codigo " + req.codigo() + " en este flujo");
        }

        boolean activa = req.activa() == null || req.activa();
        validarCondicionYOpciones(flujoId, null, req, activa);

        Condicion nueva = Condicion.builder()
                .flujoId(flujoId)
                .codigo(req.codigo())
                .pregunta(req.pregunta())
                .tipoEvaluacion(req.tipoEvaluacion())
                .campoEvaluado(req.campoEvaluado())
                .procesoOrigenId(req.procesoOrigenId())
                .activa(activa)
                .build();

        Long condicionId = condicionRepository.save(nueva);
        guardarOpciones(condicionId, req.opciones());
        return obtenerCondicion(flujoId, condicionId);
    }

    // Actualizar una condicion y reemplazar sus ramas en una sola transaccion
    @Transactional
    public CondicionResponse actualizarCondicion(Long flujoId, Long condicionId, CondicionRequest req) {
        Condicion actual = buscarCondicionEnFlujo(flujoId, condicionId);
        verificarFlujoEditable(flujoId);

        if (!actual.getCodigo().equals(req.codigo()) && condicionRepository.existsByFlujoIdAndCodigo(flujoId, req.codigo())) {
            throw new ReglaNegocioException("Ya existe una condicion con el codigo " + req.codigo() + " en este flujo");
        }

        boolean activa = req.activa() != null ? req.activa() : actual.isActiva();
        validarCondicionYOpciones(flujoId, condicionId, req, activa);

        Condicion actualizada = Condicion.builder()
                .id(condicionId)
                .flujoId(flujoId)
                .codigo(req.codigo())
                .pregunta(req.pregunta())
                .tipoEvaluacion(req.tipoEvaluacion())
                .campoEvaluado(req.campoEvaluado())
                .procesoOrigenId(req.procesoOrigenId())
                .activa(activa)
                .build();

        condicionRepository.update(actualizada);
        condicionRepository.deleteOpcionesByCondicionId(condicionId);
        guardarOpciones(condicionId, req.opciones());
        return obtenerCondicion(flujoId, condicionId);
    }

    // Eliminar una condicion si el flujo es editable y ninguna otra condicion apunta a ella
    @Transactional
    public void eliminarCondicion(Long flujoId, Long condicionId) {
        buscarCondicionEnFlujo(flujoId, condicionId);
        verificarFlujoEditable(flujoId);

        if (condicionRepository.esDestinoDeOtraCondicion(condicionId)) {
            throw new ReglaNegocioException("Otra condicion encadena hacia esta; desconectala antes de eliminarla");
        }

        condicionRepository.deleteById(condicionId);
    }

    // Valida tipo de evaluacion, proceso origen y la regla XOR en cada opcion
    private void validarCondicionYOpciones(Long flujoId, Long condicionIdActual, CondicionRequest req, boolean activa) {
        if (req.tipoEvaluacion() == TipoEvaluacion.AUTOMATICA
                && (req.campoEvaluado() == null || req.campoEvaluado().isBlank())) {
            throw new ReglaNegocioException("Una condicion AUTOMATICA debe indicar el campo a evaluar");
        }

        if (req.procesoOrigenId() != null) {
            Proceso origen = buscarProcesoEnFlujo(flujoId, req.procesoOrigenId());
            if (origen.getTipo() == TipoProceso.FIN) {
                throw new ReglaNegocioException("Un proceso de tipo FIN no puede disparar una condicion");
            }
            if (origen.getSiguienteProcesoId() != null) {
                throw new ReglaNegocioException("El proceso origen ya tiene un siguiente proceso directo; quitalo antes de asociar una condicion");
            }
            if (activa) {
                boolean yaTieneCondicion = (condicionIdActual == null)
                        ? condicionRepository.existsActivaByProcesoOrigenId(req.procesoOrigenId())
                        : condicionRepository.existsActivaByProcesoOrigenIdAndIdNot(req.procesoOrigenId(), condicionIdActual);
                if (yaTieneCondicion) {
                    throw new ReglaNegocioException("El proceso origen ya tiene otra condicion activa");
                }
            }
        }

        Set<String> valoresVistos = new HashSet<>();
        for (CondicionOpcionRequest op : req.opciones()) {
            if (!valoresVistos.add(op.valor())) {
                throw new ReglaNegocioException("Valor de opcion duplicado en la condicion: " + op.valor());
            }
            // Regla XOR: exactamente uno de los dos destinos debe tener valor
            boolean tieneProceso = op.procesoDestinoId() != null;
            boolean tieneCondicion = op.condicionDestinoId() != null;
            if (tieneProceso == tieneCondicion) {
                throw new ReglaNegocioException("La opcion '" + op.valor() + "' debe apuntar a un proceso o a una condicion, pero no a ambos ni a ninguno");
            }
            if (tieneProceso) {
                buscarProcesoEnFlujo(flujoId, op.procesoDestinoId());
            } else {
                if (condicionIdActual != null && condicionIdActual.equals(op.condicionDestinoId())) {
                    throw new ReglaNegocioException("Una condicion no puede apuntarse a si misma");
                }
                buscarCondicionEnFlujo(flujoId, op.condicionDestinoId());
            }
        }
    }

    // Inserta todas las ramas de una condicion
    private void guardarOpciones(Long condicionId, List<CondicionOpcionRequest> opciones) {
        for (CondicionOpcionRequest op : opciones) {
            CondicionOpcion entidad = CondicionOpcion.builder()
                    .condicionId(condicionId)
                    .valor(op.valor())
                    .etiqueta(op.etiqueta())
                    .orden(op.orden())
                    .procesoDestinoId(op.procesoDestinoId())
                    .condicionDestinoId(op.condicionDestinoId())
                    .requiereComentario(op.requiereComentario())
                    .build();
            condicionRepository.saveOpcion(entidad);
        }
    }
}
