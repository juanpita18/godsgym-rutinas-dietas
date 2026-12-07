// com/godsgym/rutinas_dietas/model/Alimento.java
package com.godsgym.rutinas_dietas.model;

import jakarta.persistence.*;

@Entity
@Table(name = "alimentos")
public class Alimento {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nombre;
    private double calorias;
    private double proteinas;
    private double carbohidratos;
    private double grasas;

    public Alimento() {}
    public Alimento(String nombre, double calorias, double proteinas, double carbohidratos, double grasas) {
        this.nombre = nombre;
        this.calorias = calorias;
        this.proteinas = proteinas;
        this.carbohidratos = carbohidratos;
        this.grasas = grasas;
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public double getCalorias() { return calorias; }
    public void setCalorias(double calorias) { this.calorias = calorias; }
    public double getProteinas() { return proteinas; }
    public void setProteinas(double proteinas) { this.proteinas = proteinas; }
    public double getCarbohidratos() { return carbohidratos; }
    public void setCarbohidratos(double carbohidratos) { this.carbohidratos = carbohidratos; }
    public double getGrasas() { return grasas; }
    public void setGrasas(double grasas) { this.grasas = grasas; }
}
