package com.godsgym.rutinas_dietas.repository;

import com.godsgym.rutinas_dietas.model.AlimentoDieta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AlimentoDietaRepository extends JpaRepository<AlimentoDieta, Long> {

    // ✅ Tu consulta con fetch para mostrar/leer items de una dieta
    @Query("""
           select ad
           from AlimentoDieta ad
           join fetch ad.alimento a
           where ad.dieta.id = :dietaId
           order by ad.comidaDelDia, a.nombre
           """)
    List<AlimentoDieta> findAllByDietaIdFetchAlimento(@Param("dietaId") Long dietaId);

    // ✅ Derivados simples y rápidos para checks en el seeder
    List<AlimentoDieta> findByDietaId(Long dietaId);
    boolean existsByDietaId(Long dietaId);
    long countByDietaId(Long dietaId);
}
