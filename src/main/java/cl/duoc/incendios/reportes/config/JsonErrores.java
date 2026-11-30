package cl.duoc.incendios.reportes.config;

import cl.duoc.incendios.reportes.dto.ErrorRespuesta;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

final class JsonErrores {

    private JsonErrores() {
    }

    static void escribir(HttpServletResponse response, ObjectMapper mapper, HttpStatus status, String mensaje)
            throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        mapper.writeValue(response.getOutputStream(),
                new ErrorRespuesta(status.value(), status.getReasonPhrase(), mensaje));
    }
}
