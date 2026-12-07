package com.godsgym.rutinas_dietas.service;

import com.godsgym.rutinas_dietas.model.Rol;
import com.godsgym.rutinas_dietas.model.Usuario;
import com.godsgym.rutinas_dietas.repository.RolRepository;
import com.godsgym.rutinas_dietas.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SeedService {

    private final RolRepository rolRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public SeedService(RolRepository rolRepository,
                       UsuarioRepository usuarioRepository,
                       PasswordEncoder passwordEncoder) {
        this.rolRepository = rolRepository;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void seedAll() {
        Rol admin = ensureRol("ADMIN");
        Rol entrenador = ensureRol("ENTRENADOR");
        Rol cliente = ensureRol("CLIENTE");

        ensureUsuario("admin@godsgym.com", "Admin", "Admin123!", admin);
        ensureUsuario("coach@test.com", "Coach Demo", "Coach123!", entrenador);
        ensureUsuario("cliente@test.com", "Cliente Demo", "Cliente123!", cliente);
    }

    private Rol ensureRol(String nombreRol) {
        return rolRepository.findByNombreRolIgnoreCase(nombreRol)
                .orElseGet(() -> {
                    Rol r = new Rol();
                    r.setNombreRol(nombreRol);
                    return rolRepository.save(r);
                });
    }

    private void ensureUsuario(String username, String nombre, String rawPassword, Rol rol) {
        Usuario existing = usuarioRepository.findByUsername(username);
        if (existing != null) return;

        Usuario u = new Usuario();
        u.setUsername(username);

        // ✅ Campos NOT NULL
        u.setNombre(nombre);
        u.setSexo(Usuario.Sexo.OTRO);
        u.setRol(rol);

        // ✅ Seguridad
        u.setPassword(passwordEncoder.encode(rawPassword));
        u.setActivo(true);

        // ✅ Defaults
        if (u.getDisponibilidadDias() == null) u.setDisponibilidadDias(5);
        if (u.getObjetivo() == null) u.setObjetivo("General");

        usuarioRepository.save(u);
    }
}
