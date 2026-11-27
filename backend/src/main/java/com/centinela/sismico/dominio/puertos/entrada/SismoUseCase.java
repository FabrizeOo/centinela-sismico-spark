package com.centinela.sismico.dominio.puertos.entrada;

import com.centinela.sismico.dominio.modelo.EventoSismico;
import com.centinela.sismico.dominio.modelo.MetricaZona;
import com.centinela.sismico.dominio.modelo.ResumenSismico;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface SismoUseCase {

    List<EventoSismico> buscarSismos(
            String texto,
            String zona,
            String riesgo,
            String profundidad,
            String orden,
            int pagina,
            int tamano
    );

    Optional<EventoSismico> obtenerDetalle(String codigoEvento);

    Optional<EventoSismico> confirmarPercepcion(String codigoEvento);

    Optional<EventoSismico> alternarDestacado(String codigoEvento, boolean destacado);

    List<MetricaZona> listarMetricasPorZona();

    List<Map<String, Object>> obtenerMuestraCrudaSucias(int limite);

    ResumenSismico ejecutarLimpiezaSparkBajoDemanda(double minMagnitud, double maxProfundidadKm);

    ResumenSismico vaciarDatosLimpiosConservarCrudos();

    ResumenSismico obtenerResumen();
}
