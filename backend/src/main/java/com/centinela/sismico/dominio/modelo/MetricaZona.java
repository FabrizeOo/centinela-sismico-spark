package com.centinela.sismico.dominio.modelo;

public record MetricaZona(
        String id,
        int rankRiesgo,
        String zonaSismica,
        long totalSismos,
        double magnitudMaxima,
        double magnitudPromedio,
        double profundidadPromedioKm,
        long sismosSuperficiales,
        long sismosAltoRiesgo,
        long alertasTsunami,
        double severidadPromedio
) {}
