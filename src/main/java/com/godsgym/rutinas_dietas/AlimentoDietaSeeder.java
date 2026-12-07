package com.godsgym.rutinas_dietas;

import com.godsgym.rutinas_dietas.model.Alimento;
import com.godsgym.rutinas_dietas.model.AlimentoDieta;
import com.godsgym.rutinas_dietas.model.ComidaDelDia;
import com.godsgym.rutinas_dietas.model.Dieta;
import com.godsgym.rutinas_dietas.repository.AlimentoDietaRepository;
import com.godsgym.rutinas_dietas.repository.AlimentoRepository;
import com.godsgym.rutinas_dietas.repository.DietaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

//@Component
@Order(4)
@ConditionalOnProperty(name = "app.seed", havingValue = "true")
public class AlimentoDietaSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AlimentoDietaSeeder.class);

    private final DietaRepository dietaRepository;
    private final AlimentoRepository alimentoRepository;
    private final AlimentoDietaRepository alimentoDietaRepository;

    private static final int MAX_ITEMS_POR_COMIDA = 3;

    public AlimentoDietaSeeder(DietaRepository dietaRepository,
                               AlimentoRepository alimentoRepository,
                               AlimentoDietaRepository alimentoDietaRepository) {
        this.dietaRepository = dietaRepository;
        this.alimentoRepository = alimentoRepository;
        this.alimentoDietaRepository = alimentoDietaRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (dietaRepository.count() == 0 || alimentoRepository.count() == 0) {
            log.warn("AlimentoDietaSeeder: no hay dietas o alimentos. Se omite.");
            return;
        }

        List<Dieta> dietas = dietaRepository.findAll();
        List<Alimento> alimentos = alimentoRepository.findAll();

        for (Dieta dieta : dietas) {
            if (dieta == null || dieta.getId() == null) continue;

            if (alimentoDietaRepository.existsByDietaId(dieta.getId())) {
                log.info("AlimentoDietaSeeder: dieta '{}' ya tiene alimentos, se omite.", safe(dieta.getNombre()));
                continue;
            }

            double totalCal = 0, totalP = 0, totalC = 0, totalG = 0;
            int maxGramos = 600;
            final int gramosPorBloque = 50;

            Collections.shuffle(alimentos);

            int desayunoCount = 0, almuerzoCount = 0, meriendaCount = 0, cenaCount = 0;

            for (Alimento alimento : alimentos) {
                if (alimento == null) continue;

                double factor = gramosPorBloque / 100.0;

                // Los getters pueden ser Integer o Double; safe(Number) se encarga.
                double p   = safe(alimento.getProteinas())     * factor;
                double c   = safe(alimento.getCarbohidratos()) * factor;
                double g   = safe(alimento.getGrasas())        * factor;
                double cal = safe(alimento.getCalorias())      * factor;

                boolean cabeEnMacros =
                        totalP + p   <= safe(dieta.getProteinas())       + 10 &&
                                totalC + c   <= safe(dieta.getCarbohidratos())   + 15 &&
                                totalG + g   <= safe(dieta.getGrasas())          + 8  &&
                                totalCal+cal <= safe(dieta.getCaloriasTotales()) + 150;

                if (cabeEnMacros && maxGramos >= gramosPorBloque) {
                    ComidaDelDia comida = guessComidaPorNombre(alimento.getNombre(),
                            desayunoCount, almuerzoCount, meriendaCount, cenaCount);

                    boolean cupo =
                            (comida == ComidaDelDia.DESAYUNO && desayunoCount < MAX_ITEMS_POR_COMIDA) ||
                                    (comida == ComidaDelDia.ALMUERZO  && almuerzoCount  < MAX_ITEMS_POR_COMIDA) ||
                                    (comida == ComidaDelDia.MERIENDA  && meriendaCount  < MAX_ITEMS_POR_COMIDA) ||
                                    (comida == ComidaDelDia.CENA      && cenaCount      < MAX_ITEMS_POR_COMIDA);

                    if (!cupo) continue;

                    switch (comida) {
                        case DESAYUNO -> desayunoCount++;
                        case ALMUERZO -> almuerzoCount++;
                        case MERIENDA -> meriendaCount++;
                        case CENA -> cenaCount++;
                    }

                    AlimentoDieta ad = new AlimentoDieta();
                    ad.setDieta(dieta);
                    ad.setAlimento(alimento);
                    ad.setCantidadGramos(gramosPorBloque);
                    ad.setComidaDelDia(comida);
                    alimentoDietaRepository.save(ad);

                    totalP   += p;
                    totalC   += c;
                    totalG   += g;
                    totalCal += cal;
                    maxGramos -= gramosPorBloque;
                }

                if (totalP >= safe(dieta.getProteinas()) * 0.90 &&
                        totalC >= safe(dieta.getCarbohidratos()) * 0.90 &&
                        totalG >= safe(dieta.getGrasas()) * 0.90 &&
                        totalCal >= safe(dieta.getCaloriasTotales()) * 0.85) {
                    break;
                }
            }

            log.info("✅ Dieta '{}' poblada (≈{} kcal, {} g P, {} g C, {} g G)",
                    safe(dieta.getNombre()),
                    Math.round(totalCal),
                    round1(totalP), round1(totalC), round1(totalG));
        }
    }

    // ---------- helpers ----------

    private static String safe(String s) {
        return (s == null) ? "" : s;
    }

    /** Acepta Integer, Long, Double, etc. y devuelve 0.0 si es null. */
    private static double safe(Number n) {
        return (n == null) ? 0.0 : n.doubleValue();
    }

    private static String round1(double v) {
        return String.format(Locale.US, "%.1f", v);
    }

    private ComidaDelDia guessComidaPorNombre(String nombre,
                                              int desayuno, int almuerzo, int merienda, int cena) {
        String n = (nombre == null ? "" : nombre).toLowerCase(Locale.ROOT);

        boolean contieneBrocoli = n.contains("brócoli") || n.contains("brocoli");
        boolean contieneAtun    = n.contains("atún") || n.contains("atun");
        boolean contieneSalmon  = n.contains("salmón") || n.contains("salmon");

        // DESAYUNO
        if (n.contains("avena") || n.contains("pan") || n.contains("banano") || n.contains("manzana")
                || n.contains("claras") || n.contains("huevo")) {
            return (desayuno < MAX_ITEMS_POR_COMIDA) ? ComidaDelDia.DESAYUNO : ComidaDelDia.MERIENDA;
        }

        // ALMUERZO
        if (n.contains("arroz") || n.contains("quinua") || n.contains("pechuga")
                || n.contains("carne") || contieneBrocoli) {
            return ComidaDelDia.ALMUERZO;
        }

        // MERIENDA
        if (n.contains("almendra") || n.contains("maní") || n.contains("mani")
                || n.contains("aguacate") || n.contains("aceite") || n.contains("manzana") || n.contains("banano")) {
            return ComidaDelDia.MERIENDA;
        }

        // CENA
        if (contieneAtun || contieneSalmon
                || n.contains("espinaca") || n.contains("zanahoria") || contieneBrocoli) {
            return ComidaDelDia.CENA;
        }

        // Por defecto, alternar entre almuerzo y cena
        return (almuerzo <= cena) ? ComidaDelDia.ALMUERZO : ComidaDelDia.CENA;
    }
}
