package com.godsgym.rutinas_dietas.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "dieta_cliente")
public class DietaCliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "dieta_id", nullable = false)
    private Dieta dieta;

    @Column(name = "activa", nullable = false)
    private Boolean activa = Boolean.TRUE;

    @Column(name = "fecha_asignacion", nullable = false)
    private LocalDate fechaAsignacion = LocalDate.now();

    // ---- getters/setters ----
    public Long getId() {
        return id;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public Dieta getDieta() {
        return dieta;
    }

    public void setDieta(Dieta dieta) {
        this.dieta = dieta;
    }

    public Boolean getActiva() {
        return activa;
    }

    /** Setter null-safe para evitar estados inválidos */
    public void setActiva(Boolean activa) {
        this.activa = (activa != null) ? activa : Boolean.FALSE;
    }

    /** Conveniencia para condiciones en código/vistas (null-safe) */
    public boolean isActiva() {
        return Boolean.TRUE.equals(activa);
    }

    public LocalDate getFechaAsignacion() {
        return fechaAsignacion;
    }

    public void setFechaAsignacion(LocalDate fechaAsignacion) {
        this.fechaAsignacion = fechaAsignacion;
    }
}
