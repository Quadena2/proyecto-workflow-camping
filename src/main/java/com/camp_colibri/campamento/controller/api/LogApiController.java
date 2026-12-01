package com.camp_colibri.campamento.controller.api;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.camp_colibri.campamento.dto.response.LogAuditoriaResponse;
import com.camp_colibri.campamento.service.LogAuditoriaService;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/logs")
@RequiredArgsConstructor
@Tag(name = "Auditoria", description = "Bitacora inmutable de transiciones (Solo ADMIN)")
public class LogApiController {

    private final LogAuditoriaService logAuditoriaService;

    // Listar las ultimas transiciones registradas en el sistema
    @GetMapping
    public List<LogAuditoriaResponse> listarRecientes(@RequestParam(defaultValue = "100") int limite) {
        return logAuditoriaService.listarRecientes(limite);
    }

    // Listar historial cronologico de una instancia especifica
    @GetMapping("/instancia/{instanciaId}")
    public List<LogAuditoriaResponse> listarPorInstancia(@PathVariable Long instanciaId) {
        return logAuditoriaService.listarPorInstancia(instanciaId);
    }
}
