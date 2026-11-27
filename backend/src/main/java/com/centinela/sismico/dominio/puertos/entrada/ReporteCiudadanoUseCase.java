package com.centinela.sismico.dominio.puertos.entrada;

import com.centinela.sismico.dominio.modelo.ReporteCiudadano;

import java.util.List;
import java.util.Optional;

public interface ReporteCiudadanoUseCase {

    List<ReporteCiudadano> listarRecientes(int limite);

    List<ReporteCiudadano> listarPorEvento(String codigoEvento);

    ReporteCiudadano publicarReporte(String codigoEvento, String autor, String ciudad, String intensidad, String comentario);

    Optional<ReporteCiudadano> editarReporte(String id, String intensidad, String comentario);

    boolean eliminarReporte(String id);
}
