package com.centinela.sismico.infraestructura.configuracion;

import com.centinela.sismico.aplicacion.servicio.CentinelaSismicoService;
import com.centinela.sismico.dominio.puertos.salida.NotificadorSismicoPort;
import com.centinela.sismico.dominio.puertos.salida.ReporteCiudadanoRepositorioPort;
import com.centinela.sismico.dominio.puertos.salida.SismoRepositorioPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class HexagonalBeanConfiguration {

    @Bean
    public CentinelaSismicoService centinelaSismicoService(
            SismoRepositorioPort sismoRepositorioPort,
            ReporteCiudadanoRepositorioPort reporteRepositorioPort,
            NotificadorSismicoPort notificadorPort) {
        return new CentinelaSismicoService(sismoRepositorioPort, reporteRepositorioPort, notificadorPort);
    }
}
