package com.camp_colibri.campamento.controller.api;

import java.security.Principal;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.camp_colibri.campamento.dto.request.BorradorRequest;
import com.camp_colibri.campamento.dto.response.BorradorResponse;
import com.camp_colibri.campamento.service.BorradorService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/borradores")
@RequiredArgsConstructor
@Tag(name = "Borradores", description = "Persistencia de formularios multipaso (Atras/Siguiente)")
public class BorradorApiController {

    private final BorradorService borradorService;

    // Listar todos los borradores del usuario logueado
    @GetMapping
    public List<BorradorResponse> listar(Principal principal) {
        return borradorService.listarMisBorradores(principal.getName());
    }

    // Obtener el borrador activo de un formulario especifico
    @GetMapping("/{tipo}")
    public BorradorResponse obtener(
            @PathVariable String tipo,
            @RequestParam(required = false) Long referenciaId,
            Principal principal) {
        return borradorService.obtenerBorrador(principal.getName(), tipo, referenciaId);
    }

    // Guardar o actualizar paso actual y datos del borrador
    @PutMapping
    public BorradorResponse guardarPaso(@Valid @RequestBody BorradorRequest req, Principal principal) {
        return borradorService.guardarPaso(principal.getName(), req);
    }

    // Borrar el borrador al confirmar o descartar el asistente
    @DeleteMapping("/{tipo}")
    public ResponseEntity<Void> eliminar(
            @PathVariable String tipo,
            @RequestParam(required = false) Long referenciaId,
            Principal principal) {
        borradorService.eliminarBorrador(principal.getName(), tipo, referenciaId);
        return ResponseEntity.noContent().build();
    }
}
