package com.godsgym.rutinas_dietas;

import com.godsgym.rutinas_dietas.model.Dieta;
import com.godsgym.rutinas_dietas.model.DietaCliente;
import com.godsgym.rutinas_dietas.model.Rol;
import com.godsgym.rutinas_dietas.model.Rutina;
import com.godsgym.rutinas_dietas.model.RutinaCliente;
import com.godsgym.rutinas_dietas.model.Usuario;
import com.godsgym.rutinas_dietas.repository.DietaClienteRepository;
import com.godsgym.rutinas_dietas.repository.DietaRepository;
import com.godsgym.rutinas_dietas.repository.RolRepository;
import com.godsgym.rutinas_dietas.repository.RutinaClienteRepository;
import com.godsgym.rutinas_dietas.repository.RutinaRepository;
import com.godsgym.rutinas_dietas.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class EntrenadorCrearClienteIntegrationTest {

    @Autowired MockMvc mockMvc;

    @Autowired UsuarioRepository usuarioRepository;
    @Autowired RutinaRepository rutinaRepository;
    @Autowired DietaRepository dietaRepository;
    @Autowired RutinaClienteRepository rutinaClienteRepository;
    @Autowired DietaClienteRepository dietaClienteRepository;
    @Autowired RolRepository rolRepository;

    private final String OBJETIVO = "Pérdida de grasa";
    private final String ROL_CLIENTE = "CLIENTE";
    private final String ROL_ENTRENADOR = "ENTRENADOR";

    @BeforeEach
    void seedRoles() {
        ensureRol(ROL_CLIENTE);
        ensureRol(ROL_ENTRENADOR);
        // si quieres también:
        // ensureRol("ADMIN");
    }

    @BeforeEach
    void seedData() {
        if (rutinaRepository.findFirstByTipoObjetivoIgnoreCase(OBJETIVO).isEmpty()) {
            Rutina r1 = new Rutina();
            r1.setNombre("FullBody Definición A");
            r1.setTipoObjetivo(OBJETIVO);
            rutinaRepository.save(r1);

            Rutina r2 = new Rutina();
            r2.setNombre("FullBody Definición B");
            r2.setTipoObjetivo(OBJETIVO);
            rutinaRepository.save(r2);
        }

        if (dietaRepository.findFirstByTipoObjetivoIgnoreCase(OBJETIVO).isEmpty()) {
            Dieta d = new Dieta();
            d.setNombre("Dieta Déficit 1800 kcal");
            d.setTipoObjetivo(OBJETIVO);
            dietaRepository.save(d);
        }
    }

    private Rol ensureRol(String nombreRol) {
        return rolRepository.findByNombreRolIgnoreCase(nombreRol)
                .orElseGet(() -> {
                    Rol r = new Rol();
                    r.setNombreRol(nombreRol);
                    return rolRepository.save(r);
                });
    }

    @Test
    @WithMockUser(username = "coach@test.com", roles = {"ENTRENADOR"})
    void whenEntrenadorCreatesClient_shouldAssignDietAndWeeklyRoutines() throws Exception {
        String username = "nuevo.cliente@test.com";
        int disponibilidad = 5;

        mockMvc.perform(post("/entrenador/clientes/nuevo")
                        .with(csrf())
                        .param("nombre", "Cliente Test")
                        .param("username", username)
                        .param("password", "ClaveSegura123!")
                        .param("objetivo", OBJETIVO)
                        .param("disponibilidadDias", String.valueOf(disponibilidad))
                        .param("activo", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/entrenador/clientes/*"));

        Usuario u = usuarioRepository.findByUsername(username);
        assertThat(u).isNotNull();

        DietaCliente dietaActiva = dietaClienteRepository.findActivaByUsuario(u.getId()).orElse(null);
        assertThat(dietaActiva).isNotNull();
        assertThat(dietaActiva.getDieta()).isNotNull();
        assertThat(dietaActiva.getDieta().getTipoObjetivo()).isEqualToIgnoringCase(OBJETIVO);

        List<RutinaCliente> rutinasActivas = rutinaClienteRepository.findActivasByUsuario(u.getId());
        assertThat(rutinasActivas).isNotNull();
        assertThat(rutinasActivas.size()).isEqualTo(disponibilidad);

        assertThat(rutinasActivas).allSatisfy(rc -> {
            assertThat(rc.getRutina()).isNotNull();
            assertThat(rc.getDiaSemana()).isNotBlank();
            assertThat(rc.getActiva()).isTrue();
        });
    }
}

