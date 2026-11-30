package cl.duoc.incendios.reportes;

import cl.duoc.incendios.reportes.dto.ReporteCrearRequest;
import cl.duoc.incendios.reportes.repository.ReporteRepository;
import cl.duoc.incendios.reportes.service.ReporteCreadoEvento;
import cl.duoc.incendios.reportes.service.ReportePublicador;
import cl.duoc.incendios.reportes.service.ReporteService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ReporteApiTest {

    private static final String BODY = "{\"descripcion\":\"Humo en el cerro\",\"latitud\":-33.4,\"longitud\":-70.6}";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired ReporteRepository repository;
    @Autowired ReporteService service;
    @Autowired TransactionTemplate tx;
    @Value("${app.jwt.secret}") String secret;

    @MockitoBean ReportePublicador publicador;

    @BeforeEach
    void limpiar() {
        repository.deleteAll();
    }

    private String token(long sub, String rol, String clave, long expiraEnMs) throws Exception {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .issuer("ms-usuarios").subject(String.valueOf(sub))
                .claim("email", "u" + sub + "@test.cl").claim("rol", rol)
                .issueTime(new Date()).expirationTime(new Date(System.currentTimeMillis() + expiraEnMs))
                .build();
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        jwt.sign(new MACSigner(clave.getBytes(StandardCharsets.UTF_8)));
        return "Bearer " + jwt.serialize();
    }

    private String bearer(long sub, String rol) throws Exception {
        return token(sub, rol, secret, 3_600_000);
    }

    private long crear(long usuario) throws Exception {
        MvcResult r = mvc.perform(post("/api/reportes").header("Authorization", bearer(usuario, "CIUDADANO"))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated()).andReturn();
        return mapper.readTree(r.getResponse().getContentAsString()).get("id").asLong();
    }

    @Test
    void crearReporte_201_conUsuarioDelJwt_yPublicaEvento() throws Exception {
        mvc.perform(post("/api/reportes").header("Authorization", bearer(7, "CIUDADANO"))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(header().exists("X-Instance"))
                .andExpect(jsonPath("$.usuarioId").value(7))
                .andExpect(jsonPath("$.estado").value("PENDIENTE"))
                .andExpect(jsonPath("$.historial.length()").value(1));

        ArgumentCaptor<ReporteCreadoEvento> cap = ArgumentCaptor.forClass(ReporteCreadoEvento.class);
        verify(publicador, times(1)).publicar(cap.capture());
        assertEquals(7L, cap.getValue().usuarioId());
        assertEquals(-33.4, cap.getValue().latitud());
    }

    @Test
    void eventoSoloSePublicaTrasElCommit() {
        tx.executeWithoutResult(s -> {
            service.crear(1L, new ReporteCrearRequest("dentro de la tx", 10.0, 20.0));
            verifyNoInteractions(publicador); // aun no hay commit
        });
        verify(publicador, times(1)).publicar(any());
    }

    @Test
    void siHayRollbackNoSePublica() {
        try {
            tx.executeWithoutResult(s -> {
                service.crear(1L, new ReporteCrearRequest("se revierte", 10.0, 20.0));
                throw new IllegalStateException("fallo forzado");
            });
        } catch (IllegalStateException esperado) {
            // rollback
        }
        verify(publicador, never()).publicar(any());
        assertEquals(0, repository.count());
    }

    @Test
    void falloDeSqsNoPierdeElReporte() throws Exception {
        doThrow(new RuntimeException("SQS caido")).when(publicador).publicar(any());

        long id = crear(3);

        verify(publicador, times(1)).publicar(any());
        mvc.perform(get("/api/reportes/" + id).header("Authorization", bearer(3, "CIUDADANO")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.descripcion").value("Humo en el cerro"));
        assertEquals(1, repository.count());
    }

    @Test
    void sinToken_401_conJson() throws Exception {
        mvc.perform(get("/api/reportes"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.mensaje").exists());
    }

    @Test
    void tokenFirmadoConOtraClaveOVencido_401() throws Exception {
        String otra = "otra-clave-distinta-de-32-bytes-minimo-xyz";
        mvc.perform(get("/api/reportes").header("Authorization", token(1, "CIUDADANO", otra, 3_600_000)))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/reportes").header("Authorization", token(1, "CIUDADANO", secret, -120_000)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void operadorNoPuedeCrear_403() throws Exception {
        mvc.perform(post("/api/reportes").header("Authorization", bearer(2, "OPERADOR"))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
        verifyNoInteractions(publicador);
    }

    @Test
    void latitudFueraDeRango_400() throws Exception {
        mvc.perform(post("/api/reportes").header("Authorization", bearer(1, "CIUDADANO"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"descripcion\":\"x\",\"latitud\":95,\"longitud\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void ciudadanoNoVeReporteAjeno_404_peroOperadorSi() throws Exception {
        long id = crear(10);
        mvc.perform(get("/api/reportes/" + id).header("Authorization", bearer(11, "CIUDADANO")))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/reportes").header("Authorization", bearer(11, "CIUDADANO")))
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/reportes/" + id).header("Authorization", bearer(2, "OPERADOR")))
                .andExpect(status().isOk());
        mvc.perform(get("/api/reportes").header("Authorization", bearer(1, "ADMIN")))
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void cambioDeEstado_idempotente_y409EnOtroCambio() throws Exception {
        long id = crear(10);
        String op = bearer(2, "OPERADOR");
        String url = "/api/reportes/" + id + "/estado";

        mvc.perform(put(url).header("Authorization", op).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"CONFIRMADO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CONFIRMADO"))
                .andExpect(jsonPath("$.historial.length()").value(2));
        mvc.perform(put(url).header("Authorization", op).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"CONFIRMADO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.historial.length()").value(2));
        mvc.perform(put(url).header("Authorization", op).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"DESCARTADO\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
        mvc.perform(put(url).header("Authorization", bearer(10, "CIUDADANO"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"DESCARTADO\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void editarDescripcion_soloDuenioYSoloPendiente() throws Exception {
        long id = crear(10);
        String dueno = bearer(10, "CIUDADANO");
        String url = "/api/reportes/" + id;

        mvc.perform(put(url).header("Authorization", dueno).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"descripcion\":\"Nueva descripcion\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.descripcion").value("Nueva descripcion"));
        mvc.perform(put(url).header("Authorization", bearer(11, "CIUDADANO"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"descripcion\":\"hack\"}"))
                .andExpect(status().isNotFound());

        mvc.perform(put(url + "/estado").header("Authorization", bearer(2, "OPERADOR"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"DESCARTADO\"}"));
        mvc.perform(put(url).header("Authorization", dueno).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"descripcion\":\"tarde\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void healthEsPublico() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }
}
