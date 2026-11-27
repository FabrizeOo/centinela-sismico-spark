package com.centinela.sismico.aplicacion.servicio;

import com.centinela.sismico.dominio.modelo.EventoSismico;
import com.centinela.sismico.dominio.modelo.MetricaZona;
import com.centinela.sismico.dominio.modelo.ReporteCiudadano;
import com.centinela.sismico.dominio.modelo.ResumenSismico;
import com.centinela.sismico.dominio.puertos.entrada.ReporteCiudadanoUseCase;
import com.centinela.sismico.dominio.puertos.entrada.SismoUseCase;
import com.centinela.sismico.dominio.puertos.salida.NotificadorSismicoPort;
import com.centinela.sismico.dominio.puertos.salida.ReporteCiudadanoRepositorioPort;
import com.centinela.sismico.dominio.puertos.salida.SismoRepositorioPort;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class CentinelaSismicoService implements SismoUseCase, ReporteCiudadanoUseCase {

    private final SismoRepositorioPort sismoRepositorioPort;
    private final ReporteCiudadanoRepositorioPort reporteRepositorioPort;
    private final NotificadorSismicoPort notificadorPort;

    public CentinelaSismicoService(
            SismoRepositorioPort sismoRepositorioPort,
            ReporteCiudadanoRepositorioPort reporteRepositorioPort,
            NotificadorSismicoPort notificadorPort) {
        this.sismoRepositorioPort = sismoRepositorioPort;
        this.reporteRepositorioPort = reporteRepositorioPort;
        this.notificadorPort = notificadorPort;
    }

    @Override
    public List<EventoSismico> buscarSismos(
            String texto,
            String zona,
            String riesgo,
            String profundidad,
            String orden,
            int pagina,
            int tamano) {
        int paginaSegura = Math.max(0, pagina);
        int tamanoSeguro = Math.min(Math.max(1, tamano), 100);
        return sismoRepositorioPort.buscarConFiltros(texto, zona, riesgo, profundidad, orden, paginaSegura, tamanoSeguro);
    }

    @Override
    public Optional<EventoSismico> obtenerDetalle(String codigoEvento) {
        return sismoRepositorioPort.buscarPorId(codigoEvento);
    }

    @Override
    public Optional<EventoSismico> confirmarPercepcion(String codigoEvento) {
        Optional<EventoSismico> actualizado = sismoRepositorioPort.incrementarConfirmacion(codigoEvento);
        actualizado.ifPresent(ev -> notificadorPort.publicarEvento("percepcion", ev));
        return actualizado;
    }

    @Override
    public Optional<EventoSismico> alternarDestacado(String codigoEvento, boolean destacado) {
        Optional<EventoSismico> actualizado = sismoRepositorioPort.actualizarDestacado(codigoEvento, destacado);
        actualizado.ifPresent(ev -> notificadorPort.publicarEvento("destacado", ev));
        return actualizado;
    }

    @Override
    public List<MetricaZona> listarMetricasPorZona() {
        return sismoRepositorioPort.listarMetricasPorZona();
    }

    @Override
    public List<Map<String, Object>> obtenerMuestraCrudaSucias(int limite) {
        int lim = Math.min(Math.max(5, limite), 50);
        return sismoRepositorioPort.obtenerMuestraCrudaSucias(lim);
    }

    @Override
    public ResumenSismico ejecutarLimpiezaSparkBajoDemanda(double minMagnitud, double maxProfundidadKm) {
        double magSegura = Math.min(Math.max(1.0, minMagnitud), 7.0);
        double profSegura = Math.min(Math.max(30.0, maxProfundidadKm), 800.0);
        sismoRepositorioPort.ejecutarPipelineSpark(magSegura, profSegura);
        ResumenSismico resumen = obtenerResumen();
        notificadorPort.publicarEvento("limpieza_spark", resumen);
        return resumen;
    }

    @Override
    public ResumenSismico vaciarDatosLimpiosConservarCrudos() {
        sismoRepositorioPort.limpiarColeccionesGold();
        ResumenSismico resumen = obtenerResumen();
        notificadorPort.publicarEvento("limpieza_spark", resumen);
        return resumen;
    }

    @Override
    public ResumenSismico obtenerResumen() {
        long totalReportes = reporteRepositorioPort.contarTotal();
        return sismoRepositorioPort.calcularResumen(totalReportes);
    }

    @Override
    public List<ReporteCiudadano> listarRecientes(int limite) {
        int limiteSeguro = Math.min(Math.max(1, limite), 80);
        return reporteRepositorioPort.listarRecientes(limiteSeguro);
    }

    @Override
    public List<ReporteCiudadano> listarPorEvento(String codigoEvento) {
        return reporteRepositorioPort.listarPorEvento(codigoEvento);
    }

    @Override
    public ReporteCiudadano publicarReporte(String codigoEvento, String autor, String ciudad, String intensidad, String comentario) {
        if (comentario == null || comentario.isBlank()) {
            throw new IllegalArgumentException("El reporte no puede estar vacío");
        }

        String codigoFinal = (codigoEvento == null || codigoEvento.isBlank()) ? "GENERAL" : codigoEvento.trim();
        String ubicacion = "Monitoreo General";
        if (!"GENERAL".equalsIgnoreCase(codigoFinal)) {
            Optional<EventoSismico> opt = sismoRepositorioPort.buscarPorId(codigoFinal);
            if (opt.isPresent()) {
                ubicacion = "M " + opt.get().getMagnitud() + " · " + opt.get().getUbicacion();
                sismoRepositorioPort.incrementarConfirmacion(codigoFinal);
            }
        }

        String autorLimpio = (autor == null || autor.isBlank()) ? "Ciudadano Anónimo" : autor.trim();
        String ciudadLimpia = (ciudad == null || ciudad.isBlank()) ? "No especificada" : ciudad.trim();
        String intensidadLimpia = (intensidad == null || intensidad.isBlank()) ? "III - Leve" : intensidad.trim();

        ReporteCiudadano nuevo = new ReporteCiudadano(
                null,
                codigoFinal,
                ubicacion,
                autorLimpio,
                ciudadLimpia,
                intensidadLimpia,
                comentario.trim(),
                Instant.now().toString()
        );

        ReporteCiudadano guardado = reporteRepositorioPort.guardar(nuevo);
        notificadorPort.publicarEvento("reporte", guardado);
        return guardado;
    }

    @Override
    public Optional<ReporteCiudadano> editarReporte(String id, String intensidad, String comentario) {
        if (comentario == null || comentario.isBlank()) {
            throw new IllegalArgumentException("El reporte no puede estar vacío");
        }
        String intensidadLimpia = (intensidad == null || intensidad.isBlank()) ? "III - Leve" : intensidad.trim();
        Optional<ReporteCiudadano> editado = reporteRepositorioPort.actualizar(id, intensidadLimpia, comentario.trim());
        editado.ifPresent(r -> notificadorPort.publicarEvento("reporte_actualizado", r));
        return editado;
    }

    @Override
    public boolean eliminarReporte(String id) {
        boolean eliminado = reporteRepositorioPort.eliminarPorId(id);
        if (eliminado) {
            notificadorPort.publicarEvento("reporte_eliminado", Map.of("id", id));
        }
        return eliminado;
    }
}
