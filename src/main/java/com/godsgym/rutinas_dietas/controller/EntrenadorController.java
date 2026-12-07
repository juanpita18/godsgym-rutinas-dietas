package com.godsgym.rutinas_dietas.controller;

import com.godsgym.rutinas_dietas.model.*;
import com.godsgym.rutinas_dietas.repository.*;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.*;

@Controller
@RequestMapping("/entrenador")
public class EntrenadorController {

    private static final String ROL_CLIENTE = "CLIENTE";
    private final RolRepository rolRepository;

    private final UsuarioRepository usuarioRepository;
    private final RegistroProgresoRepository registroProgresoRepository;
    private final DietaClienteRepository dietaClienteRepository;
    private final RutinaClienteRepository rutinaClienteRepository;
    private final DietaRepository dietaRepository;
    private final RutinaRepository rutinaRepository;
    private final PasswordEncoder passwordEncoder;

    public EntrenadorController(UsuarioRepository usuarioRepository,
                                RegistroProgresoRepository registroProgresoRepository,
                                DietaClienteRepository dietaClienteRepository,
                                RutinaClienteRepository rutinaClienteRepository,
                                DietaRepository dietaRepository,
                                RutinaRepository rutinaRepository,
                                PasswordEncoder passwordEncoder,
                                RolRepository rolRepository) {
        this.usuarioRepository = usuarioRepository;
        this.registroProgresoRepository = registroProgresoRepository;
        this.dietaClienteRepository = dietaClienteRepository;
        this.rutinaClienteRepository = rutinaClienteRepository;
        this.dietaRepository = dietaRepository;
        this.rutinaRepository = rutinaRepository;
        this.passwordEncoder = passwordEncoder;
        this.rolRepository = rolRepository;
    }


    /* ===================== LISTA DE CLIENTES ===================== */
    @GetMapping("/clientes")
    public String listarClientes(@RequestParam(value = "q", required = false) String q,
                                 @RequestParam(value = "estado", required = false, defaultValue = "all") String estado,
                                 @RequestParam(value = "sexo", required = false, defaultValue = "all") String sexo,
                                 Model model) {

        Boolean estadoBool = parseEstado(estado);           // null = todos
        Usuario.Sexo sexoEnum = parseSexo(sexo);            // null = todos

        List<Usuario> clientes = usuarioRepository.buscarClientes(
                ROL_CLIENTE,
                q,
                estadoBool,
                sexoEnum
        );

        model.addAttribute("clientes", clientes);
        model.addAttribute("q", q);
        model.addAttribute("estado", estado);
        model.addAttribute("sexo", sexo);

        // Para armar el dropdown de sexo en la vista si quieres
        model.addAttribute("sexos", List.of("all", "HOMBRE", "MUJER", "OTRO"));

        return "clientes";
    }

    /* ===================== DESTACAR / QUITAR DESTACADO (desde la lista) ===================== */
    @PostMapping("/clientes/{id:\\d+}/destacado/toggle")
    @Transactional
    public String toggleDestacado(@PathVariable Long id,
                                  HttpServletRequest request,
                                  RedirectAttributes ra) {

        // seguridad: que sea CLIENTE
        Usuario u = usuarioRepository.findByIdAndRolNombreRol(id, ROL_CLIENTE);
        if (u == null) {
            ra.addFlashAttribute("error", "Cliente no encontrado.");
            return "redirect:/entrenador/clientes";
        }

        boolean nuevo = !Boolean.TRUE.equals(u.getDestacado());
        u.setDestacado(nuevo);
        usuarioRepository.save(u);

        ra.addFlashAttribute("ok", nuevo ? "Cliente marcado como destacado." : "Cliente quitado de destacados.");
        return redirectBackOrDefault(request, "/entrenador/clientes");
    }

    /* ===================== NUEVO CLIENTE ===================== */
    @GetMapping("/clientes/nuevo")
    public String nuevoClienteForm(Model model) {
        Usuario u = new Usuario();
        u.setActivo(true);
        // u.setDestacado(false); // por defecto ya está en tu modelo
        model.addAttribute("usuario", u);
        model.addAttribute("objetivos", List.of("Pérdida de grasa", "Volumen", "Fuerza", "Mantenimiento"));
        model.addAttribute("sexos", List.of("HOMBRE", "MUJER", "OTRO"));
        return "cliente-form";
    }

    @PostMapping("/clientes/nuevo")
    @Transactional
    public String crearClienteSubmit(@ModelAttribute("usuario") Usuario usuario,
                                     RedirectAttributes ra) {

        // Normalizar inputs
        if (usuario.getUsername() != null) usuario.setUsername(usuario.getUsername().trim());
        if (usuario.getPassword() != null) usuario.setPassword(usuario.getPassword().trim());
        if (usuario.getNombre() != null) usuario.setNombre(usuario.getNombre().trim());
        if (usuario.getObjetivo() != null) usuario.setObjetivo(usuario.getObjetivo().trim());

        // Validación mínima
        if (usuario.getUsername() == null || usuario.getUsername().isBlank()
                || usuario.getPassword() == null || usuario.getPassword().isBlank()) {
            ra.addFlashAttribute("error", "Username y password son obligatorios.");
            return "redirect:/entrenador/clientes/nuevo";
        }

        // Evitar duplicados
        if (usuarioRepository.findByUsername(usuario.getUsername()) != null) {
            ra.addFlashAttribute("error", "Ya existe un usuario con ese username.");
            return "redirect:/entrenador/clientes/nuevo";
        }

        // ✅ Rol CLIENTE obligatorio
        Rol rolCliente = rolRepository.findByNombreRolIgnoreCase(ROL_CLIENTE)
                .orElseThrow(() -> new IllegalStateException(
                        "No existe el rol CLIENTE. Crea el rol en DB o ejecuta el seeder una sola vez."
                ));
        usuario.setRol(rolCliente);

        // ✅ Defaults seguros (por si la vista no manda todo)
        if (usuario.getActivo() == null) usuario.setActivo(true);
        if (usuario.getDestacado() == null) usuario.setDestacado(false);

        if (usuario.getNombre() == null || usuario.getNombre().isBlank()) {
            usuario.setNombre("Sin nombre");
        }
        if (usuario.getSexo() == null) {
            usuario.setSexo(Usuario.Sexo.OTRO);
        }
        if (usuario.getDisponibilidadDias() == null) {
            usuario.setDisponibilidadDias(5);
        }
        if (usuario.getObjetivo() == null || usuario.getObjetivo().isBlank()) {
            usuario.setObjetivo("General");
        }

        // 🔐 Cifrado
        usuario.setPassword(passwordEncoder.encode(usuario.getPassword()));

        // Guardar usuario
        final Usuario u = usuarioRepository.save(usuario);
        LocalDate hoy = LocalDate.now();

        // Dieta por objetivo (si existe)
        pickDietaPorObjetivo(u.getObjetivo()).ifPresent(d -> {
            DietaCliente dc = new DietaCliente();
            dc.setUsuario(u);
            dc.setDieta(d);
            dc.setActiva(true);
            dc.setFechaAsignacion(hoy);
            dietaClienteRepository.save(dc);
        });

        // Rutinas: ROTAR por objetivo (no fijar una sola)
        asignarRutinasSemana(u, hoy, u.getObjetivo(), null);

        // Snapshot de progreso (peso/altura iniciales)
        if (!registroProgresoRepository.existsByUsuarioAndFecha(u, hoy)) {
            RegistroProgreso rp = new RegistroProgreso();
            rp.setUsuario(u);
            rp.setFecha(hoy);
            rp.setObjetivoAlMomento(u.getObjetivo());
            rp.setPesoActual(u.getPeso());
            rp.setAlturaActual(u.getAltura());

            dietaClienteRepository
                    .findTopByUsuarioIdAndFechaAsignacionLessThanEqualOrderByFechaAsignacionDesc(u.getId(), hoy)
                    .ifPresent(rp::setDietaCliente);

            rutinaClienteRepository
                    .findTopByUsuarioIdAndFechaAsignacionLessThanEqualOrderByFechaAsignacionDesc(u.getId(), hoy)
                    .ifPresent(rp::setRutinaCliente);

            registroProgresoRepository.save(rp);
        }

        ra.addFlashAttribute("ok", "Cliente creado correctamente.");
        return "redirect:/entrenador/clientes/" + u.getId();
    }

    /* ===================== DETALLE DEL CLIENTE ===================== */
    @GetMapping("/clientes/{id:\\d+}")
    public String detalleCliente(@PathVariable Long id, Model model, RedirectAttributes ra) {
        Usuario u = usuarioRepository.findByIdAndRolNombreRol(id, ROL_CLIENTE);
        if (u == null) {
            ra.addFlashAttribute("error", "Cliente no encontrado.");
            return "redirect:/entrenador/clientes";
        }

        model.addAttribute("usuario", u);

        List<RegistroProgreso> progresos =
                registroProgresoRepository.findFullByUsuarioIdOrderByFechaDesc(id);
        model.addAttribute("progresos", progresos != null ? progresos : new ArrayList<>());

        DietaCliente dietaActual = dietaClienteRepository.findActivaByUsuario(id).orElse(null);
        model.addAttribute("dietaActual", dietaActual);

        List<RutinaCliente> rutinasSemana = rutinaClienteRepository.findActivasByUsuario(id);
        RutinaCliente rutinaActual = pickRutinaDelDia(rutinasSemana);
        model.addAttribute("rutinaActual", rutinaActual);
        model.addAttribute("rutinasSemana", rutinasSemana);

        model.addAttribute("objetivos", List.of("Pérdida de grasa", "Volumen", "Fuerza", "Mantenimiento"));
        model.addAttribute("dietasTodos", dietaRepository.findAll());
        model.addAttribute("rutinasTodos", rutinaRepository.findAll());
        model.addAttribute("ordenComidas", List.of("DESAYUNO","ALMUERZO","MERIENDA","CENA"));

        return "cliente-detalle";
    }

    /* ====== REGISTROS DEL CLIENTE (vista del ENTRENADOR) ====== */
    @GetMapping("/clientes/{id:\\d+}/registros")
    public String verRegistrosCliente(@PathVariable Long id,
                                      @RequestParam(value = "desde", required = false)
                                      @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                                      @RequestParam(value = "hasta", required = false)
                                      @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                                      Model model,
                                      RedirectAttributes ra) {

        Usuario u = usuarioRepository.findByIdAndRolNombreRol(id, ROL_CLIENTE);
        if (u == null) {
            ra.addFlashAttribute("error", "Cliente no encontrado.");
            return "redirect:/entrenador/clientes";
        }

        if (desde != null && hasta != null && hasta.isBefore(desde)) {
            LocalDate t = desde; desde = hasta; hasta = t;
        }

        List<RegistroProgreso> progresos =
                (desde != null || hasta != null)
                        ? registroProgresoRepository.findFullByUsuarioIdAndFecha(id, desde, hasta)
                        : registroProgresoRepository.findFullByUsuarioIdOrderByFechaDesc(id);

        List<RegistroProgreso> safeList = (progresos != null) ? progresos : new ArrayList<>();

        for (RegistroProgreso rp : safeList) {
            LocalDate f = rp.getFecha();
            if (f == null) continue;

            if (rp.getRutinaCliente() == null) {
                rutinaClienteRepository
                        .findTopByUsuarioIdAndFechaAsignacionLessThanEqualOrderByFechaAsignacionDesc(id, f)
                        .ifPresent(rp::setRutinaCliente);
            }
            if (rp.getDietaCliente() == null) {
                dietaClienteRepository
                        .findTopByUsuarioIdAndFechaAsignacionLessThanEqualOrderByFechaAsignacionDesc(id, f)
                        .ifPresent(rp::setDietaCliente);
            }
            if (rp.getObjetivoAlMomento() == null || rp.getObjetivoAlMomento().isBlank()) {
                rp.setObjetivoAlMomento(u.getObjetivo());
            }
        }

        Map<Long, Map<String, List<AlimentoDieta>>> comidasPorRegistro = new HashMap<>();
        List<String> ordenComidas = List.of("DESAYUNO","ALMUERZO","MERIENDA","CENA");

        for (RegistroProgreso rp : safeList) {
            DietaCliente dc = rp.getDietaCliente();
            if (rp.getId() == null) continue;

            if (dc != null && dc.getDieta() != null && dc.getDieta().getAlimentos() != null) {
                Map<String, List<AlimentoDieta>> comidas = new LinkedHashMap<>();
                for (String key : ordenComidas) {
                    List<AlimentoDieta> items = dc.getDieta().getAlimentos().stream()
                            .filter(ad -> ad.getComidaDelDia() != null && key.equals(ad.getComidaDelDia().name()))
                            .sorted(Comparator.comparing(ad -> ad.getAlimento() != null ? ad.getAlimento().getNombre() : ""))
                            .toList();
                    if (!items.isEmpty()) comidas.put(key, items);
                }

                List<AlimentoDieta> otros = dc.getDieta().getAlimentos().stream()
                        .filter(ad -> ad.getComidaDelDia() == null || !ordenComidas.contains(ad.getComidaDelDia().name()))
                        .sorted(Comparator.comparing(ad -> ad.getAlimento() != null ? ad.getAlimento().getNombre() : ""))
                        .toList();
                if (!otros.isEmpty()) comidas.put("OTROS", otros);

                if (!comidas.isEmpty()) comidasPorRegistro.put(rp.getId(), comidas);
            }
        }

        model.addAttribute("usuario", u);
        model.addAttribute("registros", safeList);
        model.addAttribute("progresos", safeList);
        model.addAttribute("resultadoCantidad", safeList.size());
        model.addAttribute("rutinasActivas", rutinaClienteRepository.findActivasByUsuario(id));
        model.addAttribute("ordenComidas", ordenComidas);
        model.addAttribute("comidasPorRegistro", comidasPorRegistro);
        model.addAttribute("fDesde", desde);
        model.addAttribute("fHasta", hasta);

        return "entrenador-registros";
    }

    /* ============ GUARDAR REGISTRO ============ */
    @PostMapping("/clientes/{id:\\d+}/progreso")
    @Transactional
    public String guardarProgreso(@PathVariable Long id,
                                  @RequestParam("fecha") LocalDate fecha,
                                  @RequestParam(value = "peso", required = false) Double peso,
                                  @RequestParam(value = "altura", required = false) Double altura,
                                  @RequestParam(value = "nuevoObjetivo", required = false) String nuevoObjetivo,
                                  @RequestParam(value = "rutinaId", required = false) Long rutinaId,
                                  @RequestParam(value = "dietaId", required = false) Long dietaId,
                                  RedirectAttributes ra) {

        Usuario u = usuarioRepository.findByIdAndRolNombreRol(id, ROL_CLIENTE);
        if (u == null) {
            ra.addFlashAttribute("error", "Cliente no encontrado.");
            return "redirect:/entrenador/clientes";
        }

        if (registroProgresoRepository.existsByUsuarioAndFecha(u, fecha)) {
            ra.addFlashAttribute("error", "Ya existe un registro para esa fecha.");
            return "redirect:/entrenador/clientes/" + id;
        }

        boolean cambiarObjetivo = nuevoObjetivo != null
                && !nuevoObjetivo.isBlank()
                && (u.getObjetivo() == null || !nuevoObjetivo.equalsIgnoreCase(u.getObjetivo()));

        Optional<Rutina> candidataRutina = (rutinaId != null)
                ? rutinaRepository.findById(rutinaId)
                : pickRutinaPorObjetivo(nuevoObjetivo);

        Optional<Dieta> candidataDieta = (dietaId != null)
                ? dietaRepository.findById(dietaId)
                : pickDietaPorObjetivo(nuevoObjetivo);

        if (cambiarObjetivo) {
            u.setObjetivo(nuevoObjetivo.trim());
            usuarioRepository.save(u);

            if (candidataRutina.isPresent() || candidataDieta.isPresent()) {
                dietaClienteRepository.desactivarActuales(id);
                rutinaClienteRepository.desactivarActuales(id);

                candidataDieta.ifPresent(d -> {
                    DietaCliente dc = new DietaCliente();
                    dc.setUsuario(u);
                    dc.setDieta(d);
                    dc.setActiva(true);
                    dc.setFechaAsignacion(fecha);
                    dietaClienteRepository.save(dc);
                });

                asignarRutinasSemana(u, fecha, nuevoObjetivo,
                        candidataRutina.map(Rutina::getId).orElse(null));
            }
        }

        RutinaCliente rutinaVigente = rutinaClienteRepository
                .findTopByUsuarioIdAndFechaAsignacionLessThanEqualOrderByFechaAsignacionDesc(id, fecha)
                .orElseGet(() -> rutinaClienteRepository
                        .findFirstByUsuarioIdAndActivaTrueOrderByFechaAsignacionDesc(id)
                        .orElse(null));

        DietaCliente dietaVigente = dietaClienteRepository
                .findTopByUsuarioIdAndFechaAsignacionLessThanEqualOrderByFechaAsignacionDesc(id, fecha)
                .orElseGet(() -> dietaClienteRepository
                        .findFirstByUsuarioIdAndActivaTrueOrderByFechaAsignacionDesc(id)
                        .orElse(null));

        RegistroProgreso rp = new RegistroProgreso();
        rp.setUsuario(u);
        rp.setFecha(fecha);
        if (peso != null) rp.setPesoActual(peso);
        if (altura != null) rp.setAlturaActual(altura);
        rp.setObjetivoAlMomento(u.getObjetivo());
        rp.setDietaCliente(dietaVigente);
        rp.setRutinaCliente(rutinaVigente);

        registroProgresoRepository.save(rp);

        ra.addFlashAttribute("ok", "Registro guardado correctamente.");
        return "redirect:/entrenador/clientes/" + id;
    }

    /* ===================== EDITAR CLIENTE ===================== */
    @GetMapping("/clientes/{id:\\d+}/editar")
    public String editarClienteForm(@PathVariable Long id, Model model, RedirectAttributes ra) {
        Usuario u = usuarioRepository.findByIdAndRolNombreRol(id, ROL_CLIENTE);
        if (u == null) {
            ra.addFlashAttribute("error", "Cliente no encontrado.");
            return "redirect:/entrenador/clientes";
        }

        model.addAttribute("usuario", u);
        model.addAttribute("objetivos", List.of("Pérdida de grasa", "Volumen", "Fuerza", "Mantenimiento"));
        model.addAttribute("sexos", List.of("HOMBRE", "MUJER", "OTRO"));
        return "cliente-form";
    }

    @PostMapping("/clientes/{id:\\d+}/editar")
    @Transactional
    public String editarClienteSubmit(@PathVariable Long id,
                                      @RequestParam(value = "nombre", required = false) String nombre,
                                      @RequestParam(value = "objetivo", required = false) String objetivo,
                                      @RequestParam(value = "disponibilidadDias", required = false) Integer disponibilidadDias,
                                      @RequestParam(value = "fechaNacimiento", required = false)
                                      @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaNacimiento,
                                      @RequestParam(value = "altura", required = false) Double altura,
                                      @RequestParam(value = "peso", required = false) Double peso,
                                      @RequestParam(value = "activo", required = false) Boolean activo,
                                      @RequestParam(value = "destacado", required = false) Boolean destacado,
                                      @RequestParam(value = "sexo", required = false) Usuario.Sexo sexo,
                                      RedirectAttributes ra) {

        Usuario u = usuarioRepository.findByIdAndRolNombreRol(id, ROL_CLIENTE);
        if (u == null) {
            ra.addFlashAttribute("error", "Cliente no encontrado.");
            return "redirect:/entrenador/clientes";
        }

        if (nombre != null) u.setNombre(nombre.trim());
        if (objetivo != null && !objetivo.isBlank()) u.setObjetivo(objetivo.trim());
        if (disponibilidadDias != null) u.setDisponibilidadDias(disponibilidadDias);
        if (fechaNacimiento != null) u.setFechaNacimiento(fechaNacimiento);
        if (altura != null) u.setAltura(altura);
        if (peso != null) u.setPeso(peso);
        u.setActivo(Boolean.TRUE.equals(activo));

        if (destacado != null) u.setDestacado(destacado);
        if (sexo != null) u.setSexo(sexo);

        usuarioRepository.save(u);

        ra.addFlashAttribute("ok", "Datos del cliente actualizados.");
        return "redirect:/entrenador/clientes/" + id;
    }

    /* ===================== OCULTAR / RESTAURAR ===================== */
    @PostMapping("/clientes/{id:\\d+}/eliminar")
    @Transactional
    public String ocultarCliente(@PathVariable Long id, RedirectAttributes ra) {
        return cambiarEstadoCliente(id, false, ra);
    }

    @PostMapping("/clientes/{id:\\d+}/restaurar")
    @Transactional
    public String restaurarCliente(@PathVariable Long id, RedirectAttributes ra) {
        return cambiarEstadoCliente(id, true, ra);
    }

    @GetMapping("/clientes/{id:\\d+}/restaurar")
    @Transactional
    public String restaurarClienteGet(@PathVariable Long id, RedirectAttributes ra) {
        return cambiarEstadoCliente(id, true, ra);
    }

    private String cambiarEstadoCliente(Long id, boolean activar, RedirectAttributes ra) {
        Usuario u = usuarioRepository.findByIdAndRolNombreRol(id, ROL_CLIENTE);
        if (u == null) {
            ra.addFlashAttribute("error", "Cliente no encontrado.");
            return "redirect:/entrenador/clientes";
        }

        Boolean estadoActual = u.getActivo();
        if (estadoActual != null && estadoActual == activar) {
            ra.addFlashAttribute("ok", activar ? "El cliente ya estaba activo." : "El cliente ya estaba oculto.");
            return "redirect:/entrenador/clientes";
        }

        u.setActivo(activar);
        usuarioRepository.save(u);

        ra.addFlashAttribute("ok", activar ? "Cliente restaurado." : "Cliente ocultado.");
        return "redirect:/entrenador/clientes";
    }

    /* ===================== HELPERS ===================== */

    private Boolean parseEstado(String estado) {
        if (estado == null) return null;
        return switch (estado.toLowerCase(Locale.ROOT)) {
            case "active" -> Boolean.TRUE;
            case "hidden" -> Boolean.FALSE;
            default -> null; // all
        };
    }

    private Usuario.Sexo parseSexo(String sexo) {
        if (sexo == null) return null;
        String s = sexo.trim().toUpperCase(Locale.ROOT);
        if (s.equals("ALL") || s.isBlank()) return null;
        try {
            return Usuario.Sexo.valueOf(s);
        } catch (Exception e) {
            return null;
        }
    }

    private String redirectBackOrDefault(HttpServletRequest request, String fallback) {
        String ref = request.getHeader("Referer");
        if (ref != null && !ref.isBlank()) return "redirect:" + ref;
        return "redirect:" + fallback;
    }

    private String categoria(String objetivo) {
        if (objetivo == null) return null;
        String o = objetivo.toLowerCase(Locale.ROOT);
        if (o.contains("vol") || o.contains("ganan") || o.contains("masa") || o.contains("hipertro")) return "volumen";
        if (o.contains("fuer")) return "fuerza";
        if (o.contains("defin") || o.contains("pérdi") || o.contains("perdi") || o.contains("grasa") || o.contains("cut"))
            return "definicion";
        if (o.contains("mant")) return "mantenimiento";
        return o;
    }

    private Optional<Rutina> pickRutinaPorObjetivo(String objetivo) {
        if (objetivo == null || objetivo.isBlank()) return Optional.empty();

        Optional<Rutina> exact = rutinaRepository.findFirstByTipoObjetivoIgnoreCase(objetivo);
        if (exact.isPresent()) return exact;

        String cat = categoria(objetivo);
        List<Rutina> all = rutinaRepository.findAll();
        for (Rutina r : all) {
            String rt = r.getTipoObjetivo();
            if (rt != null && categoria(rt).equals(cat)) return Optional.of(r);
        }

        String oLower = objetivo.toLowerCase(Locale.ROOT);
        for (Rutina r : all) {
            String rt = r.getTipoObjetivo();
            if (rt != null && rt.toLowerCase(Locale.ROOT).contains(oLower)) return Optional.of(r);
        }
        return Optional.empty();
    }

    private Optional<Dieta> pickDietaPorObjetivo(String objetivo) {
        if (objetivo == null || objetivo.isBlank()) return Optional.empty();

        Optional<Dieta> exact = dietaRepository.findFirstByTipoObjetivoIgnoreCase(objetivo);
        if (exact.isPresent()) return exact;

        String cat = categoria(objetivo);
        List<Dieta> all = dietaRepository.findAll();
        for (Dieta d : all) {
            String dt = d.getTipoObjetivo();
            if (dt != null && categoria(dt).equals(cat)) return Optional.of(d);
        }

        String oLower = objetivo.toLowerCase(Locale.ROOT);
        for (Dieta d : all) {
            String dt = d.getTipoObjetivo();
            if (dt != null && dt.toLowerCase(Locale.ROOT).contains(oLower)) return Optional.of(d);
        }
        return Optional.empty();
    }

    private RutinaCliente pickRutinaDelDia(List<RutinaCliente> rutinasSemana) {
        if (rutinasSemana == null || rutinasSemana.isEmpty()) return null;

        String hoy = switch (LocalDate.now().getDayOfWeek()) {
            case MONDAY -> "LUNES";
            case TUESDAY -> "MARTES";
            case WEDNESDAY -> "MIERCOLES";
            case THURSDAY -> "JUEVES";
            case FRIDAY -> "VIERNES";
            case SATURDAY -> "SABADO";
            case SUNDAY -> "DOMINGO";
        };

        for (RutinaCliente rc : rutinasSemana) {
            if (rc.getDiaSemana() != null && rc.getDiaSemana().equalsIgnoreCase(hoy)) return rc;
        }
        return rutinasSemana.get(0);
    }

    /** Crea plan semanal con N días rotando por objetivo. Si llega rutinaId, la prioriza al inicio. */
    private void asignarRutinasSemana(Usuario u, LocalDate fecha, String objetivo, Long rutinaId) {
        int n = (u.getDisponibilidadDias() != null)
                ? Math.max(1, Math.min(7, u.getDisponibilidadDias()))
                : 3;

        List<Rutina> pool = rutinaRepository.findByTipoObjetivoIgnoreCase(objetivo);
        if (pool == null || pool.isEmpty()) pool = rutinaRepository.findAll();
        if (pool.isEmpty()) return;

        if (rutinaId != null) {
            final Long preferida = rutinaId;
            pool.sort(Comparator.comparing(r -> !Objects.equals(r.getId(), preferida)));
        }

        List<String> dias = List.of("LUNES","MARTES","MIERCOLES","JUEVES","VIERNES","SABADO","DOMINGO");

        for (int i = 0; i < n && i < dias.size(); i++) {
            Rutina r = pool.get(i % pool.size());

            RutinaCliente rc = new RutinaCliente();
            rc.setUsuario(u);
            rc.setRutina(r);
            rc.setActiva(true);
            rc.setFechaAsignacion(fecha);
            rc.setDiaSemana(dias.get(i));
            rutinaClienteRepository.save(rc);
        }
    }
}
