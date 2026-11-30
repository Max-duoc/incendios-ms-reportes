package cl.duoc.incendios.reportes.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class ReporteEventoListener {

    private static final Logger log = LoggerFactory.getLogger(ReporteEventoListener.class);

    private final ReportePublicador publicador;

    public ReporteEventoListener(ReportePublicador publicador) {
        this.publicador = publicador;
    }

    /** Solo tras el commit. Si SQS falla se registra el error: el reporte ya esta guardado. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void alCrearse(ReporteCreadoEvento evento) {
        try {
            publicador.publicar(evento);
        } catch (Exception e) {
            log.error("No se pudo publicar el reporte {} en SQS; queda guardado sin evento", evento.reporteId(), e);
        }
    }
}
