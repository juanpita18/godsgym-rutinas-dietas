package com.godsgym.rutinas_dietas.config;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;

import java.io.IOException;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authManager(AuthenticationConfiguration cfg) throws Exception {
        return cfg.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {

        // Redirección post-login según rol
        SavedRequestAwareAuthenticationSuccessHandler roleAwareHandler =
                new SavedRequestAwareAuthenticationSuccessHandler() {
                    @Override
                    public void onAuthenticationSuccess(HttpServletRequest request,
                                                        HttpServletResponse response,
                                                        Authentication authentication)
                            throws IOException, ServletException {
                        boolean isAdmin  = has(authentication, "ROLE_ADMIN");
                        boolean isCoach  = has(authentication, "ROLE_ENTRENADOR");
                        boolean isClient = has(authentication, "ROLE_CLIENTE");

                        if (isAdmin || isCoach) {
                            getRedirectStrategy().sendRedirect(request, response, "/entrenador/clientes");
                        } else if (isClient) {
                            getRedirectStrategy().sendRedirect(request, response, "/cliente");
                        } else {
                            super.onAuthenticationSuccess(request, response, authentication);
                        }
                    }
                };

        http
                // ✅ CSRF habilitado (necesario para que ${_csrf.*} exista en los templates)
                .csrf(csrf -> csrf
                        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                )

                .authorizeHttpRequests(auth -> auth
                        // públicos
                        .requestMatchers(
                                "/", "/login", "/registro", "/error",
                                "/css/**", "/js/**", "/img/**", "/images/**", "/webjars/**"
                        ).permitAll()

                        // zonas por rol
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .requestMatchers("/entrenador/**").hasAnyRole("ENTRENADOR", "ADMIN")
                        .requestMatchers("/cliente/**").hasAnyRole("CLIENTE", "ENTRENADOR", "ADMIN")

                        // cualquier otra ruta requiere autenticación
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login").permitAll()
                        .successHandler(roleAwareHandler)
                        .failureUrl("/login?error")
                )
                .logout(lo -> lo
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .permitAll()
                );

        return http.build();
    }

    private boolean has(Authentication auth, String role) {
        if (auth == null) return false;
        for (GrantedAuthority a : auth.getAuthorities()) {
            if (role.equals(a.getAuthority())) return true;
        }
        return false;
    }
}
