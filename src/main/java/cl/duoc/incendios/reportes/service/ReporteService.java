package cl.duoc.incendios.reportes.service;

import cl.duoc.incendios.reportes.dto.ReporteActualizarRequest;
import cl.duoc.incendios.reportes.dto.ReporteCrearRequest;
import cl.duoc.incendios.reportes.dto.ReporteDetalleResponse;
import cl.duoc.incendios.reportes.dto.ReporteResponse;
import cl.duoc.incendios.reportes.exception.ConflictoException;
import cl.duoc.incendios.reportes.exception.RecursoNoEncontradoException;
import cl.duoc.incendios.reportes.model.EstadoReporte;
import cl.duoc.incendios.reportes.model.Reporte;
import cl.duoc.incendios.reportes.repository.ReporteRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class ReporteService {

    private final ReporteRepository repository;
    private final ApplicationEventPublisher eventos;

    public ReporteService(ReporteRepository repository, ApplicationEventPublisher eventos) {
        this.repository = repository;
        this.eventos = eventos;
    }

    @Transactional
    public ReporteDetalleResponse crear(Long usuarioId, ReporteCrearRequest req) {
        Reporte r = repository.save(new Reporte(usuarioId, req.descripcion().trim(), req.latitud(),
                req.longitud(), Instant.now().truncatedTo(ChronoUnit.MILLIS)));
        eventos.publishEvent(new ReporteCreadoEvento(r.getId(), r.getUsuarioId(), r.getDescripcion(),
                r.getLatitud(), r.getLongitud(), r.getCreadoEn()));
        return ReporteDetalleResponse.de(r);
    }

    @Transactional(readOnly = true)
    public List<ReporteResponse> listar(Long usuarioId, boolean verTodos) {
        List<Reporte> reportes = verTodos
                ? repository.findAllByOrderByIdDesc()
                : repository.findByUsuarioIdOrderByIdDesc(usuarioId);
        return reportes.stream().map(ReporteResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public ReporteDetalleResponse obtener(Long id, Long usuarioId, boolean verTodos) {
        return ReporteDetalleResponse.de(buscarVisible(id, usuarioId, verTodos));
    }

    @Transactional
    public ReporteDetalleResponse actualizarDescripcion(Long id, Long usuarioId, ReporteActualizarRequest req) {
        Reporte r = buscarVisible(id, usuarioId, false);
        if (r.getEstado() != EstadoReporte.PENDIENTE) {
            throw new ConflictoException("Solo se puede editar un reporte en estado PENDIENTE");
        }
        r.setDescripcion(req.descripcion().trim());
        return ReporteDetalleResponse.de(repository.saveAndFlush(r));
    }

    @Transactional
    public ReporteDetalleResponse cambiarEstado(Long id, EstadoReporte nuevo) {
        Reporte r = repository.findById(id).orElseThrow(() -> noEncontrado(id));
        if (r.getEstado() == nuevo) {
            return ReporteDetalleResponse.de(r);
        }
        if (r.getEstado() != EstadoReporte.PENDIENTE || nuevo == EstadoReporte.PENDIENTE) {
            throw new ConflictoException("Transicion invalida: " + r.getEstado() + " -> " + nuevo);
        }
        r.cambiarEstado(nuevo, Instant.now().truncatedTo(ChronoUnit.MILLIS));
        return ReporteDetalleResponse.de(repository.saveAndFlush(r));
    }

    private Reporte buscarVisible(Long id, Long usuarioId, boolean verTodos) {
        Reporte r = repository.findById(id).orElseThrow(() -> noEncontrado(id));
        if (!verTodos && !r.getUsuarioId().equals(usuarioId)) {
            throw noEncontrado(id);
        }
        return r;
    }

    private RecursoNoEncontradoException noEncontrado(Long id) {
        return new RecursoNoEncontradoException("Reporte " + id + " no encontrado");
    }
}
