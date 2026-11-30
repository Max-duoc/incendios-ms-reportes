package cl.duoc.incendios.reportes.repository;

import cl.duoc.incendios.reportes.model.Reporte;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReporteRepository extends JpaRepository<Reporte, Long> {

    List<Reporte> findAllByOrderByIdDesc();

    List<Reporte> findByUsuarioIdOrderByIdDesc(Long usuarioId);
}
