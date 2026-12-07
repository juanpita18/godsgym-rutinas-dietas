package com.godsgym.rutinas_dietas.service;

import com.godsgym.rutinas_dietas.model.Usuario;
import com.godsgym.rutinas_dietas.repository.UsuarioRepository;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UsuarioDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    public UsuarioDetailsService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Usuario u = usuarioRepository.findByUsername(username);
        if (u == null) throw new UsernameNotFoundException("Usuario no encontrado: " + username);

        String roleName = (u.getRol() != null && u.getRol().getNombreRol() != null)
                ? u.getRol().getNombreRol()
                : "CLIENTE"; // por defecto

        // Spring Security espera "ROLE_X" si usas hasRole("X")
        List<GrantedAuthority> auth = List.of(new SimpleGrantedAuthority("ROLE_" + roleName.trim().toUpperCase()));

        return User.withUsername(u.getUsername())
                .password(u.getPassword()) // debe estar encriptado
                .authorities(auth)
                .accountLocked(!Boolean.TRUE.equals(u.getActivo()))
                .build();
    }
}
