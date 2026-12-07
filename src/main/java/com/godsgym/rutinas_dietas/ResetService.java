package com.godsgym.rutinas_dietas;

import com.godsgym.rutinas_dietas.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

//@Component
@Order(0) // se ejecuta ANTES que los seeders (@Order 1,2,3,…)
@ConditionalOnProperty(name = "app.reset", havingValue = "true") // ✅ solo si lo habilitas
public class ResetService implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(ResetService.class);

    private final UsuarioRepository usuarioRepository;
    private final RutinaClienteRepository rutinaClienteRepository;
    private final RutinaRepository rutinaRepository;
    private final DietaClienteRepository dietaClienteRepository;
    private final DietaRepository dietaRepository;
    private final AlimentoDietaRepository alimentoDietaRepository;
    private final AlimentoRepository alimentoRepository;

    public ResetService(UsuarioRepository usuarioRepository,
                        RutinaClienteRepository rutinaClienteRepository,
                        RutinaRepository rutinaRepository,
                        DietaClienteRepository dietaClienteRepository,
                        DietaRepository dietaRepository,
                        AlimentoDietaRepository alimentoDietaRepository,
                        AlimentoRepository alimentoRepository) {
        this.usuarioRepository = usuarioRepository;
        this.rutinaClienteRepository = rutinaClienteRepository;
        this.rutinaRepository = rutinaRepository;
        this.dietaClienteRepository = dietaClienteRepository;
        this.dietaRepository = dietaRepository;
        this.alimentoDietaRepository = alimentoDietaRepository;
        this.alimentoRepository = alimentoRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        log.warn("⚠️ ResetService: limpiando registros previos…");

        // Borrar en orden inverso a dependencias
        rutinaClienteRepository.deleteAll();
        dietaClienteRepository.deleteAll();
        alimentoDietaRepository.deleteAll();

        usuarioRepository.deleteAll();
        rutinaRepository.deleteAll();
        dietaRepository.deleteAll();
        alimentoRepository.deleteAll();

        log.info("✅ ResetService: base limpia. Seeders podrán insertar datos nuevos.");
    }
}
