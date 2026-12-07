package com.godsgym.rutinas_dietas;

import com.godsgym.rutinas_dietas.model.Usuario;
import com.godsgym.rutinas_dietas.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")

@Transactional
class SecurityUserDetailsServiceTest {

    @Autowired UsuarioRepository usuarioRepository;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired UserDetailsService userDetailsService;

    private final String USERNAME = "cliente.demo@test.com";
    private final String RAW_PASS = "Secret123!";

    @BeforeEach
    void seedUser() {
        Usuario existing = usuarioRepository.findByUsername(USERNAME);
        if (existing == null) {
            Usuario u = new Usuario();
            u.setUsername(USERNAME);
            u.setPassword(passwordEncoder.encode(RAW_PASS));
            u.setActivo(true);

            u.setNombre("Cliente Demo"); // ✅ FIX: nombre es NOT NULL

            u.setObjetivo("Pérdida de grasa");
            u.setDisponibilidadDias(5);

            // ✅ Si tu entidad tiene estos campos y en DB son NOT NULL, déjalos.
            // Si NO existen en tu Usuario (no hay setters), bórralos.
            // u.setSexo("M");
            // u.setTelefono("0000000000");

            usuarioRepository.save(u);
        }
    }

    @Test
    void shouldLoadUserByUsername() {
        UserDetails ud = userDetailsService.loadUserByUsername(USERNAME);

        assertThat(ud).isNotNull();
        assertThat(ud.getUsername()).isEqualTo(USERNAME);
        assertThat(ud.getPassword()).isNotBlank();
        assertThat(ud.getPassword()).startsWith("$2"); // BCrypt usualmente empieza con $2a/$2b/$2y
        assertThat(ud.getAuthorities()).isNotNull();
    }
}
