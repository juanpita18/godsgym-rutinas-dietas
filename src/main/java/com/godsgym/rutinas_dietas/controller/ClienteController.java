package com.godsgym.rutinas_dietas.controller;

import com.godsgym.rutinas_dietas.model.AlimentoDieta;
import com.godsgym.rutinas_dietas.model.DietaCliente;
import com.godsgym.rutinas_dietas.model.RegistroProgreso;
import com.godsgym.rutinas_dietas.model.RutinaCliente;
import com.godsgym.rutinas_dietas.model.Usuario;
import com.godsgym.rutinas_dietas.repository.DietaClienteRepository;
import com.godsgym.rutinas_dietas.repository.RegistroProgresoRepository;
import com.godsgym.rutinas_dietas.repository.RutinaClienteRepository;
import com.godsgym.rutinas_dietas.repository.UsuarioRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Controller
@RequestMapping("/cliente")
public class ClienteController {

    private final UsuarioRepository usuarioRepository;
    private final DietaClienteRepository dietaClienteRepository;
    private final RutinaClienteRepository rutinaClienteRepository;
    private final RegistroProgresoRepository registroProgresoRepository;

    private static final List<String> DIAS_ES = List.of(
            "LUNES", "MARTES", "MIERCOLES", "JUEVES", "VIERNES", "SABADO", "DOMINGO"
    );

    private static final List<String> ORDEN_COMIDAS = List.of("DESAYUNO", "ALMUERZO", "MERIENDA", "CENA");

    public ClienteController(UsuarioRepository usuarioRepository,
                             DietaClienteRepository dietaClienteRepository,
                             RutinaClienteRepository rutinaClienteRepository,
                             RegistroProgresoRepository registroProgresoRepository) {
        this.usuarioRepository = usuarioRepository;
        this.dietaClienteRepository = dietaClienteRepository;
        this.rutinaClienteRepository = rutinaClienteRepository;
        this.registroProgresoRepository = registroProgresoRepository;
    }

    @Transactional(readOnly = true)
    @GetMapping({"", "/"})
    public String home(Authentication auth, Model model) {
        if (auth == null) return "redirect:/login";

        Usuario u = usuarioRepository.findByUsername(auth.getName());
        if (u == null) return "redirect:/login";

        model.addAttribute("usuario", u);

        // ====== Membresía (para alertas / badges en UI) ======
        model.addAttribute("fechaInicioMembresia", u.getFechaInicioMembresia());
        model.addAttribute("estadoMembresia", u.getEstadoMembresia());
        model.addAttribute("cssEstadoMembresia", u.getCssEstadoMembresia());
        model.addAttribute("diasRestantesMembresia", calcularDiasRestantesMembresia(u.getFechaInicioMembresia()));

        // ====== Dieta activa + agrupado ======
        DietaCliente dieta = dietaClienteRepository.findActivaByUsuario(u.getId()).orElse(null);
        model.addAttribute("dieta", dieta);
        model.addAttribute("comidas", agruparComidas(dieta));

        // ====== Rutinas activas L->D + rutina del día ======
        List<RutinaCliente> rutinasSemana = safeList(() -> rutinaClienteRepository.findActivasByUsuario(u.getId()));
        rutinasSemana.sort(Comparator.comparingInt(rc -> orderDia(rc.getDiaSemana())));
        model.addAttribute("rutinasSemana", rutinasSemana);
        model.addAttribute("rutina", pickRutinaDelDia(rutinasSemana));

        // ====== Historiales (si existen) ======
        List<RutinaCliente> rutinasHist = safeList(() -> rutinaClienteRepository.findHistoricasByUsuario(u.getId()));
        model.addAttribute("rutinasHist", rutinasHist);
        model.addAttribute("dietasHist", new ArrayList<>());

        int cantidad = 0;
        try {
            cantidad = registroProgresoRepository.countByUsuarioId(u.getId());
        } catch (Exception ignored) {
        }
        model.addAttribute("registrosCantidad", cantidad);

        return "cliente";
    }

    @Transactional(readOnly = true)
    @GetMapping("/registros")
    public String misRegistros(Authentication auth,
                               @RequestParam(value = "desde", required = false)
                               @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                               @RequestParam(value = "hasta", required = false)
                               @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                               @RequestParam(value = "dia", required = false) String dia,
                               Model model) {

        if (auth == null) return "redirect:/login";

        Usuario u = usuarioRepository.findByUsername(auth.getName());
        if (u == null) return "redirect:/login";
        model.addAttribute("usuario", u);

        // Membresía en pantalla de registros también (por consistencia)
        model.addAttribute("fechaInicioMembresia", u.getFechaInicioMembresia());
        model.addAttribute("estadoMembresia", u.getEstadoMembresia());
        model.addAttribute("cssEstadoMembresia", u.getCssEstadoMembresia());
        model.addAttribute("diasRestantesMembresia", calcularDiasRestantesMembresia(u.getFechaInicioMembresia()));

        // Normalizar rango
        if (desde != null && hasta != null && hasta.isBefore(desde)) {
            LocalDate tmp = desde;
            desde = hasta;
            hasta = tmp;
        }

        // ===== FIX: variables finales para lambda =====
        final LocalDate desdeF = desde;
        final LocalDate hastaF = hasta;

        List<RegistroProgreso> registros =
                safeList(() -> registroProgresoRepository.findFullByUsuarioIdAndFecha(u.getId(), desdeF, hastaF));

        // Completar info faltante por registro (rutina/dieta/objetivo)
        for (RegistroProgreso rp : registros) {
            LocalDate f = rp.getFecha();
            if (f == null) continue;

            if (rp.getRutinaCliente() == null) {
                try {
                    rutinaClienteRepository
                            .findTopByUsuarioIdAndFechaAsignacionLessThanEqualOrderByFechaAsignacionDesc(u.getId(), f)
                            .ifPresent(rp::setRutinaCliente);
                } catch (Exception ignored) {
                }
            }

            if (rp.getDietaCliente() == null) {
                try {
                    dietaClienteRepository
                            .findTopByUsuarioIdAndFechaAsignacionLessThanEqualOrderByFechaAsignacionDesc(u.getId(), f)
                            .ifPresent(rp::setDietaCliente);
                } catch (Exception ignored) {
                }
            }

            if (rp.getObjetivoAlMomento() == null || rp.getObjetivoAlMomento().isBlank()) {
                String obj = null;

                if (rp.getRutinaCliente() != null && rp.getRutinaCliente().getRutina() != null) {
                    obj = rp.getRutinaCliente().getRutina().getTipoObjetivo();
                }
                if (obj == null && rp.getDietaCliente() != null && rp.getDietaCliente().getDieta() != null) {
                    obj = rp.getDietaCliente().getDieta().getTipoObjetivo();
                }
                if (obj == null) obj = u.getObjetivo();

                rp.setObjetivoAlMomento(obj);
            }
        }

        // Rutinas activas (para filtros/visual)
        List<RutinaCliente> rutinasActivas = safeList(() -> rutinaClienteRepository.findActivasByUsuario(u.getId()));
        rutinasActivas.sort(Comparator.comparingInt(rc -> orderDia(rc.getDiaSemana())));
        model.addAttribute("rutinasActivas", rutinasActivas);

        // Comidas por registro (para la vista)
        Map<Long, Map<String, List<AlimentoDieta>>> comidasPorRegistro = new HashMap<>();
        for (RegistroProgreso rp : registros) {
            if (rp.getId() == null) continue;
            DietaCliente dc = rp.getDietaCliente();
            Map<String, List<AlimentoDieta>> comidas = agruparComidas(dc);
            if (comidas != null && !comidas.isEmpty()) comidasPorRegistro.put(rp.getId(), comidas);
        }

        String diaSeleccionado = normalizaDia(dia);

        model.addAttribute("progresos", registros);
        model.addAttribute("registros", registros);
        model.addAttribute("resultadoCantidad", registros.size());

        model.addAttribute("comidasPorRegistro", comidasPorRegistro);
        model.addAttribute("ordenComidas", ORDEN_COMIDAS);

        model.addAttribute("diaSeleccionado", diaSeleccionado);
        model.addAttribute("diasSemana", DIAS_ES);
        model.addAttribute("fDesde", desde);
        model.addAttribute("fHasta", hasta);

        return "cliente-registros";
    }

    // ==========================
    // Helpers
    // ==========================

    private Map<String, List<AlimentoDieta>> agruparComidas(DietaCliente dietaCliente) {
        if (dietaCliente == null || dietaCliente.getDieta() == null || dietaCliente.getDieta().getAlimentos() == null) {
            return Collections.emptyMap();
        }

        List<AlimentoDieta> alimentos = dietaCliente.getDieta().getAlimentos();
        LinkedHashMap<String, List<AlimentoDieta>> comidas = new LinkedHashMap<>();

        for (String key : ORDEN_COMIDAS) {
            List<AlimentoDieta> items = alimentos.stream()
                    .filter(ad -> ad.getComidaDelDia() != null && key.equals(ad.getComidaDelDia().name()))
                    .sorted(Comparator.comparing(ad -> ad.getAlimento() != null ? ad.getAlimento().getNombre() : ""))
                    .toList();
            if (!items.isEmpty()) comidas.put(key, items);
        }

        List<AlimentoDieta> otros = alimentos.stream()
                .filter(ad -> ad.getComidaDelDia() == null || !ORDEN_COMIDAS.contains(ad.getComidaDelDia().name()))
                .sorted(Comparator.comparing(ad -> ad.getAlimento() != null ? ad.getAlimento().getNombre() : ""))
                .toList();
        if (!otros.isEmpty()) comidas.put("OTROS", otros);

        return comidas;
    }

    private RutinaCliente pickRutinaDelDia(List<RutinaCliente> rutinasSemana) {
        if (rutinasSemana == null || rutinasSemana.isEmpty()) return null;
        String hoy = toEs(LocalDate.now().getDayOfWeek());
        for (RutinaCliente rc : rutinasSemana) {
            if (rc.getDiaSemana() != null && rc.getDiaSemana().equalsIgnoreCase(hoy)) return rc;
        }
        return rutinasSemana.get(0);
    }

    private String toEs(DayOfWeek dow) {
        return switch (dow) {
            case MONDAY -> "LUNES";
            case TUESDAY -> "MARTES";
            case WEDNESDAY -> "MIERCOLES";
            case THURSDAY -> "JUEVES";
            case FRIDAY -> "VIERNES";
            case SATURDAY -> "SABADO";
            case SUNDAY -> "DOMINGO";
        };
    }

    private String normalizaDia(String dia) {
        if (dia == null) return null;
        String s = dia.trim().toUpperCase(Locale.ROOT);
        s = s.replace("Á", "A").replace("É", "E").replace("Í", "I").replace("Ó", "O").replace("Ú", "U");
        return s;
    }

    private int orderDia(String dia) {
        if (dia == null) return 99;
        int idx = DIAS_ES.indexOf(dia.toUpperCase(Locale.ROOT));
        return idx < 0 ? 99 : idx;
    }

    private Integer calcularDiasRestantesMembresia(LocalDate inicio) {
        if (inicio == null) return null;
        long transcurridos = ChronoUnit.DAYS.between(inicio, LocalDate.now());
        long restantes = 30 - transcurridos;
        return (int) restantes;
    }

    private <T> List<T> safeList(SupplierList<T> supplier) {
        try {
            List<T> list = supplier.get();
            return list != null ? new ArrayList<>(list) : new ArrayList<>();
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    @FunctionalInterface
    private interface SupplierList<T> {
        List<T> get();
    }
}
