package com.godsgym.rutinas_dietas;

import com.godsgym.rutinas_dietas.model.Rol;
import com.godsgym.rutinas_dietas.repository.RolRepository;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.transaction.annotation.Transactional;

@TestConfiguration
public class TestDataSeeder {

    @Bean
    @Transactional
    public Runnable seedRolesForTests(RolRepository rolRepository) {
        return () -> {
            crearRolSiNoExiste(rolRepository, "CLIENTE");
            crearRolSiNoExiste(rolRepository, "ENTRENADOR");
            crearRolSiNoExiste(rolRepository, "ADMIN");
        };
    }

    private void crearRolSiNoExiste(RolRepository rolRepository, String nombreRol) {
        rolRepository.findByNombreRolIgnoreCase(nombreRol).orElseGet(() -> {
            Rol r = new Rol();
            r.setNombreRol(nombreRol);
            return rolRepository.save(r);
        });
    }
}
