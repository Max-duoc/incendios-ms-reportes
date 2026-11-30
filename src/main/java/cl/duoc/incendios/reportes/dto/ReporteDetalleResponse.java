package cl.duoc.incendios.reportes.dto;

import cl.duoc.incendios.reportes.model.EstadoReporte;
import cl.duoc.incendios.reportes.model.Reporte;

import java.time.Instant;
import java.util.List;

public record ReporteDetalleResponse(Long id, Long usuarioId, String descripcion, double latitud, double longitud,
                                     EstadoReporte estado, Instant creadoEn, List<HistorialResponse> historial) {

    public static ReporteDetalleResponse de(Reporte r) {
        return new ReporteDetalleResponse(r.getId(), r.getUsuarioId(), r.getDescripcion(), r.getLatitud(),
                r.getLongitud(), r.getEstado(), r.getCreadoEn(),
                r.getHistorial().stream().map(HistorialResponse::de).toList());
    }
}
