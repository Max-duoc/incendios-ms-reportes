package cl.duoc.incendios.reportes.service;

import java.time.Instant;

/** Evento de dominio publicado dentro de la transaccion y atendido tras el commit. */
public record ReporteCreadoEvento(Long reporteId, Long usuarioId, String descripcion, double latitud,
                                  double longitud, Instant creadoEn) {
}
