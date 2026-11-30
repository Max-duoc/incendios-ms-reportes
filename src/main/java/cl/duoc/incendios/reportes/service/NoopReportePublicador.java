package cl.duoc.incendios.reportes.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Se usa cuando SQS_ENABLED=false (desarrollo y tests). */
public class NoopReportePublicador implements ReportePublicador {

    private static final Logger log = LoggerFactory.getLogger(NoopReportePublicador.class);

    @Override
    public void publicar(ReporteCreadoEvento evento) {
        log.info("SQS desactivado: no se publica el reporte {}", evento.reporteId());
    }
}
