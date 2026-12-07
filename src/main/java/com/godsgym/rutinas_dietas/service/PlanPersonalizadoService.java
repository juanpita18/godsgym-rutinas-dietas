package com.godsgym.rutinas_dietas.service;

import com.godsgym.rutinas_dietas.model.*;
import com.godsgym.rutinas_dietas.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Period;
import java.util.*;

@Service
public class PlanPersonalizadoService {

    private final DietaRepository dietaRepo;
    private final DietaClienteRepository dietaCliRepo;
    private final AlimentoRepository alimentoRepo;
    private final RutinaRepository rutinaRepo;
    private final RutinaClienteRepository rutinaCliRepo;

    public PlanPersonalizadoService(DietaRepository dietaRepo,
                                    DietaClienteRepository dietaCliRepo,
                                    AlimentoRepository alimentoRepo,
                                    RutinaRepository rutinaRepo,
                                    RutinaClienteRepository rutinaCliRepo) {
        this.dietaRepo = dietaRepo;
        this.dietaCliRepo = dietaCliRepo;
        this.alimentoRepo = alimentoRepo;
        this.rutinaRepo = rutinaRepo;
        this.rutinaCliRepo = rutinaCliRepo;
    }

    /* ======= Helpers internos ======= */

    private static final class Per100 {
        final double p, c, f, kcal;
        Per100(double p, double c, double f) {
            this.p = Math.max(0, p);
            this.c = Math.max(0, c);
            this.f = Math.max(0, f);
            this.kcal = this.p * 4 + this.c * 4 + this.f * 9; // 4/4/9
        }
    }

    private double safe(Double v) { return v != null ? v : 0.0; }
    private String n(Alimento a) { return a.getNombre() == null ? "" : a.getNombre().toLowerCase(Locale.ROOT); }

    /** Normaliza a por-100g. Para aceites ajusta a 100 g de grasa. */
    private Per100 normPer100(Alimento a) {
        String name = n(a);
        double p = safe(a.getProteinas());
        double c = safe(a.getCarbohidratos());
        double f = safe(a.getGrasas());

        if (name.contains("aceite") || name.contains("oil") ||
                name.contains("ghee") || name.contains("manteca") ||
                name.contains("mantequilla de mani") || name.contains("mantequilla de maní") ||
                name.contains("mantequilla de cacahuate")) {
            if (f <= 20) { // típico dato por cucharada
                f = 100; p = 0; c = 0;
            }
            return new Per100(p, c, f);
        }
        return new Per100(p, c, f);
    }

    private boolean isOilLike(Alimento a) {
        String name = n(a);
        return name.contains("aceite") || name.contains("oil") ||
                name.contains("ghee") || name.contains("manteca") ||
                name.contains("mantequilla de mani") || name.contains("mantequilla de maní") ||
                name.contains("mantequilla de cacahuate");
    }

    private int clampToStep(double grams, int min, int max, int step) {
        if (Double.isNaN(grams) || Double.isInfinite(grams)) return 0;
        int g = (int) Math.round(grams / step) * step;
        if (g < min) g = min;
        if (g > max) g = max;
        return g;
    }

    private Alimento pickByNames(List<String> names) {
        for (String n : names) {
            List<Alimento> list = alimentoRepo.findByNombreContainingIgnoreCase(n);
            if (!list.isEmpty()) return list.get(0);
        }
        return null;
    }

    private Alimento pickProtein() {
        Alimento byName = pickByNames(List.of("pechuga","pollo","atun","pavo","tilapia","clara","lomo"));
        if (byName != null) return byName;
        return alimentoRepo.findAll().stream()
                .max(Comparator.comparingDouble(a -> safe(a.getProteinas())))
                .orElse(null);
    }

    private Alimento pickCarb() {
        Alimento byName = pickByNames(List.of("arroz","avena","pasta","pan","quinoa","papa","batata"));
        if (byName != null) return byName;
        return alimentoRepo.findAll().stream()
                .max(Comparator.comparingDouble(a -> safe(a.getCarbohidratos())))
                .orElse(null);
    }

    private Alimento pickFat() {
        Alimento byName = pickByNames(List.of("aceite","aguacate","almendra","nuez","mani","mantequilla de mani","oliva","ghee","manteca"));
        if (byName != null) return byName;
        return alimentoRepo.findAll().stream()
                .max(Comparator.comparingDouble(a -> safe(a.getGrasas())))
                .orElse(null);
    }

    @FunctionalInterface
    private interface TriConsumer<A, B, C> { void accept(A a, B b, C c); }

    /* ================= DIETA ================= */
    @Transactional
    public DietaCliente generarYAsignarDietaPersonalizada(Usuario u, String objetivo, LocalDate fecha) {

        // 0) Asegurar que existan alimentos base (auto-seed)
        seedAlimentosSiFaltan();

        // 1) Datos base
        double peso = u.getPeso() != null ? u.getPeso() : 70.0;                 // kg
        double alturaCm = (u.getAltura() != null ? u.getAltura() : 1.70) * 100; // m->cm
        int edad = 30;
        if (u.getFechaNacimiento() != null) {
            edad = Math.max(14, Period.between(u.getFechaNacimiento(), LocalDate.now()).getYears());
        }

        // 2) BMR (Mifflin-St Jeor)
        double bmr = 10 * peso + 6.25 * alturaCm - 5 * edad;

        // 3) FA por días/semana
        int dias = u.getDisponibilidadDias() != null ? u.getDisponibilidadDias() : 3;
        double fa = (dias <= 0) ? 1.2 : (dias <= 2) ? 1.375 : (dias <= 4) ? 1.55 : (dias <= 6) ? 1.725 : 1.9;

        double tdee = bmr * fa;

        // 4) Objetivo y macros
        objetivo = (objetivo != null ? objetivo.trim() : "Mantenimiento");
        double kcalTarget, gProtKg, pctFat;

        switch (objetivo.toLowerCase(Locale.ROOT)) {
            case "pérdida de grasa", "perdida de grasa", "definición", "definicion" -> {
                kcalTarget = tdee * 0.85;
                gProtKg = 2.0;
                pctFat = 0.25;
            }
            case "volumen", "ganancia" -> {
                kcalTarget = tdee * 1.10;
                gProtKg = 1.8;
                pctFat = 0.25;
            }
            case "fuerza" -> {
                kcalTarget = tdee * 1.05;
                gProtKg = 2.2;
                pctFat = 0.30;
            }
            default -> {
                kcalTarget = tdee;
                gProtKg = 1.6;
                pctFat = 0.25;
            }
        }

        int kcalObj = (int) Math.round(kcalTarget);
        int pObj = (int) Math.round(gProtKg * peso);
        int fObj = (int) Math.round((kcalTarget * pctFat) / 9.0);
        int cObj = (int) Math.max(0, Math.round((kcalTarget - (pObj * 4.0) - (fObj * 9.0)) / 4.0));

        // 5) Alimentos base
        Alimento prot = pickProtein();
        Alimento carb = pickCarb();
        Alimento fat  = pickFat();
        Alimento fruta   = pickByNames(List.of("banano","banana","manzana","pera"));
        if (fruta == null) fruta = carb;
        Alimento vegetal = pickByNames(List.of("brócoli","brocoli","zanahoria","ensalada","tomate"));
        if (vegetal == null) vegetal = carb;

        // Fallback crítico: si aún faltara algo, crear dieta mínima para no romper
        if (prot == null || carb == null || fat == null) {
            Dieta dMin = new Dieta();
            dMin.setNombre("Personalizada " + objetivo + " (" + fecha + ")");
            dMin.setTipoObjetivo(objetivo);
            dMin.setCaloriasTotales(kcalObj);
            dMin.setProteinas(pObj);
            dMin.setCarbohidratos(cObj);
            dMin.setGrasas(fObj);
            dMin.setAlimentos(new ArrayList<>());
            Dieta saved = dietaRepo.save(dMin);

            dietaCliRepo.desactivarActuales(u.getId());
            DietaCliente dc = new DietaCliente();
            dc.setUsuario(u);
            dc.setDieta(saved);
            dc.setActiva(true);
            dc.setFechaAsignacion(fecha);
            return dietaCliRepo.save(dc);
        }

        // 6) Distribución por comidas
        record Meal(String nombre, ComidaDelDia key, double p, double c, double f) {}
        List<Meal> meals = List.of(
                new Meal("DESAYUNO", ComidaDelDia.DESAYUNO, 0.25, 0.25, 0.20),
                new Meal("ALMUERZO", ComidaDelDia.ALMUERZO, 0.35, 0.40, 0.30),
                new Meal("MERIENDA", ComidaDelDia.MERIENDA, 0.15, 0.15, 0.10),
                new Meal("CENA",     ComidaDelDia.CENA,     0.25, 0.20, 0.40)
        );

        Dieta d = new Dieta();
        d.setNombre("Personalizada " + objetivo + " (" + fecha + ")");
        d.setTipoObjetivo(objetivo);
        d.setCaloriasTotales(kcalObj);
        d.setProteinas(pObj);
        d.setCarbohidratos(cObj);
        d.setGrasas(fObj);
        d.setAlimentos(new ArrayList<>());

        TriConsumer<Alimento, Integer, ComidaDelDia> add = (alimento, gramos, comida) -> {
            if (alimento == null || gramos == null || gramos <= 0) return;
            AlimentoDieta ad = new AlimentoDieta();
            ad.setDieta(d);
            ad.setAlimento(alimento);
            ad.setCantidadGramos(gramos);
            ad.setComidaDelDia(comida);
            d.getAlimentos().add(ad);
        };

        // Normalizar per-100g
        Per100 P = normPer100(prot);
        Per100 C = normPer100(carb);
        Per100 F = normPer100(fat);
        Per100 FR = fruta != null ? normPer100(fruta) : new Per100(0,0,0);
        Per100 VG = vegetal != null ? normPer100(vegetal) : new Per100(0,0,0);

        for (Meal m : meals) {
            double pMeal = pObj * m.p();
            double cMeal = cObj * m.c();
            double fMeal = fObj * m.f();

            int gFruta = 0, gVeg = 0, gProt = 0, gCarb = 0, gFat = 0;

            // a) fruta/veg fijos (100 g) y restar su aporte
            if (m.key() == ComidaDelDia.DESAYUNO || m.key() == ComidaDelDia.MERIENDA) {
                gFruta = 100;
                pMeal -= (FR.p * gFruta / 100.0);
                cMeal -= (FR.c * gFruta / 100.0);
                fMeal -= (FR.f * gFruta / 100.0);
            }
            if (m.key() == ComidaDelDia.ALMUERZO || m.key() == ComidaDelDia.CENA) {
                gVeg = 100;
                pMeal -= (VG.p * gVeg / 100.0);
                cMeal -= (VG.c * gVeg / 100.0);
                fMeal -= (VG.f * gVeg / 100.0);
            }
            pMeal = Math.max(0, pMeal); cMeal = Math.max(0, cMeal); fMeal = Math.max(0, fMeal);

            // b) proteína
            if (P.p > 0) {
                gProt = clampToStep(pMeal * 100.0 / P.p, 0, 400, 10);
                double pGot = P.p * gProt / 100.0;
                double cInc = P.c * gProt / 100.0;
                double fInc = P.f * gProt / 100.0;
                pMeal = Math.max(0, pMeal - pGot);
                cMeal = Math.max(0, cMeal - cInc);
                fMeal = Math.max(0, fMeal - fInc);
            }

            // c) carbohidrato
            if (C.c > 0) {
                gCarb = clampToStep(cMeal * 100.0 / C.c, 0, 400, 10);
                double pInc = C.p * gCarb / 100.0;
                double cGot = C.c * gCarb / 100.0;
                double fInc = C.f * gCarb / 100.0;
                pMeal = Math.max(0, pMeal - pInc);
                cMeal = Math.max(0, cMeal - cGot);
                fMeal = Math.max(0, fMeal - fInc);
            }

            // d) grasa (tope por comida si es aceite)
            int fatMaxPerMeal = isOilLike(fat) ? 30 : 400;
            if (F.f > 0) {
                gFat = clampToStep(fMeal * 100.0 / F.f, 0, fatMaxPerMeal, 10);
                double pInc = F.p * gFat / 100.0;
                double cInc = F.c * gFat / 100.0;
                double fGot = F.f * gFat / 100.0;
                pMeal = Math.max(0, pMeal - pInc);
                cMeal = Math.max(0, cMeal - cInc);
                fMeal = Math.max(0, fMeal - fGot);
            }

            // e) Agregar
            if (gFruta > 0 && (m.key() == ComidaDelDia.DESAYUNO || m.key() == ComidaDelDia.MERIENDA)) add.accept(fruta, gFruta, m.key());
            if (gVeg > 0 && (m.key() == ComidaDelDia.ALMUERZO || m.key() == ComidaDelDia.CENA)) add.accept(vegetal, gVeg, m.key());
            if (gProt > 0) add.accept(prot, gProt, m.key());
            if (gCarb > 0) add.accept(carb, gCarb, m.key());
            if (gFat  > 0) add.accept(fat,  gFat,  m.key());
        }

        // 7) Recalcular macros/kcal REALES usando 4/4/9
        int totalP = 0, totalC = 0, totalF = 0, totalKcal = 0;
        for (AlimentoDieta ad : d.getAlimentos()) {
            Alimento a = ad.getAlimento();
            Per100 A = normPer100(a);
            double mult = ad.getCantidadGramos() / 100.0;

            int p = (int)Math.round(A.p * mult);
            int c = (int)Math.round(A.c * mult);
            int f = (int)Math.round(A.f * mult);
            int kcal = (int)Math.round(A.kcal * mult);

            totalP += p; totalC += c; totalF += f; totalKcal += kcal;
        }
        d.setProteinas(totalP);
        d.setCarbohidratos(totalC);
        d.setGrasas(totalF);
        d.setCaloriasTotales(totalKcal);

        // 8) Persistir
        Dieta saved = dietaRepo.save(d);

        dietaCliRepo.desactivarActuales(u.getId());

        DietaCliente dc = new DietaCliente();
        dc.setUsuario(u);
        dc.setDieta(saved);
        dc.setActiva(true);
        dc.setFechaAsignacion(fecha);

        return dietaCliRepo.save(dc);
    }

    /* ================= RUTINAS (opcional) ================= */
    @Transactional
    public List<RutinaCliente> asignarRutinasSemana(Usuario u, String objetivo, LocalDate fecha) {
        int n = (u.getDisponibilidadDias() != null)
                ? Math.max(1, Math.min(7, u.getDisponibilidadDias()))
                : 3;

        List<Rutina> pool = rutinaRepo.findByTipoObjetivoIgnoreCaseOrderByIdAsc(objetivo);
        if (pool == null || pool.isEmpty()) pool = rutinaRepo.findAll();
        if (pool.isEmpty()) return List.of();

        List<String> dias = List.of("LUNES","MARTES","MIERCOLES","JUEVES","VIERNES","SABADO","DOMINGO");

        rutinaCliRepo.desactivarActuales(u.getId());

        List<RutinaCliente> creadas = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            Rutina r = pool.get(i % pool.size());

            RutinaCliente rc = new RutinaCliente();
            rc.setUsuario(u);
            rc.setRutina(r);
            rc.setActiva(true);
            rc.setFechaAsignacion(fecha);
            rc.setDiaSemana(dias.get(i));

            creadas.add(rutinaCliRepo.save(rc));
        }
        return creadas;
    }

    /* ===== Seed mínimo de alimentos (evita crash con BD vacía) ===== */
    private void seedAlimentosSiFaltan() {
        if (alimentoRepo.findAll().size() >= 5) return;

        Map<String, Alimento> byName = new HashMap<>();
        alimentoRepo.findAll().forEach(a -> byName.put(n(a), a));

        Object[][] base = {
                {"Pechuga de pollo", 165.0, 31.0, 0.0, 3.6},
                {"Arroz blanco cocido", 130.0, 2.4, 28.0, 0.3},
                {"Aceite de oliva", 884.0, 0.0, 0.0, 100.0},
                {"Banano", 89.0, 1.1, 23.0, 0.3},
                {"Brócoli", 34.0, 2.8, 7.0, 0.4},
                {"Avena", 389.0, 17.0, 66.0, 7.0},
                {"Pan integral", 247.0, 13.0, 41.0, 4.2},
        };

        List<Alimento> toInsert = new ArrayList<>();
        for (Object[] row : base) {
            String nombre = ((String) row[0]).toLowerCase(Locale.ROOT);
            if (!byName.containsKey(nombre)) {
                Alimento a = new Alimento();
                a.setNombre((String) row[0]);
                a.setCalorias((Double) row[1]);
                a.setProteinas((Double) row[2]);
                a.setCarbohidratos((Double) row[3]);
                a.setGrasas((Double) row[4]);
                toInsert.add(a);
            }
        }
        if (!toInsert.isEmpty()) alimentoRepo.saveAll(toInsert);
    }
}
