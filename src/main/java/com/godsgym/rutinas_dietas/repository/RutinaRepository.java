// src/main/java/com/godsgym/rutinas_dietas/repository/RutinaRepository.java
package com.godsgym.rutinas_dietas.repository;

import com.godsgym.rutinas_dietas.model.Rutina;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RutinaRepository extends JpaRepository<Rutina, Long> {

    // Los tuyos (se mantienen)
    List<Rutina> findByTipoObjetivo(String tipoObjetivo);
    List<Rutina> findByTipoObjetivoIgnoreCase(String tipoObjetivo);
    Optional<Rutina> findFirstByTipoObjetivoIgnoreCase(String tipoObjetivo);
    Optional<Rutina> findFirstByTipoObjetivoIgnoreCaseOrderByIdDesc(String tipoObjetivo);

    // Nuevo: usado para repartir rutinas en la semana en orden estable
    List<Rutina> findByTipoObjetivoIgnoreCaseOrderByIdAsc(String tipoObjetivo);
    List<Rutina> findByTipoObjetivoContainingIgnoreCase(String texto);
    Optional<Rutina> findFirstByTipoObjetivoContainingIgnoreCase(String texto);
}
