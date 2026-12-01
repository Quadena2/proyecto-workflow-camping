package com.camp_colibri.campamento.controller.api;

import java.security.Principal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.camp_colibri.campamento.dto.request.CompletarTareaRequest;
import com.camp_colibri.campamento.dto.request.GuardarBorradorInstanciaRequest;
import com.camp_colibri.campamento.dto.request.IniciarInstanciaRequest;
import com.camp_colibri.campamento.dto.response.FlujoResponse;
import com.camp_colibri.campamento.dto.response.InstanciaResponse;
import com.camp_colibri.campamento.dto.response.LogAuditoriaResponse;
import com.camp_colibri.campamento.service.WorkflowEngineService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/workflow")
@RequiredArgsConstructor
@Tag(name = "Motor de Workflow", description = "Bandejas por rol, borradores de instancia y ejecucion de tareas")
public class WorkflowApiController {

    private final WorkflowEngineService workflowEngineService;

    // Listar flujos activos que el usuario autenticado puede iniciar
    @GetMapping("/flujos-disponibles")
    public List<FlujoResponse> flujosDisponibles(Principal principal) {
        return workflowEngineService.listarFlujosDisponibles(principal.getName());
    }

    // Obtener la bandeja de tareas del usuario autenticado segun su rol
    @GetMapping("/bandeja")
    public List<InstanciaResponse> miBandeja(Principal principal) {
        return workflowEngineService.obtenerMiBandeja(principal.getName());
    }

    // Obtener las instancias ya finalizadas del usuario autenticado
    @GetMapping("/mis-finalizadas")
    public List<InstanciaResponse> misFinalizadas(Principal principal) {
        return workflowEngineService.obtenerMisFinalizadas(principal.getName());
    }

    // Obtener el detalle de una instancia junto con su condicion manual activa (si aplica)
    @GetMapping("/instancias/{id}")
    public InstanciaResponse obtenerDetalle(@PathVariable Long id, Principal principal) {
        return workflowEngineService.obtenerDetalle(id, principal.getName());
    }

    // Obtener la linea de tiempo de auditoria de una instancia visible para el usuario
    @GetMapping("/instancias/{id}/logs")
    public List<LogAuditoriaResponse> obtenerLogs(@PathVariable Long id, Principal principal) {
        return workflowEngineService.obtenerLogsInstancia(id, principal.getName());
    }

    // Iniciar una nueva instancia en estado BORRADOR
    @PostMapping("/instancias")
    public ResponseEntity<InstanciaResponse> iniciarBorrador(
            @Valid @RequestBody IniciarInstanciaRequest req,
            Principal principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(workflowEngineService.iniciarBorrador(req, principal.getName()));
    }

    // Guardar avance del asistente (Atras/Siguiente) sin perder los campos ingresados
    @PutMapping("/instancias/{id}/borrador")
    public InstanciaResponse guardarBorrador(
            @PathVariable Long id,
            @Valid @RequestBody GuardarBorradorInstanciaRequest req,
            Principal principal) {
        return workflowEngineService.guardarAvanceBorrador(id, req, principal.getName());
    }

    // Confirmar/completar la tarea actual y disparar la transicion en tiempo real
    @PostMapping("/instancias/{id}/completar")
    public InstanciaResponse completarTarea(
            @PathVariable Long id,
            @RequestBody(required = false) CompletarTareaRequest req,
            Principal principal) {
        return workflowEngineService.completarTarea(id, req, principal.getName());
    }
}
