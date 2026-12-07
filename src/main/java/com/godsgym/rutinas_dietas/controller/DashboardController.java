package com.godsgym.rutinas_dietas.controller;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {

    @GetMapping("/dashboard")
    public String redirigirPorRol(Authentication authentication) {
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            String rol = authority.getAuthority();

            switch (rol) {
                case "ROLE_ADMIN":
                    return "redirect:/admin";
                case "ROLE_ENTRENADOR":
                    return "redirect:/entrenador";
                case "ROLE_CLIENTE":
                    return "redirect:/cliente";
            }
        }
        return "redirect:/login?error";
    }
}
