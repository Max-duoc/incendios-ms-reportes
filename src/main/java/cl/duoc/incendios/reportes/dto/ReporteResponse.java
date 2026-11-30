package cl.duoc.incendios.reportes.dto;

import cl.duoc.incendios.reportes.model.EstadoReporte;
import cl.duoc.incendios.reportes.model.Reporte;

import java.time.Instant;

public record ReporteResponse(Long id, Long usuarioId, String descripcion, double latitud, double longitud,
                              EstadoReporte estado, Instant creadoEn) {

    public static ReporteResponse de(Reporte r) {
        return new ReporteResponse(r.getId(), r.getUsuarioId(), r.getDescripcion(), r.getLatitud(),
                r.getLongitud(), r.getEstado(), r.getCreadoEn());
    }
}
