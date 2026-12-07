package com.godsgym.rutinas_dietas.model;

public enum ComidaDelDia {
    DESAYUNO("Desayuno"), ALMUERZO("Almuerzo"), MERIENDA("Merienda"), CENA("Cena");
    private final String label;
    ComidaDelDia(String label){ this.label = label; }
    public String getLabel(){ return label; }
}
