package com.centinela.sismico.dominio.modelo;

public record AuditoriaSpark(
        String sparkVersion,
        String fechaEjecucion,
        double tiempoEjecucionSegundos,
        long registrosCrudosTotales,
        long duplicadosEliminados,
        long nulosYRuidoDescartados,
        long outliersProfundidadDescartados,
        long registrosLimpiosValidados,
        long registrosGoldPublicados,
        double porcentajeDatosValidos
) {}
