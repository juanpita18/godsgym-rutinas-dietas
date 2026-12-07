package com.godsgym.rutinas_dietas.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(
        name = "registro_progreso",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_registro_usuario_fecha",
                columnNames = {"usuario_id", "fecha"}
        )
)
public class RegistroProgreso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(name = "peso_actual")
    private Double pesoActual;

    @Column(name = "altura_actual")
    private Double alturaActual;

    // Rutina/Dieta vigentes al momento del registro
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rutina_cliente_id")
    private RutinaCliente rutinaCliente;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dieta_cliente_id")
    private DietaCliente dietaCliente;

    @Column(name = "objetivo_al_momento", length = 50)
    private String objetivoAlMomento;

    // --- Getters & Setters ---
    public Long getId() { return id; }

    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }

    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }

    public Double getPesoActual() { return pesoActual; }
    public void setPesoActual(Double pesoActual) { this.pesoActual = pesoActual; }

    public Double getAlturaActual() { return alturaActual; }
    public void setAlturaActual(Double alturaActual) { this.alturaActual = alturaActual; }

    public RutinaCliente getRutinaCliente() { return rutinaCliente; }
    public void setRutinaCliente(RutinaCliente rutinaCliente) { this.rutinaCliente = rutinaCliente; }

    public DietaCliente getDietaCliente() { return dietaCliente; }
    public void setDietaCliente(DietaCliente dietaCliente) { this.dietaCliente = dietaCliente; }

    public String getObjetivoAlMomento() { return objetivoAlMomento; }
    public void setObjetivoAlMomento(String objetivoAlMomento) { this.objetivoAlMomento = objetivoAlMomento; }

}
