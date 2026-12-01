package com.camp_colibri.campamento.controller.view;

import java.security.Principal;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import com.camp_colibri.campamento.model.Usuario;
import com.camp_colibri.campamento.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminViewController {

    private final UsuarioRepository usuarioRepository;

    // Panel de monitoreo: Flujos Iniciados, Flujos Finalizados y Bitacora inmutable
    @GetMapping("/monitoreo")
    public String monitoreo(Principal principal, Model model) {
        cargarDatosUsuario(principal, model);
        return "admin/monitoreo";
    }

    // Panel CRUD de Flujos, Procesos y Condiciones con asistente Atras/Siguiente
    @GetMapping("/flujos")
    public String flujos(Principal principal, Model model) {
        cargarDatosUsuario(principal, model);
        return "admin/flujos";
    }

    // Panel CRUD de Usuarios y Roles
    @GetMapping("/usuarios")
    public String usuarios(Principal principal, Model model) {
        cargarDatosUsuario(principal, model);
        return "admin/usuarios";
    }

    // Pasa datos del admin al modelo para el navbar y el canal WebSocket /topic/bandeja/ADMIN
    private void cargarDatosUsuario(Principal principal, Model model) {
        Usuario u = usuarioRepository.findByUsername(principal.getName()).orElseThrow();
        model.addAttribute("usuarioActual", u);
        model.addAttribute("rolActual", u.getRol().name());
    }
}
