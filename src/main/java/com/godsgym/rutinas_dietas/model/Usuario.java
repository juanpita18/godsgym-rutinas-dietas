package com.godsgym.rutinas_dietas.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.Period;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Soft delete / visibilidad */
    @Column(nullable = false)
    private Boolean activo = true;

    @Column(nullable = false)
    private String nombre;

    @Column(nullable = false, unique = true)
    private String username;

    @Column(nullable = false)
    private String password;

    /** Nueva forma de llevar edad: desde fecha de nacimiento */
    @Column(name = "fecha_nacimiento")
    private LocalDate fechaNacimiento;

    /** Datos físicos */
    private Double altura; // en metros
    private Double peso;   // en kg

    private String objetivo;
    private Integer disponibilidadDias;

    /** Teléfono de contacto */
    private String telefono;

    /** Inicio de la mensualidad / membresía */
    @Column(name = "fecha_inicio_membresia")
    private LocalDate fechaInicioMembresia;

    /** Observaciones del coach (lesiones, pagos, etc.) */
    @Column(length = 2000)
    private String observaciones;

    /** Cliente destacado (requiere atención especial) */
    @Column(nullable = false)
    private Boolean destacado = false;

    /** Sexo para separar planes (H/M/O) */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Sexo sexo = Sexo.HOMBRE;

    @ManyToOne
    @JoinColumn(name = "rol_id")
    private Rol rol;

    @OneToMany(mappedBy = "usuario", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<RegistroProgreso> progresos = new LinkedHashSet<>();

    // ---------------- getters / setters ----------------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Boolean getActivo() { return activo != null ? activo : true; }
    public void setActivo(Boolean activo) { this.activo = (activo != null ? activo : true); }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public LocalDate getFechaNacimiento() { return fechaNacimiento; }
    public void setFechaNacimiento(LocalDate fechaNacimiento) { this.fechaNacimiento = fechaNacimiento; }

    public Double getAltura() { return altura; }
    public void setAltura(Double altura) { this.altura = altura; }

    public Double getPeso() { return peso; }
    public void setPeso(Double peso) { this.peso = peso; }

    public String getObjetivo() { return objetivo; }
    public void setObjetivo(String objetivo) { this.objetivo = objetivo; }

    public Integer getDisponibilidadDias() { return disponibilidadDias; }
    public void setDisponibilidadDias(Integer disponibilidadDias) { this.disponibilidadDias = disponibilidadDias; }

    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }

    public LocalDate getFechaInicioMembresia() { return fechaInicioMembresia; }
    public void setFechaInicioMembresia(LocalDate fechaInicioMembresia) { this.fechaInicioMembresia = fechaInicioMembresia; }

    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }

    public Boolean getDestacado() { return destacado != null ? destacado : false; }
    public void setDestacado(Boolean destacado) { this.destacado = (destacado != null ? destacado : false); }

    public Sexo getSexo() { return sexo != null ? sexo : Sexo.HOMBRE; }
    public void setSexo(Sexo sexo) { this.sexo = (sexo != null ? sexo : Sexo.HOMBRE); }

    public Rol getRol() { return rol; }
    public void setRol(Rol rol) { this.rol = rol; }

    public Set<RegistroProgreso> getProgresos() { return progresos; }
    public void setProgresos(Set<RegistroProgreso> progresos) { this.progresos = progresos; }

    /** Edad calculada dinámicamente */
    @Transient
    public Integer getEdad() {
        if (fechaNacimiento == null) return null;
        return Period.between(fechaNacimiento, LocalDate.now()).getYears();
    }

    // --------- Estado de membresía (para las vistas) ---------

    @Transient
    public String getEstadoMembresia() {
        if (fechaInicioMembresia == null) return "Sin membresía";

        long diasTranscurridos = ChronoUnit.DAYS.between(fechaInicioMembresia, LocalDate.now());
        long diasDuracion = 30;
        long diasRestantes = diasDuracion - diasTranscurridos;

        if (diasRestantes <= 0) return "Vencida";
        if (diasRestantes <= 3) return "Por vencer";
        return "Al día";
    }

    @Transient
    public String getCssEstadoMembresia() {
        return switch (getEstadoMembresia()) {
            case "Al día" -> " text-bg-success";
            case "Por vencer" -> " text-bg-warning";
            case "Vencida" -> " text-bg-danger";
            default -> " text-bg-secondary";
        };
    }

    @Transient
    public String getSexoLabel() {
        return switch (getSexo()) {
            case HOMBRE -> "Hombre";
            case MUJER -> "Mujer";
            case OTRO -> "Otro";
        };
    }

    // =========================
    // Enum Sexo
    // =========================
    public static enum Sexo {
        HOMBRE,
        MUJER,
        OTRO
    }
}
