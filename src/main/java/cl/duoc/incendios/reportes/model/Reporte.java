package cl.duoc.incendios.reportes.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
public class Reporte {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long usuarioId;

    @Column(nullable = false, length = 1000)
    private String descripcion;

    @Column(nullable = false)
    private double latitud;

    @Column(nullable = false)
    private double longitud;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoReporte estado;

    @Column(nullable = false)
    private Instant creadoEn;

    @Version
    private Long version;

    @OneToMany(mappedBy = "reporte", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("fecha ASC, id ASC")
    private List<HistorialEstado> historial = new ArrayList<>();

    protected Reporte() {
    }

    public Reporte(Long usuarioId, String descripcion, double latitud, double longitud, Instant creadoEn) {
        this.usuarioId = usuarioId;
        this.descripcion = descripcion;
        this.latitud = latitud;
        this.longitud = longitud;
        this.creadoEn = creadoEn;
        this.estado = EstadoReporte.PENDIENTE;
        this.historial.add(new HistorialEstado(this, EstadoReporte.PENDIENTE, creadoEn));
    }

    public void cambiarEstado(EstadoReporte nuevo, Instant fecha) {
        this.estado = nuevo;
        this.historial.add(new HistorialEstado(this, nuevo, fecha));
    }

    public Long getId() { return id; }
    public Long getUsuarioId() { return usuarioId; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public double getLatitud() { return latitud; }
    public double getLongitud() { return longitud; }
    public EstadoReporte getEstado() { return estado; }
    public Instant getCreadoEn() { return creadoEn; }
    public Long getVersion() { return version; }
    public List<HistorialEstado> getHistorial() { return historial; }
}
