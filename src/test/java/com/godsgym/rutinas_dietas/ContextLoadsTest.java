package com.godsgym.rutinas_dietas;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")

class ContextLoadsTest {
    @Test
    void contextLoads() {
        // Si el contexto arranca sin excepciones, este test pasa.
    }
}
