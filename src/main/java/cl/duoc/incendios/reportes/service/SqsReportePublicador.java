package cl.duoc.incendios.reportes.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;
import software.amazon.awssdk.services.sqs.model.SendMessageResponse;

import java.util.LinkedHashMap;
import java.util.Map;

public class SqsReportePublicador implements ReportePublicador {

    private static final Logger log = LoggerFactory.getLogger(SqsReportePublicador.class);

    private final SqsClient sqs;
    private final String queueUrl;
    private final ObjectMapper mapper;

    public SqsReportePublicador(SqsClient sqs, String queueUrl, ObjectMapper mapper) {
        this.sqs = sqs;
        this.queueUrl = queueUrl;
        this.mapper = mapper;
    }

    @Override
    public void publicar(ReporteCreadoEvento evento) {
        if (queueUrl == null || queueUrl.isBlank()) {
            throw new IllegalStateException("SQS_QUEUE_URL no esta configurada");
        }
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("tipo", "ReporteCreado");
        cuerpo.put("reporteId", evento.reporteId());
        cuerpo.put("usuarioId", evento.usuarioId());
        cuerpo.put("descripcion", evento.descripcion());
        cuerpo.put("latitud", evento.latitud());
        cuerpo.put("longitud", evento.longitud());
        cuerpo.put("creadoEn", evento.creadoEn().toString());
        String json;
        try {
            json = mapper.writeValueAsString(cuerpo);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("No se pudo serializar el evento", e);
        }
        SendMessageResponse r = sqs.sendMessage(SendMessageRequest.builder()
                .queueUrl(queueUrl)
                .messageBody(json)
                .build());
        log.info("Reporte {} publicado en SQS (messageId={})", evento.reporteId(), r.messageId());
    }
}
