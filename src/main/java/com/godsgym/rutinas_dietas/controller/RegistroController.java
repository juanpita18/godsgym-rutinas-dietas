package com.godsgym.rutinas_dietas.controller;

import com.godsgym.rutinas_dietas.model.RegistroProgreso;
import com.godsgym.rutinas_dietas.model.Usuario;
import com.godsgym.rutinas_dietas.repository.RegistroProgresoRepository;
import com.godsgym.rutinas_dietas.repository.UsuarioRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
@RequestMapping("/cliente/registros")
public class RegistroController {

    private final UsuarioRepository usuarioRepository;
    private final RegistroProgresoRepository registroProgresoRepository;

    public RegistroController(UsuarioRepository usuarioRepository,
                              RegistroProgresoRepository registroProgresoRepository) {
        this.usuarioRepository = usuarioRepository;
        this.registroProgresoRepository = registroProgresoRepository;
    }

    /**
     * Crea un nuevo registro de progreso para el usuario autenticado.
     * Ruta: POST /cliente/registros/nuevo
     */
    @PostMapping("/nuevo")
    public String crearRegistro(Authentication auth,
                                @RequestParam(required = false) LocalDate fecha,
                                @RequestParam(required = false) Double peso,
                                @RequestParam(required = false) Double altura,
                                @RequestParam(required = false) String objetivo,
                                RedirectAttributes ra) {

        if (auth == null) return "redirect:/login";

        Usuario u = usuarioRepository.findByUsername(auth.getName());
        if (u == null) return "redirect:/login";

        LocalDate f = (fecha != null) ? fecha : LocalDate.now();

        RegistroProgreso rp = new RegistroProgreso();
        rp.setUsuario(u);
        rp.setFecha(f);
        rp.setPesoActual(peso);
        rp.setAlturaActual(altura);
        // Si no se envía, toma el objetivo actual del usuario
        rp.setObjetivoAlMomento((objetivo != null && !objetivo.isBlank())
                ? objetivo
                : u.getObjetivo());

        try {
            registroProgresoRepository.save(rp);
            ra.addFlashAttribute("ok", "Registro guardado.");
        } catch (DataIntegrityViolationException e) {
            // Única por (usuario, fecha) ya existente
            ra.addFlashAttribute("error", "Ya existe un registro para esa fecha.");
        }

        return "redirect:/cliente/registros";
    }
}
