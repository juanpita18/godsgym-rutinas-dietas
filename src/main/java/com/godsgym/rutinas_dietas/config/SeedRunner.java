package com.godsgym.rutinas_dietas.config;

import com.godsgym.rutinas_dietas.service.SeedService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "app.seed", havingValue = "true", matchIfMissing = false)
public class SeedRunner implements CommandLineRunner {

    private final SeedService seedService;

    public SeedRunner(SeedService seedService) {
        this.seedService = seedService;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedService.seedAll();
    }
}
