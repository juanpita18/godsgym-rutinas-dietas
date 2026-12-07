package com.godsgym.rutinas_dietas;

import com.godsgym.rutinas_dietas.model.Alimento;
import com.godsgym.rutinas_dietas.repository.AlimentoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

//@Component
@Order(2)
@ConditionalOnProperty(name = "app.seed", havingValue = "true") // ✅ Solo cuando app.seed=true
public class AlimentoSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AlimentoSeeder.class);
    private final AlimentoRepository alimentoRepository;

    public AlimentoSeeder(AlimentoRepository alimentoRepository) {
        this.alimentoRepository = alimentoRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        long existentes = alimentoRepository.count();
        if (existentes > 0) {
            log.info("AlimentoSeeder: ya hay {} alimentos, no se insertan duplicados.", existentes);
            return;
        }

        // ⚠️ Valores por 100 g (o por unidad donde aplica, p.ej. “1 cda” de aceite)
        // Si en el futuro agregas unique constraint por nombre, esto queda idempotente.
        alimentoRepository.save(new Alimento("Pechuga de pollo", 165, 31, 0, 3.6));
        alimentoRepository.save(new Alimento("Huevo entero", 155, 13, 1.1, 11));
        alimentoRepository.save(new Alimento("Claras de huevo", 52, 11, 0.7, 0.2));
        alimentoRepository.save(new Alimento("Carne magra de res", 250, 26, 0, 15));
        alimentoRepository.save(new Alimento("Atún en agua", 90, 20, 0, 1));
        alimentoRepository.save(new Alimento("Salmón", 208, 20, 0, 13));

        alimentoRepository.save(new Alimento("Arroz blanco cocido", 130, 2.7, 28, 0.3));
        alimentoRepository.save(new Alimento("Avena", 389, 16.9, 66.3, 6.9));
        alimentoRepository.save(new Alimento("Pan integral", 247, 9, 41, 3.4));
        alimentoRepository.save(new Alimento("Papa cocida", 87, 2, 20, 0.1));
        alimentoRepository.save(new Alimento("Quinua cocida", 120, 4.1, 21.3, 1.9));

        alimentoRepository.save(new Alimento("Aguacate", 160, 2, 9, 15));
        alimentoRepository.save(new Alimento("Aceite de oliva (1 cda)", 119, 0, 0, 13.5));
        alimentoRepository.save(new Alimento("Maní", 567, 25, 16, 49));
        alimentoRepository.save(new Alimento("Almendras", 579, 21, 22, 50));

        alimentoRepository.save(new Alimento("Banano", 89, 1.1, 23, 0.3));
        alimentoRepository.save(new Alimento("Brócoli", 55, 3.7, 11, 0.6));
        alimentoRepository.save(new Alimento("Zanahoria", 41, 0.9, 10, 0.2));
        alimentoRepository.save(new Alimento("Espinaca", 23, 2.9, 3.6, 0.4));
        alimentoRepository.save(new Alimento("Manzana", 52, 0.3, 14, 0.2));

        log.info("✅ AlimentoSeeder: alimentos base insertados correctamente.");
    }
}
