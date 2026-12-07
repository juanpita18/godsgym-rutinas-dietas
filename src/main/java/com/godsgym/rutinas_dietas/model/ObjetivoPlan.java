package com.godsgym.rutinas_dietas.model;

/**
 * Objetivos canónicos para registro.
 * Guardamos el label en Usuario.objetivo para no migrar la BD.
 */
public enum ObjetivoPlan {
    DEFINICION("Definición"),
    VOLUMEN("Volumen"),
    FUERZA("Fuerza");

    private final String label;

    ObjetivoPlan(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /**
     * Mapea texto libre a un objetivo canónico.
     * Útil si el valor viniera de alguna integración antigua.
     */
    public static ObjetivoPlan fromString(String raw) {
        if (raw == null) return null;
        String s = raw.trim().toLowerCase();
        if (s.isEmpty()) return null;

        // Definición (incluye sinónimos)
        if (s.contains("defin") || s.contains("pérdida") || s.contains("perdida") || s.contains("grasa") || s.contains("definir"))
            return DEFINICION;

        // Volumen (incluye sinónimos)
        if (s.contains("volum") || s.contains("masa") || s.contains("hiper"))
            return VOLUMEN;

        // Fuerza
        if (s.contains("fuerz") || s.contains("power"))
            return FUERZA;

        return null;
    }
}
