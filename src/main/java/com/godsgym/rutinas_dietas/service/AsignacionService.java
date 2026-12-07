package com.godsgym.rutinas_dietas.service;

import com.godsgym.rutinas_dietas.model.DietaCliente;
import com.godsgym.rutinas_dietas.model.RegistroProgreso;
import com.godsgym.rutinas_dietas.model.Rutina;
import com.godsgym.rutinas_dietas.model.RutinaCliente;
import com.godsgym.rutinas_dietas.model.Usuario;
import com.godsgym.rutinas_dietas.repository.RegistroProgresoRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class AsignacionService {

    @PersistenceContext
    private EntityManager em;

    private final PlanPersonalizadoService planService;
    private final RegistroProgresoRepository registroRepo;

    public AsignacionService(PlanPersonalizadoService planService,
                             RegistroProgresoRepository registroRepo) {
        this.planService = planService;
        this.registroRepo = registroRepo;
    }

    /** Genera y asigna DIETA PERSONALIZADA y N rutinas (una por día).
     *  Además crea un RegistroProgreso para HOY (si no existe) para poblar “Mis registros”.
     */
    @Transactional
    public void asignarPlanInicial(Usuario usuario) {
        if (usuario == null || usuario.getId() == null) {
            throw new IllegalStateException("El usuario debe estar persistido antes de asignar planes.");
        }

        final String objetivo = (usuario.getObjetivo() == null)
                ? "Mantenimiento"
                : usuario.getObjetivo().toLowerCase(Locale.ROOT);

        // 1) Dieta personalizada (asignación creada). Blindado para no romper en frío.
        DietaCliente dc = null;
        try {
            dc = planService.generarYAsignarDietaPersonalizada(usuario, objetivo, LocalDate.now());
        } catch (Exception ex) {
            // Evita que falle el arranque si faltaran datos en la BD.
            System.out.println("⚠ No se pudo generar dieta personalizada: " + ex.getMessage());
        }

        // 2) Rutinas de la semana (lista creada para snapshot)
        List<RutinaCliente> semana = asignarRutinasPorSemana(usuario, objetivo);

        // 3) Snapshot de progreso para hoy (si aún no existe)
        LocalDate hoy = LocalDate.now();
        boolean existeHoy = registroRepo.existsByUsuarioAndFecha(usuario, hoy);
        if (!existeHoy) {
            RegistroProgreso rp = new RegistroProgreso();
            rp.setUsuario(usuario);
            rp.setFecha(hoy);

            // Datos visibles en la tarjeta de "Mis registros"
            if (usuario.getPeso() != null)   rp.setPesoActual(usuario.getPeso());
            if (usuario.getAltura() != null) rp.setAlturaActual(usuario.getAltura());
            if (usuario.getObjetivo() != null) rp.setObjetivoAlMomento(usuario.getObjetivo());

            // Enlaza asignaciones activas
            if (dc != null) rp.setDietaCliente(dc);
            if (!semana.isEmpty()) rp.setRutinaCliente(semana.get(0)); // primer día asignado

            registroRepo.save(rp);
        }
    }

    /* ------------------------ Helpers ------------------------ */

    /** Crea rutinas para la semana y las RETORNA para usar en el snapshot. */
    private List<RutinaCliente> asignarRutinasPorSemana(Usuario usuario, String objetivo) {
        List<Rutina> candidatas = fetchRutinasPorObjetivo(objetivo, 10);
        if (candidatas.isEmpty()) {
            candidatas = em.createQuery("select r from Rutina r order by r.id asc", Rutina.class)
                    .setMaxResults(10)
                    .getResultList();
        }
        if (candidatas.isEmpty()) return List.of();

        int diasDisp = (usuario.getDisponibilidadDias() == null || usuario.getDisponibilidadDias() <= 0)
                ? 5 : Math.min(usuario.getDisponibilidadDias(), 7);

        String[] dias = {"LUNES","MARTES","MIERCOLES","JUEVES","VIERNES","SABADO","DOMINGO"};

        em.createQuery("""
                update RutinaCliente rc
                   set rc.activa = false
                 where rc.usuario.id = :uid and rc.activa = true
                """)
                .setParameter("uid", usuario.getId())
                .executeUpdate();

        LocalDate hoy = LocalDate.now();
        List<RutinaCliente> creadas = new ArrayList<>();
        for (int i = 0; i < diasDisp; i++) {
            Rutina r = candidatas.get(i % candidatas.size());

            RutinaCliente rc = new RutinaCliente();
            rc.setUsuario(usuario);
            rc.setRutina(r);
            rc.setActiva(true);
            rc.setFechaAsignacion(hoy);
            rc.setDiaSemana(dias[i]);
            em.persist(rc);
            creadas.add(rc);
        }
        return creadas;
    }

    private List<Rutina> fetchRutinasPorObjetivo(String objetivo, int max) {
        List<Rutina> res = new ArrayList<>();
        if (objetivoContains(objetivo, "defin")) {
            res = em.createQuery("""
                        select r from Rutina r
                         where lower(r.tipoObjetivo) like '%defin%'
                         order by r.id asc
                        """, Rutina.class).setMaxResults(max).getResultList();
        }
        if (res.isEmpty() && objetivoContains(objetivo, "vol")) {
            res = em.createQuery("""
                        select r from Rutina r
                         where lower(r.tipoObjetivo) like '%vol%'
                         order by r.id asc
                        """, Rutina.class).setMaxResults(max).getResultList();
        }
        if (res.isEmpty() && objetivoContains(objetivo, "fuer")) {
            res = em.createQuery("""
                        select r from Rutina r
                         where lower(r.tipoObjetivo) like '%fuer%'
                         order by r.id asc
                        """, Rutina.class).setMaxResults(max).getResultList();
        }
        return res;
    }

    private boolean objetivoContains(String objetivo, String needle) {
        return objetivo != null && objetivo.contains(needle);
    }
}
