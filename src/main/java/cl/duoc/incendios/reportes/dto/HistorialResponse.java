package cl.duoc.incendios.reportes.dto;

import cl.duoc.incendios.reportes.model.EstadoReporte;
import cl.duoc.incendios.reportes.model.HistorialEstado;

import java.time.Instant;

public record HistorialResponse(Long id, EstadoReporte estado, Instant fecha) {

    public static HistorialResponse de(HistorialEstado h) {
        return new HistorialResponse(h.getId(), h.getEstado(), h.getFecha());
    }
}
