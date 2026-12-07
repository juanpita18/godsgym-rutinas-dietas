package com.godsgym.rutinas_dietas.model;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "dietas")
public class Dieta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nombre;
    private String tipoObjetivo;
    private Integer caloriasTotales;
    private Integer proteinas;
    private Integer carbohidratos;
    private Integer grasas;

    @OneToMany(
            mappedBy = "dieta",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<AlimentoDieta> alimentos = new ArrayList<>();

    // ========= Constructores =========

    // Requerido por JPA
    public Dieta() {}

    // Constructor que coincide con tu Seeder:
    public Dieta(String nombre, String tipoObjetivo,
                 Integer caloriasTotales, Integer proteinas,
                 Integer carbohidratos, Integer grasas) {
        this.nombre = nombre;
        this.tipoObjetivo = tipoObjetivo;
        this.caloriasTotales = caloriasTotales;
        this.proteinas = proteinas;
        this.carbohidratos = carbohidratos;
        this.grasas = grasas;
    }

    // ========= Getters/Setters =========

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getTipoObjetivo() { return tipoObjetivo; }
    public void setTipoObjetivo(String tipoObjetivo) { this.tipoObjetivo = tipoObjetivo; }

    public Integer getCaloriasTotales() { return caloriasTotales; }
    public void setCaloriasTotales(Integer caloriasTotales) { this.caloriasTotales = caloriasTotales; }

    public Integer getProteinas() { return proteinas; }
    public void setProteinas(Integer proteinas) { this.proteinas = proteinas; }

    public Integer getCarbohidratos() { return carbohidratos; }
    public void setCarbohidratos(Integer carbohidratos) { this.carbohidratos = carbohidratos; }

    public Integer getGrasas() { return grasas; }
    public void setGrasas(Integer grasas) { this.grasas = grasas; }

    public List<AlimentoDieta> getAlimentos() { return alimentos; }
    public void setAlimentos(List<AlimentoDieta> alimentos) { this.alimentos = alimentos; }

    // ========= Helpers opcionales para la relación =========
    public void addAlimento(AlimentoDieta ad) {
        if (ad == null) return;
        alimentos.add(ad);
        ad.setDieta(this);
    }

    public void removeAlimento(AlimentoDieta ad) {
        if (ad == null) return;
        alimentos.remove(ad);
        ad.setDieta(null);
    }
}
