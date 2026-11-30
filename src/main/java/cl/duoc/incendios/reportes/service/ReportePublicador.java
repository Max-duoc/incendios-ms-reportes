package cl.duoc.incendios.reportes.service;

public interface ReportePublicador {

    /** Publica el evento; lanza una excepcion si no se pudo enviar. */
    void publicar(ReporteCreadoEvento evento);
}
