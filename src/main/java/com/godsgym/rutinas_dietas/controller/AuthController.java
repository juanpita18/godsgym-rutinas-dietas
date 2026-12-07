package com.godsgym.rutinas_dietas.controller;

import com.godsgym.rutinas_dietas.model.ObjetivoPlan;
import com.godsgym.rutinas_dietas.model.Rol;
import com.godsgym.rutinas_dietas.model.Usuario;
import com.godsgym.rutinas_dietas.repository.RolRepository;
import com.godsgym.rutinas_dietas.repository.UsuarioRepository;
import com.godsgym.rutinas_dietas.service.AsignacionService;
import jakarta.validation.Valid;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

@Controller
public class AuthController {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;
    private final AsignacionService asignacionService;

    public AuthController(UsuarioRepository usuarioRepository,
                          RolRepository rolRepository,
                          PasswordEncoder passwordEncoder,
                          AsignacionService asignacionService) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
        this.asignacionService = asignacionService;
    }

    // ---------- LOGIN ----------
    @GetMapping("/login")
    public String login() {
        return "login";
    }

    // ---------- REGISTRO ----------
    @GetMapping("/registro")
    public String registroForm(Model model) {
        model.addAttribute("usuario", new Usuario());
        // lista para el <select>
        List<ObjetivoPlan> objetivos = Arrays.asList(ObjetivoPlan.values());
        model.addAttribute("objetivos", objetivos);
        return "registro";
    }

    @PostMapping("/registro")
    public String registrar(@ModelAttribute("usuario") @Valid Usuario form,
                            BindingResult br,
                            Model model) {

        // Volver a cargar el combo si hay errores
        model.addAttribute("objetivos", Arrays.asList(ObjetivoPlan.values()));

        // Validaciones básicas
        if (form.getUsername() == null || form.getUsername().isBlank()) {
            br.rejectValue("username", "username.requerido", "El usuario es obligatorio");
        }
        if (form.getPassword() == null || form.getPassword().isBlank()) {
            br.rejectValue("password", "password.requerido", "La contraseña es obligatoria");
        }
        if (usuarioRepository.findByUsername(form.getUsername()) != null) {
            br.rejectValue("username", "username.duplicado", "Ese usuario ya existe");
        }

        // Validar/normalizar objetivo
        ObjetivoPlan objetivo = ObjetivoPlan.fromString(form.getObjetivo());
        if (objetivo == null) {
            br.rejectValue("objetivo", "objetivo.invalido", "Selecciona un objetivo");
        } else {
            form.setObjetivo(objetivo.getLabel()); // guardamos el label canónico
        }

        if (br.hasErrors()) {
            return "registro";
        }

        // Seteos por defecto
        form.setActivo(true);
        if (form.getFechaNacimiento() == null) {
            form.setFechaNacimiento(LocalDate.of(2000, 1, 1));
        }

        // Rol CLIENTE
        Rol rolCliente = rolRepository.findByNombreRol("CLIENTE");
        form.setRol(rolCliente);

        // Password
        form.setPassword(passwordEncoder.encode(form.getPassword()));

        // Guardar
        Usuario nuevo = usuarioRepository.save(form);

        // Asignación de plan inicial
        try {
            asignacionService.asignarPlanInicial(nuevo);
        } catch (Exception e) {
            e.printStackTrace();
        }

        return "redirect:/login?registered";
    }
}
