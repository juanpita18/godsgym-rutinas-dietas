// src/main/java/com/godsgym/rutinas_dietas/repository/AlimentoRepository.java
package com.godsgym.rutinas_dietas.repository;

import com.godsgym.rutinas_dietas.model.Alimento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AlimentoRepository extends JpaRepository<Alimento, Long> {

    // El tuyo (lo mantengo)
    Alimento findByNombre(String nombre);

    // Nuevo: para buscar por coincidencia parcial, ignorando mayúsculas/minúsculas
    List<Alimento> findByNombreContainingIgnoreCase(String nombre);
}
