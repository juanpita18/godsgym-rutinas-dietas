package com.godsgym.rutinas_dietas.service;

import com.godsgym.rutinas_dietas.model.*;
import com.godsgym.rutinas_dietas.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class ProgressService {

    private final UsuarioRepository usuarioRepo;
    private final RegistroProgresoRepository registroRepo;
    private final RutinaClienteRepository rutinaCliRepo;
    private final DietaClienteRepository dietaCliRepo;
    private final RutinaRepository rutinaRepo;
    private final DietaRepository dietaRepo;
    private final PlanPersonalizadoService planService; // <-- NUEVO

    public ProgressService(UsuarioRepository usuarioRepo,
                           RegistroProgresoRepository registroRepo,
                           RutinaClienteRepository rutinaCliRepo,
                           DietaClienteRepository dietaCliRepo,
                           RutinaRepository rutinaRepo,
                           DietaRepository dietaRepo,
                           PlanPersonalizadoService planService) {
        this.usuarioRepo = usuarioRepo;
        this.registroRepo = registroRepo;
        this.rutinaCliRepo = rutinaCliRepo;
        this.dietaCliRepo = dietaCliRepo;
        this.rutinaRepo = rutinaRepo;
        this.dietaRepo = dietaRepo;
        this.planService = planService;
    }

    /* ============================================================
       Helpers internos
       ============================================================ */

    /** Devuelve la DietaCliente activa más reciente (o null si no existe). */
    private DietaCliente dietaActiva(Long usuarioId) {
        return dietaCliRepo.findFirstByUsuarioIdAndActivaTrueOrderByFechaAsignacionDesc(usuarioId).orElse(null);
    }

    /** Asegura que exista una DietaCliente personalizada activa para la fecha dada. */
    private DietaCliente asegurarDietaPersonalizadaActiva(Usuario u, LocalDate fecha, String objetivo) {
        DietaCliente activa = dietaActiva(u.getId());
        if (activa != null) return activa;

        // No hay activa -> generar personalizada para el objetivo actual
        if (objetivo == null || objetivo.isBlank()) {
            objetivo = (u.getObjetivo() != null) ? u.getObjetivo() : "Mantenimiento";
        }
        return planService.generarYAsignarDietaPersonalizada(u, objetivo, fecha);
    }

    /** Genera una nueva dieta personalizada para el nuevo objetivo (desactiva la anterior). */
    private DietaCliente regenerarDietaPorObjetivo(Usuario u, LocalDate fecha, String nuevoObjetivo) {
        dietaCliRepo.desactivarActuales(u.getId());
        return planService.generarYAsignarDietaPersonalizada(u, nuevoObjetivo, fecha);
    }

    /* ============================================================
       Asegurar asignaciones mínimas
       ============================================================ */

    /**
     * Asegura que el usuario tenga:
     *  - al menos una RutinaCliente activa (elige por objetivo o cualquiera),
     *  - una DietaCliente **personalizada** activa (no seed).
     */
    @Transactional
    public void asegurarAsignaciones(Long usuarioId) {
        Usuario u = usuarioRepo.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        // Rutina: si no hay activa, asignamos una base
        if (rutinaCliRepo.findFirstByUsuarioIdAndActivaTrueOrderByFechaAsignacionDesc(usuarioId).isEmpty()) {
            Rutina base = rutinaRepo.findFirstByTipoObjetivoIgnoreCase(u.getObjetivo())
                    .orElseGet(() -> rutinaRepo.findAll().stream().findFirst().orElse(null));
            if (base != null) {
                RutinaCliente rc = new RutinaCliente();
                rc.setUsuario(u);
                rc.setRutina(base);
                rc.setActiva(true);
                rc.setFechaAsignacion(LocalDate.now());
                rutinaCliRepo.save(rc);
            }
        }

        // Dieta: si no hay activa, GENERAMOS PERSONALIZADA (no tomamos seed)
        asegurarDietaPersonalizadaActiva(u, LocalDate.now(),
                (u.getObjetivo() != null ? u.getObjetivo() : "Mantenimiento"));
    }

    /* ============================================================
       Registrar progreso (no cambia objetivo)
       ============================================================ */
    @Transactional
    public RegistroProgreso registrarProgreso(Long usuarioId, LocalDate fecha, Double peso, Double altura) {
        Usuario usuario = usuarioRepo.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        if (fecha == null) fecha = LocalDate.now();

        if (registroRepo.existsByUsuarioAndFecha(usuario, fecha)) {
            throw new IllegalStateException("Ya existe un registro para esa fecha.");
        }

        // Asegurar dieta personalizada activa (si no hay, se genera ahora)
        DietaCliente dieta = asegurarDietaPersonalizadaActiva(usuario, fecha, usuario.getObjetivo());

        // Rutina vigente a la fecha (o activa más reciente)
        RutinaCliente rutina = rutinaCliRepo
                .findTopByUsuarioIdAndFechaAsignacionLessThanEqualOrderByFechaAsignacionDesc(usuarioId, fecha)
                .orElseGet(() -> rutinaCliRepo
                        .findFirstByUsuarioIdAndActivaTrueOrderByFechaAsignacionDesc(usuarioId)
                        .orElse(null));

        RegistroProgreso rp = new RegistroProgreso();
        rp.setUsuario(usuario);
        rp.setFecha(fecha);
        if (peso != null)   rp.setPesoActual(peso);
        if (altura != null) rp.setAlturaActual(altura);
        rp.setRutinaCliente(rutina);
        rp.setDietaCliente(dieta);
        rp.setObjetivoAlMomento(usuario.getObjetivo());

        return registroRepo.save(rp);
    }

    /* ============================================================
       Registrar progreso con posible cambio de objetivo
       ============================================================ */
    @Transactional
    public RegistroProgreso registrarProgresoConPosibleCambioObjetivo(
            Long usuarioId, LocalDate fecha, Double peso, Double altura,
            String nuevoObjetivo, Long rutinaId, Long dietaId
    ) {
        Usuario usuario = usuarioRepo.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        if (fecha == null) fecha = LocalDate.now();

        if (registroRepo.existsByUsuarioAndFecha(usuario, fecha)) {
            throw new IllegalStateException("Ya existe un registro para esa fecha.");
        }

        boolean cambiarObjetivo = nuevoObjetivo != null
                && !nuevoObjetivo.isBlank()
                && (usuario.getObjetivo() == null
                || !nuevoObjetivo.equalsIgnoreCase(usuario.getObjetivo()));

        RutinaCliente rutinaAsignada;
        DietaCliente dietaAsignada;

        if (cambiarObjetivo) {
            // 1) actualizar objetivo del usuario
            usuario.setObjetivo(nuevoObjetivo);
            usuarioRepo.save(usuario);

            // 2) desactivar asignaciones anteriores
            rutinaCliRepo.desactivarActuales(usuarioId);
            dietaCliRepo.desactivarActuales(usuarioId);

            // 3) RUTINA: toma seleccionada o por objetivo
            Rutina baseR = (rutinaId != null)
                    ? rutinaRepo.findById(rutinaId)
                    .orElseThrow(() -> new IllegalArgumentException("Rutina seleccionada no existe"))
                    : rutinaRepo.findFirstByTipoObjetivoIgnoreCase(nuevoObjetivo)
                    .orElseThrow(() -> new IllegalStateException("No hay rutinas para el objetivo: " + nuevoObjetivo));

            RutinaCliente rc = new RutinaCliente();
            rc.setUsuario(usuario);
            rc.setRutina(baseR);
            rc.setFechaAsignacion(fecha);
            rc.setActiva(true);
            rutinaAsignada = rutinaCliRepo.save(rc);

            // 4) DIETA: **ignorar dietaId** si proviene de seed y GENERAR personalizada
            if (dietaId != null) {
                // Si te interesa permitir seleccionar una dieta ya creada "personalizada", podrías validarla aquí.
                // Para evitar el caso 'seed 50g', preferimos regenerar:
            }
            dietaAsignada = regenerarDietaPorObjetivo(usuario, fecha, nuevoObjetivo);

        } else {
            // Sin cambio de objetivo: usar vigentes (asegurando que la dieta sea personalizada)
            rutinaAsignada = rutinaCliRepo
                    .findTopByUsuarioIdAndFechaAsignacionLessThanEqualOrderByFechaAsignacionDesc(usuarioId, fecha)
                    .orElseGet(() -> rutinaCliRepo
                            .findFirstByUsuarioIdAndActivaTrueOrderByFechaAsignacionDesc(usuarioId)
                            .orElse(null));

            DietaCliente dietaVigente = dietaCliRepo
                    .findTopByUsuarioIdAndFechaAsignacionLessThanEqualOrderByFechaAsignacionDesc(usuarioId, fecha)
                    .orElse(null);

            if (dietaVigente == null) {
                dietaAsignada = asegurarDietaPersonalizadaActiva(usuario, fecha, usuario.getObjetivo());
            } else {
                // si existe vigente, úsala (se supone que ya es personalizada; si no, en futuras reasignaciones se corrige)
                dietaAsignada = dietaVigente;
            }
        }

        RegistroProgreso rp = new RegistroProgreso();
        rp.setUsuario(usuario);
        rp.setFecha(fecha);
        if (peso != null)   rp.setPesoActual(peso);
        if (altura != null) rp.setAlturaActual(altura);
        rp.setRutinaCliente(rutinaAsignada);
        rp.setDietaCliente(dietaAsignada);
        rp.setObjetivoAlMomento(usuario.getObjetivo());

        return registroRepo.save(rp);
    }

    /* ============================================================
       Lectura y utilidades para selects
       ============================================================ */

    @Transactional(readOnly = true)
    public List<RegistroProgreso> listarPorUsuario(Long usuarioId) {
        return registroRepo.findByUsuario_IdOrderByFechaDesc(usuarioId);
    }

    @Transactional(readOnly = true)
    public List<String> objetivosDisponibles() {
        var r = rutinaRepo.findAll().stream().map(Rutina::getTipoObjetivo);
        var d = dietaRepo.findAll().stream().map(Dieta::getTipoObjetivo);
        return Stream.concat(r, d)
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .distinct()
                .sorted()
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<Rutina> todasLasRutinas() { return rutinaRepo.findAll(); }

    @Transactional(readOnly = true)
    public List<Dieta>  todasLasDietas()  { return dietaRepo.findAll(); }
}
