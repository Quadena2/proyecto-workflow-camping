package com.camp_colibri.campamento.controller.api;

import java.security.Principal;
import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.camp_colibri.campamento.dto.response.InstanciaResponse;
import com.camp_colibri.campamento.model.enums.EstadoInstancia;
import com.camp_colibri.campamento.service.WorkflowEngineService;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/instancias")
@RequiredArgsConstructor
@Tag(name = "Monitoreo Admin", description = "Vistas de Flujos Iniciados y Flujos Finalizados (Solo ADMIN)")
public class MonitoreoAdminApiController {

    private final WorkflowEngineService workflowEngineService;

    // Listar instancias por estado (EN_CURSO = Iniciados, FINALIZADO = Finalizados, vacio = todas)
    @GetMapping
    public List<InstanciaResponse> listar(
            @RequestParam(required = false) EstadoInstancia estado,
            Principal principal) {
        return workflowEngineService.listarInstanciasAdmin(estado, principal.getName());
    }
}
