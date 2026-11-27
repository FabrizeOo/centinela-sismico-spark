package com.centinela.sismico.dominio.puertos.salida;

import com.centinela.sismico.dominio.modelo.ReporteCiudadano;

import java.util.List;
import java.util.Optional;

public interface ReporteCiudadanoRepositorioPort {

    ReporteCiudadano guardar(ReporteCiudadano reporte);

    List<ReporteCiudadano> listarRecientes(int limite);

    List<ReporteCiudadano> listarPorEvento(String codigoEvento);

    Optional<ReporteCiudadano> actualizar(String id, String intensidad, String comentario);

    boolean eliminarPorId(String id);

    long contarTotal();
}
