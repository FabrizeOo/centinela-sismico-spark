package com.centinela.sismico.infraestructura.adaptadores.entrada;

import com.centinela.sismico.dominio.modelo.EventoSismico;
import com.centinela.sismico.dominio.modelo.MetricaZona;
import com.centinela.sismico.dominio.modelo.ResumenSismico;
import com.centinela.sismico.dominio.puertos.entrada.SismoUseCase;
import com.centinela.sismico.infraestructura.adaptadores.salida.SseNotificadorSismicoAdapter;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/sismos")
@CrossOrigin(origins = "*")
public class SismoController {

    private final SismoUseCase sismoUseCase;
    private final SseNotificadorSismicoAdapter sseNotificador;

    public SismoController(SismoUseCase sismoUseCase, SseNotificadorSismicoAdapter sseNotificador) {
        this.sismoUseCase = sismoUseCase;
        this.sseNotificador = sseNotificador;
    }

    @GetMapping
    public List<EventoSismico> buscarSismos(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "TODAS") String zona,
            @RequestParam(defaultValue = "TODOS") String riesgo,
            @RequestParam(defaultValue = "TODAS") String profundidad,
            @RequestParam(defaultValue = "RECIENTES") String orden,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "25") int tamano) {
        return sismoUseCase.buscarSismos(q, zona, riesgo, profundidad, orden, pagina, tamano);
    }

    @GetMapping("/{codigoEvento}")
    public ResponseEntity<EventoSismico> obtenerDetalle(@PathVariable String codigoEvento) {
        return sismoUseCase.obtenerDetalle(codigoEvento)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/crudos-muestra")
    public List<Map<String, Object>> obtenerMuestraCruda(@RequestParam(defaultValue = "12") int limite) {
        return sismoUseCase.obtenerMuestraCrudaSucias(limite);
    }

    @PostMapping("/limpiar-spark")
    public ResumenSismico ejecutarLimpiezaSpark(
            @RequestParam(defaultValue = "2.5") double minMag,
            @RequestParam(defaultValue = "700") double maxProf) {
        return sismoUseCase.ejecutarLimpiezaSparkBajoDemanda(minMag, maxProf);
    }

    @DeleteMapping("/limpios")
    public ResumenSismico vaciarDatosLimpios() {
        return sismoUseCase.vaciarDatosLimpiosConservarCrudos();
    }

    @PostMapping("/{codigoEvento}/sentido")
    public ResponseEntity<EventoSismico> confirmarPercepcion(@PathVariable String codigoEvento) {
        return sismoUseCase.confirmarPercepcion(codigoEvento)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PatchMapping("/{codigoEvento}/destacar")
    public ResponseEntity<EventoSismico> alternarDestacado(
            @PathVariable String codigoEvento,
            @RequestBody Map<String, Boolean> body) {
        boolean destacado = Boolean.TRUE.equals(body.get("destacado"));
        return sismoUseCase.alternarDestacado(codigoEvento, destacado)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/zonas")
    public List<MetricaZona> listarMetricasPorZona() {
        return sismoUseCase.listarMetricasPorZona();
    }

    @GetMapping("/resumen")
    public ResumenSismico obtenerResumen() {
        return sismoUseCase.obtenerResumen();
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamTiempoReal() {
        return sseNotificador.suscribir();
    }
}
