package com.godsgym.rutinas_dietas;

import com.godsgym.rutinas_dietas.model.Dieta;
import com.godsgym.rutinas_dietas.repository.DietaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

//@Component
@Order(1)
@ConditionalOnProperty(name = "app.seed", havingValue = "true") // ✅ solo cuando app.seed=true
public class DietaSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DietaSeeder.class);
    private final DietaRepository dietaRepository;

    public DietaSeeder(DietaRepository dietaRepository) {
        this.dietaRepository = dietaRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        long existentes = dietaRepository.count();
        if (existentes > 0) {
            log.info("DietaSeeder: ya existen {} dietas, no se insertan duplicados.", existentes);
            return;
        }

        dietaRepository.save(new Dieta("Definición baja", "Pérdida de grasa", 1800, 150, 120, 60));
        dietaRepository.save(new Dieta("Volumen medio", "Hipertrofia", 2500, 180, 250, 80));
        dietaRepository.save(new Dieta("Fuerza alto", "Fuerza", 3000, 200, 300, 100));
        log.info("✅ DietaSeeder: dietas base insertadas.");
    }
}
