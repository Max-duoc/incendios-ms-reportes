package cl.duoc.incendios.reportes.controller;

import cl.duoc.incendios.reportes.dto.EstadoRequest;
import cl.duoc.incendios.reportes.dto.ReporteActualizarRequest;
import cl.duoc.incendios.reportes.dto.ReporteCrearRequest;
import cl.duoc.incendios.reportes.dto.ReporteDetalleResponse;
import cl.duoc.incendios.reportes.dto.ReporteResponse;
import cl.duoc.incendios.reportes.service.ReporteService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/reportes")
public class ReporteController {

    private final ReporteService service;

    public ReporteController(ReporteService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<ReporteDetalleResponse> crear(@AuthenticationPrincipal Jwt jwt,
                                                        @Valid @RequestBody ReporteCrearRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.crear(usuarioId(jwt), req));
    }

    @GetMapping
    public List<ReporteResponse> listar(@AuthenticationPrincipal Jwt jwt, Authentication auth) {
        return service.listar(usuarioId(jwt), veTodos(auth));
    }

    @GetMapping("/{id}")
    public ReporteDetalleResponse obtener(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt,
                                          Authentication auth) {
        return service.obtener(id, usuarioId(jwt), veTodos(auth));
    }

    @PutMapping("/{id}")
    public ReporteDetalleResponse actualizar(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt,
                                             @Valid @RequestBody ReporteActualizarRequest req) {
        return service.actualizarDescripcion(id, usuarioId(jwt), req);
    }

    @PutMapping("/{id}/estado")
    public ReporteDetalleResponse cambiarEstado(@PathVariable Long id, @Valid @RequestBody EstadoRequest req) {
        return service.cambiarEstado(id, req.estado());
    }

    private static Long usuarioId(Jwt jwt) {
        try {
            return Long.valueOf(jwt.getSubject());
        } catch (NumberFormatException e) {
            throw new org.springframework.security.access.AccessDeniedException("Token con sub invalido");
        }
    }

    private static boolean veTodos(Authentication auth) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_OPERADOR") || a.getAuthority().equals("ROLE_ADMIN"));
    }
}
