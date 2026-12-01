package com.camp_colibri.campamento.controller.view;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AuthViewController {

    // Muestra la pantalla de login; si ya tiene sesion activa redirige al inicio segun rol
    @GetMapping("/login")
    public String login(Authentication auth) {
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            return "redirect:/";
        }
        return "auth/login";
    }

    // Punto de entrada tras iniciar sesion: envia al ADMIN a monitoreo y a los roles operativos a su bandeja
    @GetMapping("/")
    public String inicio(Authentication auth) {
        boolean esAdmin = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        return esAdmin ? "redirect:/admin/monitoreo" : "redirect:/bandeja";
    }
}
