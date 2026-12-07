package com.godsgym.rutinas_dietas.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Component;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.function.Supplier;

/**
 * Expone el token CSRF como atributo de modelo "_csrf" para Thymeleaf.
 * Soporta los casos nuevos de Spring Security donde el request guarda un Supplier<CsrfToken>.
 */
@ControllerAdvice
@Component
public class CsrfAdvice {

    @ModelAttribute
    public void addCsrf(Model model, HttpServletRequest request) {
        Object attr = request.getAttribute(CsrfToken.class.getName());
        if (attr == null) {
            attr = request.getAttribute("_csrf");
        }

        if (attr instanceof CsrfToken token) {
            model.addAttribute("_csrf", token);
        } else if (attr instanceof Supplier<?> supplier) {
            Object supplied = supplier.get();
            if (supplied instanceof CsrfToken token) {
                model.addAttribute("_csrf", token);
            }
        }
        // Si no hay token (por ejemplo, CSRF deshabilitado para esa ruta), no añadimos nada.
    }
}
