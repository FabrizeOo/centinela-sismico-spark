package com.centinela.sismico.dominio.puertos.salida;

import com.centinela.sismico.dominio.modelo.EventoSismico;
import com.centinela.sismico.dominio.modelo.MetricaZona;
import com.centinela.sismico.dominio.modelo.ResumenSismico;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface SismoRepositorioPort {

    List<EventoSismico> buscarConFiltros(
            String texto,
            String zona,
            String riesgo,
            String profundidad,
            String orden,
            int pagina,
            int tamano
    );

    Optional<EventoSismico> buscarPorId(String codigoEvento);

    Optional<EventoSismico> incrementarConfirmacion(String codigoEvento);

    Optional<EventoSismico> actualizarDestacado(String codigoEvento, boolean destacado);

    List<MetricaZona> listarMetricasPorZona();

    default List<Map<String, Object>> obtenerMuestraCrudaSucias(int limite) {
        return List.of();
    }

    default void ejecutarPipelineSpark(double minMagnitud, double maxProfundidadKm) {
    }

    default void limpiarColeccionesGold() {
    }

    ResumenSismico calcularResumen(long totalReportesCiudadanos);
}
