package com.godsgym.rutinas_dietas;

import com.godsgym.rutinas_dietas.model.RegistroProgreso;
import com.godsgym.rutinas_dietas.model.Rol;
import com.godsgym.rutinas_dietas.model.Usuario;
import com.godsgym.rutinas_dietas.repository.RegistroProgresoRepository;
import com.godsgym.rutinas_dietas.repository.RolRepository;
import com.godsgym.rutinas_dietas.repository.UsuarioRepository;
import com.godsgym.rutinas_dietas.service.AsignacionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import jakarta.transaction.Transactional;
import java.time.LocalDate;

//@Component
@Order(1) // primero roles y usuarios base
@ConditionalOnProperty(name = "app.seed", havingValue = "true") // ✅ Solo cuando app.seed=true
public class DataLoader implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataLoader.class);

    private final RolRepository rolRepository;
    private final UsuarioRepository usuarioRepository;
    private final RegistroProgresoRepository registroProgresoRepository;
    private final PasswordEncoder passwordEncoder;
    private final AsignacionService asignacionService;

    public DataLoader(RolRepository rolRepository,
                      UsuarioRepository usuarioRepository,
                      RegistroProgresoRepository registroProgresoRepository,
                      PasswordEncoder passwordEncoder,
                      AsignacionService asignacionService) {
        this.rolRepository = rolRepository;
        this.usuarioRepository = usuarioRepository;
        this.registroProgresoRepository = registroProgresoRepository;
        this.passwordEncoder = passwordEncoder;
        this.asignacionService = asignacionService;
    }

    @Override
    @Transactional
    public void run(String... args) {

        // ---- Roles ----
        Rol rEntrenador = rolRepository.findByNombreRol("ENTRENADOR");
        if (rEntrenador == null) {
            rEntrenador = new Rol();
            rEntrenador.setNombreRol("ENTRENADOR");
            rEntrenador = rolRepository.save(rEntrenador);
            log.info("✅ Rol ENTRENADOR creado");
        }

        Rol rCliente = rolRepository.findByNombreRol("CLIENTE");
        if (rCliente == null) {
            rCliente = new Rol();
            rCliente.setNombreRol("CLIENTE");
            rCliente = rolRepository.save(rCliente);
            log.info("✅ Rol CLIENTE creado");
        }

        // ---- Usuario: coach (entrenador) ----
        Usuario coach = usuarioRepository.findByUsername("coach");
        if (coach == null) {
            coach = new Usuario();
            coach.setNombre("Coach Demo");
            coach.setUsername("coach");
            coach.setPassword(passwordEncoder.encode("1234"));
            coach.setRol(rEntrenador);
            coach.setActivo(true);
            coach.setFechaNacimiento(LocalDate.of(1995, 1, 15));
            coach.setAltura(1.80);
            coach.setPeso(82.0);

            coach = usuarioRepository.save(coach);
            log.info("✅ Usuario coach creado");
        } else {
            log.info("ℹ️  Usuario coach ya existe, no se crea de nuevo");
        }

        // ---- Usuario: cliente_demo (cliente) ----
        Usuario juan = usuarioRepository.findByUsername("cliente_demo");
        if (juan == null) {
            juan = new Usuario();
            juan.setNombre("Cliente Demo");
            juan.setUsername("cliente_demo");
            juan.setPassword(passwordEncoder.encode("1234"));
            juan.setFechaNacimiento(LocalDate.of(2000, 1, 1));
            juan.setAltura(1.70);
            juan.setPeso(70.0);
            juan.setObjetivo("Mantenimiento");
            juan.setDisponibilidadDias(5);
            juan.setRol(rCliente);
            juan.setActivo(true);

            juan = usuarioRepository.save(juan);
            log.info("✅ Usuario cliente_demo creado");

            // Asignar DIETA y RUTINA activas (solo al crearlo para no reasignar cada arranque)
            try {
                asignacionService.asignarPlanInicial(juan);
                log.info("✅ Plan inicial (dieta y rutina) asignado a cliente_demo");
            } catch (Exception e) {
                log.warn("⚠️  No se pudo asignar plan inicial a cliente_demo: {}", e.getMessage());
            }

            // Registro de progreso (si no hay ya un registro para hoy)
            LocalDate hoy = LocalDate.now();
            boolean existeProgresoHoy = registroProgresoRepository.existsByUsuarioAndFecha(juan, hoy);
            if (!existeProgresoHoy) {
                RegistroProgreso rp = new RegistroProgreso();
                rp.setUsuario(juan);
                rp.setFecha(hoy);
                rp.setPesoActual(juan.getPeso());
                rp.setAlturaActual(juan.getAltura());
                registroProgresoRepository.save(rp);
                log.info("✅ RegistroProgreso para cliente_demo creado (hoy)");
            } else {
                log.info("ℹ️  Ya existe RegistroProgreso de cliente_demo para hoy, no se duplica");
            }

        } else {
            log.info("ℹ️  Usuario cliente_demo ya existe, no se crea de nuevo");
            // Si quisieras forzar una asignación cuando no tenga nada activo, puedes hacerlo manual luego.
        }
    }
}
