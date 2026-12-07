package com.godsgym.rutinas_dietas.repository;

import com.godsgym.rutinas_dietas.model.RegistroProgreso;
import com.godsgym.rutinas_dietas.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface RegistroProgresoRepository extends JpaRepository<RegistroProgreso, Long> {

    // existentes
    boolean existsByUsuarioAndFecha(Usuario usuario, LocalDate fecha);
    Optional<RegistroProgreso> findByUsuarioAndFecha(Usuario usuario, LocalDate fecha);
    List<RegistroProgreso> findByUsuario_IdOrderByFechaDesc(Long usuarioId);
    int countByUsuarioId(Long usuarioId);

    // utilidades extra
    boolean existsByUsuarioIdAndFecha(Long usuarioId, LocalDate fecha);
    List<RegistroProgreso> findByUsuarioIdAndFechaBetweenOrderByFechaDesc(Long usuarioId, LocalDate desde, LocalDate hasta);

    // ===== Listados FULL (ojo con fetch a colecciones) =====
    @Query("""
           select distinct rp
             from RegistroProgreso rp
        left join fetch rp.rutinaCliente rc
        left join fetch rc.rutina r
        left join fetch rp.dietaCliente dc
        left join fetch dc.dieta d
        left join fetch d.alimentos ads
        left join fetch ads.alimento al
            where rp.usuario.id = :usuarioId
         order by rp.fecha desc
           """)
    List<RegistroProgreso> findFullByUsuarioIdOrderByFechaDesc(@Param("usuarioId") Long usuarioId);

    @Query("""
           select distinct rp
             from RegistroProgreso rp
        left join fetch rp.rutinaCliente rc
        left join fetch rc.rutina r
        left join fetch rp.dietaCliente dc
        left join fetch dc.dieta d
        left join fetch d.alimentos ads
        left join fetch ads.alimento al
            where rp.id = :id
           """)
    Optional<RegistroProgreso> findFullById(@Param("id") Long id);

    @Query("""
           select distinct rp
             from RegistroProgreso rp
        left join fetch rp.rutinaCliente rc
        left join fetch rc.rutina r
        left join fetch rp.dietaCliente dc
        left join fetch dc.dieta d
        left join fetch d.alimentos ads
        left join fetch ads.alimento al
            where rp.usuario.id = :usuarioId
         order by rp.fecha desc
           """)
    List<RegistroProgreso> listarFullPorUsuario(@Param("usuarioId") Long usuarioId);

    @Query("""
           select distinct rp
             from RegistroProgreso rp
        left join fetch rp.rutinaCliente rc
        left join fetch rc.rutina r
        left join fetch rp.dietaCliente dc
        left join fetch dc.dieta d
            where rp.id = :id
           """)
    RegistroProgreso obtenerFull(@Param("id") Long id);

    // ===== FULL con rango de fechas (sin colección de alimentos para evitar duplicados) =====
    @Query("""
           select distinct rp
             from RegistroProgreso rp
        left join fetch rp.rutinaCliente rc
        left join fetch rc.rutina r
        left join fetch rp.dietaCliente dc
        left join fetch dc.dieta d
            where rp.usuario.id = :uid
              and (:desde is null or rp.fecha >= :desde)
              and (:hasta is null or rp.fecha <= :hasta)
         order by rp.fecha desc
           """)
    List<RegistroProgreso> findFullByUsuarioIdAndFecha(@Param("uid") Long uid,
                                                       @Param("desde") LocalDate desde,
                                                       @Param("hasta") LocalDate hasta);
}
