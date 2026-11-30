package cl.duoc.incendios.reportes.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReporteActualizarRequest(@NotBlank @Size(max = 1000) String descripcion) {
}
