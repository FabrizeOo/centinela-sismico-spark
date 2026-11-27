package com.centinela.sismico.dominio.modelo;

import java.util.List;

public record ResumenSismico(
        long totalCrudosEnAtlas,
        long totalLimpiosEnGold,
        long sismosCriticosYAltos,
        long alertasTsunamiActivas,
        double magnitudMaximaGlobal,
        long totalReportesCiudadanos,
        AuditoriaSpark auditoriaSpark,
        List<MetricaZona> metricasPorZona
) {}
