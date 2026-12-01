package com.camp_colibri.campamento.controller.view;

import java.security.Principal;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import com.camp_colibri.campamento.model.Usuario;
import com.camp_colibri.campamento.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/bandeja")
@RequiredArgsConstructor
public class BandejaViewController {

    private final UsuarioRepository usuarioRepository;

    // Muestra la ventana principal del rol operativo conectado a WebSocket
    @GetMapping
    public String verBandeja(Principal principal, Model model) {
        cargarDatosUsuario(principal, model);
        return "bandeja/index";
    }

    // Muestra el detalle y formulario dinamico de una instancia especifica
    @GetMapping("/instancias/{id}")
    public String verTarea(@PathVariable Long id, Principal principal, Model model) {
        cargarDatosUsuario(principal, model);
        model.addAttribute("instanciaId", id);
        return "bandeja/tarea";
    }

    // Pasa username, nombre y rol a Thymeleaf para el navbar y la suscripcion a /topic/bandeja/{ROL}
    private void cargarDatosUsuario(Principal principal, Model model) {
        Usuario u = usuarioRepository.findByUsername(principal.getName()).orElseThrow();
        model.addAttribute("usuarioActual", u);
        model.addAttribute("rolActual", u.getRol().name());
    }
}
