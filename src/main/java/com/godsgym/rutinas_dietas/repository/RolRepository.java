package com.godsgym.rutinas_dietas.repository;

import com.godsgym.rutinas_dietas.model.Rol;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RolRepository extends JpaRepository<Rol, Long> {

    // ✅ Correcto: el campo en Rol se llama "nombreRol"
    Optional<Rol> findByNombreRolIgnoreCase(String nombreRol);

    // ✅ Si lo usas en otra parte, lo puedes dejar
    Rol findByNombreRol(String nombreRol);
}
