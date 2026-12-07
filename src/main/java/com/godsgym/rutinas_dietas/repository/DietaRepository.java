package com.godsgym.rutinas_dietas.repository;

import com.godsgym.rutinas_dietas.model.Dieta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DietaRepository extends JpaRepository<Dieta, Long> {

    Optional<Dieta> findFirstByTipoObjetivoIgnoreCase(String tipoObjetivo);

    List<Dieta> findByTipoObjetivo(String tipoObjetivo);

    List<Dieta> findByTipoObjetivoIgnoreCase(String tipoObjetivo);

    // <- el que te falta en tu service:
    Optional<Dieta> findFirstByTipoObjetivoIgnoreCaseOrderByCaloriasTotalesDesc(String tipoObjetivo);
    List<Dieta> findByTipoObjetivoContainingIgnoreCase(String texto);
    Optional<Dieta> findFirstByTipoObjetivoContainingIgnoreCase(String texto);
}
