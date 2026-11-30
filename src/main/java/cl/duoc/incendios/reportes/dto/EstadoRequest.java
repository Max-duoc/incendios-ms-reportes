package cl.duoc.incendios.reportes.dto;

import cl.duoc.incendios.reportes.model.EstadoReporte;
import jakarta.validation.constraints.NotNull;

public record EstadoRequest(@NotNull EstadoReporte estado) {
}
