package com.godsgym.rutinas_dietas.model;

import jakarta.persistence.*;

@Entity
@Table(name = "alimento_dieta")
public class AlimentoDieta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Dieta dieta;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Alimento alimento;

    private Integer cantidadGramos;

    @Enumerated(EnumType.STRING)
    private ComidaDelDia comidaDelDia; // <- nombre consistente

    public AlimentoDieta() {}

    // getters/setters
    public Long getId() { return id; }

    public Dieta getDieta() { return dieta; }
    public void setDieta(Dieta dieta) { this.dieta = dieta; }

    public Alimento getAlimento() { return alimento; }
    public void setAlimento(Alimento alimento) { this.alimento = alimento; }

    public Integer getCantidadGramos() { return cantidadGramos; }
    public void setCantidadGramos(Integer cantidadGramos) { this.cantidadGramos = cantidadGramos; }

    public ComidaDelDia getComidaDelDia() { return comidaDelDia; }
    public void setComidaDelDia(ComidaDelDia comidaDelDia) { this.comidaDelDia = comidaDelDia; }
}
