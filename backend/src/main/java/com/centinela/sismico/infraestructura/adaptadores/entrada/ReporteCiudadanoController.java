package com.centinela.sismico.infraestructura.adaptadores.entrada;

import com.centinela.sismico.dominio.modelo.ReporteCiudadano;
import com.centinela.sismico.dominio.puertos.entrada.ReporteCiudadanoUseCase;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reportes")
@CrossOrigin(origins = "*")
public class ReporteCiudadanoController {

    private final ReporteCiudadanoUseCase reporteUseCase;

    public ReporteCiudadanoController(ReporteCiudadanoUseCase reporteUseCase) {
        this.reporteUseCase = reporteUseCase;
    }

    @GetMapping
    public List<ReporteCiudadano> listarRecientes(@RequestParam(defaultValue = "30") int limite) {
        return reporteUseCase.listarRecientes(limite);
    }

    @GetMapping("/evento/{codigoEvento}")
    public List<ReporteCiudadano> listarPorEvento(@PathVariable String codigoEvento) {
        return reporteUseCase.listarPorEvento(codigoEvento);
    }

    @PostMapping
    public ResponseEntity<ReporteCiudadano> publicar(@RequestBody NuevoReporteRequest req) {
        ReporteCiudadano creado = reporteUseCase.publicarReporte(
                req.codigoEvento(),
                req.autor(),
                req.ciudad(),
                req.intensidadPercibida(),
                req.comentario()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ReporteCiudadano> editar(
            @PathVariable String id,
            @RequestBody EditarReporteRequest req) {
        return reporteUseCase.editarReporte(id, req.intensidadPercibida(), req.comentario())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable String id) {
        return reporteUseCase.eliminarReporte(id)
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }

    public record NuevoReporteRequest(
            String codigoEvento,
            String autor,
            String ciudad,
            String intensidadPercibida,
            String comentario
    ) {}

    public record EditarReporteRequest(
            String intensidadPercibida,
            String comentario
    ) {}
}
