package com.camp_colibri.campamento.controller.api;

import java.security.Principal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.camp_colibri.campamento.dto.request.CondicionRequest;
import com.camp_colibri.campamento.dto.request.FlujoRequest;
import com.camp_colibri.campamento.dto.request.ProcesoRequest;
import com.camp_colibri.campamento.dto.response.CondicionResponse;
import com.camp_colibri.campamento.dto.response.FlujoResponse;
import com.camp_colibri.campamento.dto.response.ProcesoResponse;
import com.camp_colibri.campamento.service.DisenoFlujoService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/flujos")
@RequiredArgsConstructor
@Tag(name = "Diseno de Flujos", description = "CRUD de flujos, procesos y condiciones con bloqueos de integridad (Solo ADMIN)")
public class DisenoFlujoApiController {

    private final DisenoFlujoService disenoFlujoService;

    // Listar todos los flujos
    @GetMapping
    public List<FlujoResponse> listarFlujos() {
        return disenoFlujoService.listarFlujos();
    }

    // Obtener un flujo por ID
    @GetMapping("/{id}")
    public FlujoResponse obtenerFlujo(@PathVariable Long id) {
        return disenoFlujoService.obtenerFlujo(id);
    }

    // Crear un flujo nuevo (toma el admin logueado desde Principal)
    @PostMapping
    public ResponseEntity<FlujoResponse> crearFlujo(@Valid @RequestBody FlujoRequest req, Principal principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(disenoFlujoService.crearFlujo(req, principal.getName()));
    }

    // Actualizar un flujo
    @PutMapping("/{id}")
    public FlujoResponse actualizarFlujo(@PathVariable Long id, @Valid @RequestBody FlujoRequest req) {
        return disenoFlujoService.actualizarFlujo(id, req);
    }

    // Eliminar un flujo
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarFlujo(@PathVariable Long id) {
        disenoFlujoService.eliminarFlujo(id);
        return ResponseEntity.noContent().build();
    }

    // Listar procesos de un flujo
    @GetMapping("/{flujoId}/procesos")
    public List<ProcesoResponse> listarProcesos(@PathVariable Long flujoId) {
        return disenoFlujoService.listarProcesos(flujoId);
    }

    // Obtener un proceso de un flujo
    @GetMapping("/{flujoId}/procesos/{procesoId}")
    public ProcesoResponse obtenerProceso(@PathVariable Long flujoId, @PathVariable Long procesoId) {
        return disenoFlujoService.obtenerProceso(flujoId, procesoId);
    }

    // Crear un proceso dentro de un flujo
    @PostMapping("/{flujoId}/procesos")
    public ResponseEntity<ProcesoResponse> crearProceso(
            @PathVariable Long flujoId,
            @Valid @RequestBody ProcesoRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(disenoFlujoService.crearProceso(flujoId, req));
    }

    // Actualizar un proceso de un flujo
    @PutMapping("/{flujoId}/procesos/{procesoId}")
    public ProcesoResponse actualizarProceso(
            @PathVariable Long flujoId,
            @PathVariable Long procesoId,
            @Valid @RequestBody ProcesoRequest req) {
        return disenoFlujoService.actualizarProceso(flujoId, procesoId, req);
    }

    // Eliminar un proceso de un flujo
    @DeleteMapping("/{flujoId}/procesos/{procesoId}")
    public ResponseEntity<Void> eliminarProceso(@PathVariable Long flujoId, @PathVariable Long procesoId) {
        disenoFlujoService.eliminarProceso(flujoId, procesoId);
        return ResponseEntity.noContent().build();
    }

    // Listar condiciones de un flujo con sus opciones
    @GetMapping("/{flujoId}/condiciones")
    public List<CondicionResponse> listarCondiciones(@PathVariable Long flujoId) {
        return disenoFlujoService.listarCondiciones(flujoId);
    }

    // Obtener una condicion de un flujo
    @GetMapping("/{flujoId}/condiciones/{condicionId}")
    public CondicionResponse obtenerCondicion(@PathVariable Long flujoId, @PathVariable Long condicionId) {
        return disenoFlujoService.obtenerCondicion(flujoId, condicionId);
    }

    // Crear una condicion con sus opciones
    @PostMapping("/{flujoId}/condiciones")
    public ResponseEntity<CondicionResponse> crearCondicion(
            @PathVariable Long flujoId,
            @Valid @RequestBody CondicionRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(disenoFlujoService.crearCondicion(flujoId, req));
    }

    // Actualizar una condicion y reemplazar sus opciones
    @PutMapping("/{flujoId}/condiciones/{condicionId}")
    public CondicionResponse actualizarCondicion(
            @PathVariable Long flujoId,
            @PathVariable Long condicionId,
            @Valid @RequestBody CondicionRequest req) {
        return disenoFlujoService.actualizarCondicion(flujoId, condicionId, req);
    }

    // Eliminar una condicion
    @DeleteMapping("/{flujoId}/condiciones/{condicionId}")
    public ResponseEntity<Void> eliminarCondicion(@PathVariable Long flujoId, @PathVariable Long condicionId) {
        disenoFlujoService.eliminarCondicion(flujoId, condicionId);
        return ResponseEntity.noContent().build();
    }
}
