package com.godsgym.rutinas_dietas;

import com.godsgym.rutinas_dietas.model.Usuario;
import com.godsgym.rutinas_dietas.service.AsignacionService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Corre al final del arranque para asignar dieta/rutina
 * a quienes aún no tengan plan activo (por orden de seeders).
 */
//@Component
@Order(100)
@ConditionalOnProperty(name = "app.seed", havingValue = "true") // ✅ Solo cuando tú lo habilites
public class AsignacionFinalRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AsignacionFinalRunner.class);

    @PersistenceContext
    private EntityManager em;

    private final AsignacionService asignacionService;

    public AsignacionFinalRunner(AsignacionService asignacionService) {
        this.asignacionService = asignacionService;
    }

    @Override
    @Transactional
    public void run(String... args) {
        // Usuarios sin RUTINA activa o sin DIETA activa
        List<Usuario> pendientes = em.createQuery("""
            select u from Usuario u
             where not exists (
                    select 1 from RutinaCliente rc
                     where rc.usuario.id = u.id and rc.activa = true
             )
                or not exists (
                    select 1 from DietaCliente dc
                     where dc.usuario.id = u.id and dc.activa = true
             )
            """, Usuario.class).getResultList();

        if (pendientes.isEmpty()) {
            log.info("ℹ️  No hay usuarios pendientes de asignación de plan.");
            return;
        }

        for (Usuario u : pendientes) {
            try {
                asignacionService.asignarPlanInicial(u);
                log.info("✅ Plan (dieta/rutina) asignado a {}", u.getUsername());
            } catch (Exception e) {
                log.warn("⚠️  No se pudo asignar plan a {}: {}", u.getUsername(), e.getMessage());
            }
        }
    }
}
