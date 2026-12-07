package com.godsgym.rutinas_dietas.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "rutina_cliente")
public class RutinaCliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Día sugerido para esta rutina (Lunes..Viernes, opcional)
    @Column(name = "dia_semana", length = 20)
    private String diaSemana;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "rutina_id", nullable = false)
    private Rutina rutina;

    @Column(name = "activa", nullable = false)
    private Boolean activa = Boolean.TRUE;

    @Column(name = "fecha_asignacion", nullable = false)
    private LocalDate fechaAsignacion = LocalDate.now();

    // ---- getters/setters ----
    public Long getId() {
        return id;
    }

    public String getDiaSemana() {
        return diaSemana;
    }

    public void setDiaSemana(String diaSemana) {
        this.diaSemana = diaSemana;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public Rutina getRutina() {
        return rutina;
    }

    public void setRutina(Rutina rutina) {
        this.rutina = rutina;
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
