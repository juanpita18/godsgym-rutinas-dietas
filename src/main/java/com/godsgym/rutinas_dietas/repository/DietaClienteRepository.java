package com.godsgym.rutinas_dietas.repository;

import com.godsgym.rutinas_dietas.model.DietaCliente;
import com.godsgym.rutinas_dietas.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DietaClienteRepository extends JpaRepository<DietaCliente, Long> {

    // ✅ La dieta vigente (más reciente) cuya fecha_asignacion <= fecha dada
    Optional<DietaCliente> findTopByUsuarioIdAndFechaAsignacionLessThanEqualOrderByFechaAsignacionDesc(
            Long usuarioId, LocalDate fecha
    );

    // 🔹 Adaptador para mantener compatibilidad con código existente (ProgressService)
    default Optional<DietaCliente> ultimaAntesOEn(Long usuarioId, LocalDate fecha) {
        return findTopByUsuarioIdAndFechaAsignacionLessThanEqualOrderByFechaAsignacionDesc(usuarioId, fecha);
    }

    Optional<DietaCliente> findFirstByUsuarioIdAndActivaTrueOrderByFechaAsignacionDesc(Long usuarioId);
    Optional<DietaCliente> findFirstByUsuarioAndActivaTrueOrderByFechaAsignacionDesc(Usuario usuario);

    // Alias usado en otras partes
    Optional<DietaCliente> findTopByUsuarioAndActivaTrueOrderByFechaAsignacionDesc(Usuario usuario);

    List<DietaCliente> findByUsuarioOrderByFechaAsignacionDesc(Usuario usuario);

    @Modifying
    @Query("update DietaCliente dc set dc.activa = false where dc.usuario.id = :usuarioId and dc.activa = true")
    int desactivarActuales(@Param("usuarioId") Long usuarioId);

    /**
     * Dieta activa del usuario con FETCH de la dieta y sus alimentos.
     * Se usa DISTINCT para evitar filas duplicadas al hacer JOIN FETCH a una colección.
     */
    @Query("""
           select distinct dc
             from DietaCliente dc
             join fetch dc.dieta d
        left join fetch d.alimentos ads
        left join fetch ads.alimento al
            where dc.usuario.id = :usuarioId
              and dc.activa = true
           """)
    Optional<DietaCliente> findActivaByUsuario(Long usuarioId);

    @Query("""
           select distinct dc
             from DietaCliente dc
        left join fetch dc.dieta d
            where dc.usuario.id = :usuarioId
              and dc.activa = false
         order by dc.fechaAsignacion desc
           """)
    List<DietaCliente> findHistoricasByUsuario(Long usuarioId);
}
