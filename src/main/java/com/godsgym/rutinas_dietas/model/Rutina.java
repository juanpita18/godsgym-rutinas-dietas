package com.godsgym.rutinas_dietas.model;

import jakarta.persistence.*;

@Entity
@Table(name = "rutinas")
public class Rutina {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nombre;
    private String tipoObjetivo; // "Fuerza", "Hipertrofia", "Pérdida de grasa"
    private String descripcion;

    // 🔧 Constructor vacío obligatorio para JPA
    public Rutina() {
    }

    // Constructor con parámetros para crear rutinas fácilmente
    public Rutina(String nombre, String tipoObjetivo, String descripcion) {
        this.nombre = nombre;
        this.tipoObjetivo = tipoObjetivo;
        this.descripcion = descripcion;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getTipoObjetivo() {
        return tipoObjetivo;
    }

    public void setTipoObjetivo(String tipoObjetivo) {
        this.tipoObjetivo = tipoObjetivo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }
}
