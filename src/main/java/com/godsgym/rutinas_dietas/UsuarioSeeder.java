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
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

//@Component
@Order(2) // después de DataLoader
@ConditionalOnProperty(name = "app.seed", havingValue = "true") // ✅ solo cuando app.seed=true
public class UsuarioSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(UsuarioSeeder.class);

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final RegistroProgresoRepository registroProgresoRepository;
    private final PasswordEncoder passwordEncoder;
    private final AsignacionService asignacionService;

    public UsuarioSeeder(UsuarioRepository usuarioRepository,
                         RolRepository rolRepository,
                         RegistroProgresoRepository registroProgresoRepository,
                         PasswordEncoder passwordEncoder,
                         AsignacionService asignacionService) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.registroProgresoRepository = registroProgresoRepository;
        this.passwordEncoder = passwordEncoder;
        this.asignacionService = asignacionService;
    }

    @Override
    @Transactional
    public void run(String... args) {

        // Asegurar rol CLIENTE
        Rol rCliente = rolRepository.findByNombreRol("CLIENTE");
        if (rCliente == null) {
            rCliente = new Rol();
            rCliente.setNombreRol("CLIENTE");
            rCliente = rolRepository.save(rCliente);
            log.info("✅ Rol CLIENTE creado (desde UsuarioSeeder)");
        }

        // Usuario demo: maria
        Usuario maria = usuarioRepository.findByUsername("maria");
        if (maria == null) {
            maria = new Usuario();
            maria.setNombre("María Demo");
            maria.setUsername("maria");
            maria.setPassword(passwordEncoder.encode("1234"));
            maria.setFechaNacimiento(LocalDate.of(1998, 3, 10));
            maria.setAltura(1.62);
            maria.setPeso(60.0);
            maria.setObjetivo("Hipertrofia");  // Volumen/hipertrofia
            maria.setDisponibilidadDias(4);
            maria.setRol(rCliente);
            maria.setActivo(true);

            maria = usuarioRepository.save(maria);
            log.info("✅ Usuario maria creado");

            // Asignar DIETA y RUTINA activas (con try/catch para no romper arranque)
            try {
                asignacionService.asignarPlanInicial(maria);
                log.info("✅ Plan inicial (dieta y rutina) asignado a maria");
            } catch (Exception e) {
                log.warn("⚠️ No se pudo asignar plan inicial a maria: {}", e.getMessage());
            }

            // Registro de progreso inicial (si no hay uno para hoy)
            LocalDate hoy = LocalDate.now();
            if (!registroProgresoRepository.existsByUsuarioAndFecha(maria, hoy)) {
                RegistroProgreso rp = new RegistroProgreso();
                rp.setUsuario(maria);
                rp.setFecha(hoy);
                rp.setPesoActual(maria.getPeso());
                rp.setAlturaActual(maria.getAltura());
                registroProgresoRepository.save(rp);
                log.info("✅ RegistroProgreso para maria creado (hoy)");
            } else {
                log.info("ℹ️ Ya existe RegistroProgreso de maria para hoy, no se duplica");
            }
        } else {
            log.info("ℹ️ Usuario maria ya existe, no se crea de nuevo");
        }
    }
}
