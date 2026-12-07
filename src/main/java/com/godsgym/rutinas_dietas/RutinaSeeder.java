package com.godsgym.rutinas_dietas;

import com.godsgym.rutinas_dietas.model.Rutina;
import com.godsgym.rutinas_dietas.repository.RutinaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

//@Component
@Order(3)
@ConditionalOnProperty(name = "app.seed", havingValue = "true") // ✅ solo cuando app.seed=true
public class RutinaSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(RutinaSeeder.class);

    private final RutinaRepository rutinaRepository;

    public RutinaSeeder(RutinaRepository rutinaRepository) {
        this.rutinaRepository = rutinaRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        long existentes = rutinaRepository.count();
        if (existentes > 0) {
            log.info("RutinaSeeder: ya existen {} rutinas, no se insertan duplicados.", existentes);
            return;
        }

        // Pérdida de grasa
        rutinaRepository.save(new Rutina("Cardio HIIT", "Pérdida de grasa", "30 min de HIIT + abdominales"));
        rutinaRepository.save(new Rutina("Circuito funcional", "Pérdida de grasa", "Sentadilla + flexiones + plancha + burpees"));
        rutinaRepository.save(new Rutina("Tabata", "Pérdida de grasa", "Ejercicios por intervalos 20/10 x 4 min + core"));
        rutinaRepository.save(new Rutina("Cardio máquina", "Pérdida de grasa", "Caminadora, elíptica y bicicleta estática 45 min"));
        rutinaRepository.save(new Rutina("Boxeo Fitness", "Pérdida de grasa", "3 rounds sombra + saltar la cuerda + abdominales"));
        rutinaRepository.save(new Rutina("Pierna activa", "Pérdida de grasa", "Sentadilla, zancadas, peso muerto rumano con poco peso"));
        rutinaRepository.save(new Rutina("Cardio + Core", "Pérdida de grasa", "Remo + escaladores + planchas laterales"));

        // Hipertrofia
        rutinaRepository.save(new Rutina("Full Body Hipertrofia", "Hipertrofia", "Sentadilla, press banca, remo, curl bíceps"));
        rutinaRepository.save(new Rutina("Pecho y tríceps", "Hipertrofia", "Press banca, aperturas, fondos, extensión de tríceps"));
        rutinaRepository.save(new Rutina("Espalda y bíceps", "Hipertrofia", "Jalones, remo, curl con barra, martillo"));
        rutinaRepository.save(new Rutina("Pierna hipertrofia", "Hipertrofia", "Prensa, femoral, gemelos, extensiones"));
        rutinaRepository.save(new Rutina("Hombros y abdomen", "Hipertrofia", "Press militar, elevaciones laterales y frontales + abs"));
        rutinaRepository.save(new Rutina("Hipertrofia glúteos", "Hipertrofia", "Hip thrust, zancadas, patada de glúteo"));
        rutinaRepository.save(new Rutina("Brazos aislados", "Hipertrofia", "Curl bíceps, tríceps cuerda, concentrado, fondos"));

        // Fuerza
        rutinaRepository.save(new Rutina("Fuerza Push", "Fuerza", "Press banca pesado, fondos, militar con barra"));
        rutinaRepository.save(new Rutina("Fuerza Pull", "Fuerza", "Peso muerto, dominadas, remo con barra"));
        rutinaRepository.save(new Rutina("Fuerza Piernas", "Fuerza", "Sentadilla con barra, prensa pesada, desplantes"));
        rutinaRepository.save(new Rutina("Powerlifting básico", "Fuerza", "Banca, sentadilla, peso muerto 3-5 reps"));
        rutinaRepository.save(new Rutina("Push pesado", "Fuerza", "Press inclinado, militar, fondos lastrados"));
        rutinaRepository.save(new Rutina("Pull pesado", "Fuerza", "Remo con barra, jalón al pecho, face pull"));
        rutinaRepository.save(new Rutina("Core + estabilizadores", "Fuerza", "Plancha con peso, rueda abdominal, bird dog"));

        log.info("✅ RutinaSeeder: rutinas base insertadas.");
    }
}
