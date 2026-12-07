package com.godsgym.rutinas_dietas.repository;

import com.godsgym.rutinas_dietas.model.RutinaCliente;
import com.godsgym.rutinas_dietas.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface RutinaClienteRepository extends JpaRepository<RutinaCliente, Long> {

    // ✅ la rutina vigente (más reciente) cuya fecha_asignacion <= fecha dada
    Optional<RutinaCliente> findTopByUsuarioIdAndFechaAsignacionLessThanEqualOrderByFechaAsignacionDesc(
            Long usuarioId, LocalDate fecha);

    // 🔹 Adaptador para no romper llamadas existentes (ProgressService)
    default Optional<RutinaCliente> ultimaAntesOEn(Long usuarioId, LocalDate fecha) {
        return findTopByUsuarioIdAndFechaAsignacionLessThanEqualOrderByFechaAsignacionDesc(usuarioId, fecha);
    }

    Optional<RutinaCliente> findFirstByUsuarioIdAndActivaTrueOrderByFechaAsignacionDesc(Long usuarioId);
    Optional<RutinaCliente> findFirstByUsuarioAndActivaTrueOrderByFechaAsignacionDesc(Usuario usuario);

    // alias usado en otras partes
    Optional<RutinaCliente> findTopByUsuarioAndActivaTrueOrderByFechaAsignacionDesc(Usuario usuario);

    List<RutinaCliente> findByUsuarioOrderByFechaAsignacionDesc(Usuario usuario);

    @Modifying
    @Query("update RutinaCliente rc set rc.activa = false where rc.usuario.id = :usuarioId and rc.activa = true")
    int desactivarActuales(@Param("usuarioId") Long usuarioId);

    @Query("""
           select rc from RutinaCliente rc
           join fetch rc.rutina r
           where rc.usuario.id = :usuarioId and rc.activa = true
           """)
    Optional<RutinaCliente> findActivaByUsuario(Long usuarioId);

    @Query("""
           select rc from RutinaCliente rc
           left join fetch rc.rutina r
           where rc.usuario.id = :usuarioId and rc.activa = false
           order by rc.fechaAsignacion desc
           """)
    List<RutinaCliente> findHistoricasByUsuario(Long usuarioId);

    // Todas las activas ordenadas Lun..Dom
    @Query("""
           select rc
             from RutinaCliente rc
             join fetch rc.rutina r
            where rc.usuario.id = :usuarioId
              and rc.activa = true
            order by case rc.diaSemana
                        when 'LUNES' then 1
                        when 'MARTES' then 2
                        when 'MIERCOLES' then 3
                        when 'JUEVES' then 4
                        when 'VIERNES' then 5
                        when 'SABADO' then 6
                        when 'DOMINGO' then 7
                        else 8
                     end asc,
                     rc.fechaAsignacion desc
           """)
    List<RutinaCliente> findActivasByUsuario(@Param("usuarioId") Long usuarioId);

    // Alias solicitado en tu código
    @Query("""
           select rc
             from RutinaCliente rc
             left join fetch rc.rutina r
            where rc.usuario.id = :usuarioId
              and rc.activa = false
            order by rc.fechaAsignacion desc
           """)
    List<RutinaCliente> findHistorialByUsuario(@Param("usuarioId") Long usuarioId);
}
