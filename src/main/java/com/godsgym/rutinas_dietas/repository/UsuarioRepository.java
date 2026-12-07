package com.godsgym.rutinas_dietas.repository;

import com.godsgym.rutinas_dietas.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    /* ===============================
       BÁSICOS
       =============================== */

    Usuario findByUsername(String username);

    /* ===============================
       CLIENTES (ROL = CLIENTE) - ORDEN: destacados primero
       =============================== */

    // Todos los clientes
    List<Usuario> findByRol_NombreRolOrderByDestacadoDescNombreAsc(String nombreRol);

    // Clientes activos
    List<Usuario> findByRol_NombreRolAndActivoTrueOrderByDestacadoDescNombreAsc(String nombreRol);

    // Clientes ocultos
    List<Usuario> findByRol_NombreRolAndActivoFalseOrderByDestacadoDescNombreAsc(String nombreRol);

    /* ===============================
       CLIENTES POR SEXO (para separar rutinas/dietas)
       =============================== */

    // Activos por sexo, destacados primero
    List<Usuario> findByRol_NombreRolAndActivoTrueAndSexoOrderByDestacadoDescNombreAsc(
            String nombreRol,
            Usuario.Sexo sexo
    );

    // Todos (activos e inactivos) por sexo, destacados primero
    List<Usuario> findByRol_NombreRolAndSexoOrderByDestacadoDescNombreAsc(
            String nombreRol,
            Usuario.Sexo sexo
    );

    /* ===============================
       BÚSQUEDA (nombre o username) + filtros
       - q puede venir null/vacío
       - estado puede venir null (todos)
       - sexo puede venir null (todos)
       =============================== */

    @Query("""
        SELECT u
        FROM Usuario u
        WHERE u.rol.nombreRol = :rol
          AND (:estado IS NULL OR u.activo = :estado)
          AND (:sexo IS NULL OR u.sexo = :sexo)
          AND (
                :q IS NULL OR TRIM(:q) = ''
             OR LOWER(u.nombre)   LIKE LOWER(CONCAT('%', TRIM(:q), '%'))
             OR LOWER(u.username) LIKE LOWER(CONCAT('%', TRIM(:q), '%'))
          )
        ORDER BY u.destacado DESC, u.nombre ASC
    """)
    List<Usuario> buscarClientes(
            @Param("rol") String rol,
            @Param("q") String q,
            @Param("estado") Boolean estado,
            @Param("sexo") Usuario.Sexo sexo
    );

    /* ===============================
       UTIL: traer un cliente por id + rol (seguridad)
       =============================== */

    @Query("""
        SELECT u
        FROM Usuario u
        WHERE u.id = :id
          AND u.rol.nombreRol = :rol
    """)
    Usuario findByIdAndRolNombreRol(@Param("id") Long id, @Param("rol") String rol);
}
