package com.godsgym.rutinas_dietas.service;

import com.godsgym.rutinas_dietas.model.*;
import com.godsgym.rutinas_dietas.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class RegistroProgresoService {

    private final UsuarioRepository usuarioRepo;
    private final RutinaClienteRepository rutinaClienteRepo;
    private final DietaClienteRepository dietaClienteRepo;
    private final RegistroProgresoRepository registroProgresoRepo;
    private final RutinaRepository rutinaRepo;
    private final DietaRepository dietaRepo;

    public RegistroProgresoService(UsuarioRepository usuarioRepo,
                                   RutinaClienteRepository rutinaClienteRepo,
                                   DietaClienteRepository dietaClienteRepo,
                                   RegistroProgresoRepository registroProgresoRepo,
                                   RutinaRepository rutinaRepo,
                                   DietaRepository dietaRepo) {
        this.usuarioRepo = usuarioRepo;
        this.rutinaClienteRepo = rutinaClienteRepo;
        this.dietaClienteRepo = dietaClienteRepo;
        this.registroProgresoRepo = registroProgresoRepo;
        this.rutinaRepo = rutinaRepo;
        this.dietaRepo = dietaRepo;
    }

    /** Registro estándar (no cambia objetivo). */
    @Transactional
    public RegistroProgreso registrarProgreso(Long usuarioId, LocalDate fecha, Double peso, Double altura) {
        Usuario usuario = usuarioRepo.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        if (registroProgresoRepo.existsByUsuarioAndFecha(usuario, fecha)) {
            throw new IllegalStateException("Ya existe un registro de progreso para este usuario en esa fecha.");
        }

        // Foto de asignaciones vigentes ese día (o las activas)
        RutinaCliente rutina = rutinaClienteRepo.ultimaAntesOEn(usuarioId, fecha)
                .orElseGet(() -> rutinaClienteRepo
                        .findFirstByUsuarioIdAndActivaTrueOrderByFechaAsignacionDesc(usuarioId).orElse(null));
        DietaCliente dieta = dietaClienteRepo.ultimaAntesOEn(usuarioId, fecha)
                .orElseGet(() -> dietaClienteRepo
                        .findFirstByUsuarioIdAndActivaTrueOrderByFechaAsignacionDesc(usuarioId).orElse(null));

        RegistroProgreso rp = new RegistroProgreso();
        rp.setUsuario(usuario);
        rp.setFecha(fecha);
        rp.setPesoActual(peso);
        rp.setAlturaActual(altura);
        // ⬇⬇ nombres de tu entidad actual
        rp.setRutinaCliente(rutina);
        rp.setDietaCliente(dieta);
        rp.setObjetivoAlMomento(usuario.getObjetivo());

        return registroProgresoRepo.save(rp);
    }

    /**
     * Registro con posible cambio de objetivo y reasignación de rutina/dieta.
     * Si 'nuevoObjetivo' es null/blank o igual al actual → se comporta como el estándar.
     */
    @Transactional
    public RegistroProgreso registrarProgresoConPosibleCambioObjetivo(
            Long usuarioId,
            LocalDate fecha,
            Double peso,
            Double altura,
            String nuevoObjetivo,
            Long rutinaId,
            Long dietaId
    ) {
        Usuario usuario = usuarioRepo.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        if (registroProgresoRepo.existsByUsuarioAndFecha(usuario, fecha)) {
            throw new IllegalStateException("Ya existe un registro de progreso para este usuario en esa fecha.");
        }

        boolean cambiarObjetivo = nuevoObjetivo != null
                && !nuevoObjetivo.isBlank()
                && !nuevoObjetivo.equalsIgnoreCase(usuario.getObjetivo());

        RutinaCliente rutinaAsignada;
        DietaCliente dietaAsignada;

        if (cambiarObjetivo) {
            // 1) Actualiza objetivo
            usuario.setObjetivo(nuevoObjetivo);
            usuarioRepo.save(usuario); // opcional

            // 2) Desactiva asignaciones actuales
            rutinaClienteRepo.desactivarActuales(usuarioId);
            dietaClienteRepo.desactivarActuales(usuarioId);

            // 3) Obtiene nuevas bases (por selección o por objetivo)
            Rutina rutinaBase = (rutinaId != null)
                    ? rutinaRepo.findById(rutinaId)
                    .orElseThrow(() -> new IllegalArgumentException("Rutina seleccionada no existe"))
                    : rutinaRepo.findFirstByTipoObjetivoIgnoreCaseOrderByIdDesc(nuevoObjetivo)
                    .orElseThrow(() -> new IllegalStateException("No hay rutina base para: " + nuevoObjetivo));

            Dieta dietaBase = (dietaId != null)
                    ? dietaRepo.findById(dietaId)
                    .orElseThrow(() -> new IllegalArgumentException("Dieta seleccionada no existe"))
                    : dietaRepo.findFirstByTipoObjetivoIgnoreCaseOrderByCaloriasTotalesDesc(nuevoObjetivo)
                    .orElseThrow(() -> new IllegalStateException("No hay dieta base para: " + nuevoObjetivo));

            // 4) Crea nuevas asignaciones (activas) desde 'fecha'
            RutinaCliente rc = new RutinaCliente();
            rc.setUsuario(usuario);
            rc.setRutina(rutinaBase);
            rc.setFechaAsignacion(fecha);
            rc.setActiva(true);
            rutinaAsignada = rutinaClienteRepo.save(rc);

            DietaCliente dc = new DietaCliente();
            dc.setUsuario(usuario);
            dc.setDieta(dietaBase);
            dc.setFechaAsignacion(fecha);
            dc.setActiva(true);
            dietaAsignada = dietaClienteRepo.save(dc);

        } else {
            // Foto de lo vigente ese día (o lo activo)
            rutinaAsignada = rutinaClienteRepo.ultimaAntesOEn(usuarioId, fecha)
                    .orElseGet(() -> rutinaClienteRepo
                            .findFirstByUsuarioIdAndActivaTrueOrderByFechaAsignacionDesc(usuarioId).orElse(null));
            dietaAsignada = dietaClienteRepo.ultimaAntesOEn(usuarioId, fecha)
                    .orElseGet(() -> dietaClienteRepo
                            .findFirstByUsuarioIdAndActivaTrueOrderByFechaAsignacionDesc(usuarioId).orElse(null));
        }

        RegistroProgreso rp = new RegistroProgreso();
        rp.setUsuario(usuario);
        rp.setFecha(fecha);
        rp.setPesoActual(peso);
        rp.setAlturaActual(altura);
        // ⬇⬇ nombres de tu entidad actual
        rp.setRutinaCliente(rutinaAsignada);
        rp.setDietaCliente(dietaAsignada);
        rp.setObjetivoAlMomento(usuario.getObjetivo());

        return registroProgresoRepo.save(rp);
    }

    /** Listado simple (ordenado desc por fecha). */
    @Transactional(readOnly = true)
    public List<RegistroProgreso> listarPorUsuario(Long usuarioId) {
        return registroProgresoRepo.findByUsuario_IdOrderByFechaDesc(usuarioId);
    }

    /** Listado "full" con fetch join para impresión (incluye rutina/dieta). */
    @Transactional(readOnly = true)
    public List<RegistroProgreso> listarFullPorUsuario(Long usuarioId) {
        return registroProgresoRepo.findFullByUsuarioIdOrderByFechaDesc(usuarioId);
    }

    /** Un registro con sus relaciones, útil para el modal o página de detalle. */
    @Transactional(readOnly = true)
    public RegistroProgreso obtenerRegistroFull(Long registroId) {
        return registroProgresoRepo.findFullById(registroId)
                .orElseThrow(() -> new IllegalArgumentException("Registro no encontrado"));
    }
}
