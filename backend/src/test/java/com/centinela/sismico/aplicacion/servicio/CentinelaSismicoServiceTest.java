package com.centinela.sismico.aplicacion.servicio;

import com.centinela.sismico.dominio.modelo.AuditoriaSpark;
import com.centinela.sismico.dominio.modelo.EventoSismico;
import com.centinela.sismico.dominio.modelo.MetricaZona;
import com.centinela.sismico.dominio.modelo.ReporteCiudadano;
import com.centinela.sismico.dominio.modelo.ResumenSismico;
import com.centinela.sismico.dominio.puertos.salida.NotificadorSismicoPort;
import com.centinela.sismico.dominio.puertos.salida.ReporteCiudadanoRepositorioPort;
import com.centinela.sismico.dominio.puertos.salida.SismoRepositorioPort;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class CentinelaSismicoServiceTest {

    @Test
    void confirmarPercepcionYPublicarReporteCiudadanoEmiteEventos() {
        List<String> eventos = new ArrayList<>();
        EventoSismico sample = new EventoSismico();
        sample.setCodigoEvento("us7000test");
        sample.setUbicacion("42 km SW of Mala, Peru");
        sample.setMagnitud(5.6);
        sample.setConfirmacionesCiudadanas(14);

        SismoRepositorioPort repoSismos = new SismoRepositorioPort() {
            @Override public List<EventoSismico> buscarConFiltros(String q, String z, String r, String pr, String o, int p, int t) { return List.of(sample); }
            @Override public Optional<EventoSismico> buscarPorId(String id) { return Optional.of(sample); }
            @Override public Optional<EventoSismico> incrementarConfirmacion(String id) {
                sample.setConfirmacionesCiudadanas(sample.getConfirmacionesCiudadanas() + 1);
                return Optional.of(sample);
            }
            @Override public Optional<EventoSismico> actualizarDestacado(String id, boolean d) { return Optional.of(sample); }
            @Override public List<MetricaZona> listarMetricasPorZona() { return List.of(); }
            @Override public ResumenSismico calcularResumen(long rep) {
                return new ResumenSismico(82000, 12000, 420, 8, 7.6, rep,
                        new AuditoriaSpark("3.5.3", "2026-11-25", 12.0, 82000, 2400, 9100, 80, 70420, 12000, 85.8),
                        List.of());
            }
        };

        ReporteCiudadanoRepositorioPort repoReportes = new ReporteCiudadanoRepositorioPort() {
            @Override public ReporteCiudadano guardar(ReporteCiudadano r) { r.setId("rep-1"); return r; }
            @Override public List<ReporteCiudadano> listarRecientes(int l) { return List.of(); }
            @Override public List<ReporteCiudadano> listarPorEvento(String id) { return List.of(); }
            @Override public Optional<ReporteCiudadano> actualizar(String id, String i, String c) { return Optional.empty(); }
            @Override public boolean eliminarPorId(String id) { return true; }
            @Override public long contarTotal() { return 1; }
        };

        NotificadorSismicoPort notificador = (tipo, payload) -> eventos.add(tipo);

        CentinelaSismicoService service = new CentinelaSismicoService(repoSismos, repoReportes, notificador);

        Optional<EventoSismico> conf = service.confirmarPercepcion("us7000test");
        assertTrue(conf.isPresent());
        assertEquals(15, conf.get().getConfirmacionesCiudadanas());

        ReporteCiudadano creado = service.publicarReporte("us7000test", "Defensa Civil", "Cañete", "V - Fuerte", "Movimiento fuerte sentido en la costa");
        assertTrue(creado.getUbicacionEvento().contains("Mala, Peru"));
        assertEquals(List.of("percepcion", "reporte"), eventos);
    }
}
