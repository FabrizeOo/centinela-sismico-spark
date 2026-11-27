package com.centinela.sismico.infraestructura.adaptadores.salida.mongo;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "reportes_ciudadanos")
public class ReporteCiudadanoDocumento {

    @Id
    private String id;

    @Indexed
    private String codigoEvento;

    private String ubicacionEvento;
    private String autor;
    private String ciudad;
    private String intensidadPercibida;
    private String comentario;

    @Indexed
    private String fechaCreacion;

    public ReporteCiudadanoDocumento() {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getCodigoEvento() { return codigoEvento; }
    public void setCodigoEvento(String codigoEvento) { this.codigoEvento = codigoEvento; }

    public String getUbicacionEvento() { return ubicacionEvento; }
    public void setUbicacionEvento(String ubicacionEvento) { this.ubicacionEvento = ubicacionEvento; }

    public String getAutor() { return autor; }
    public void setAutor(String autor) { this.autor = autor; }

    public String getCiudad() { return ciudad; }
    public void setCiudad(String ciudad) { this.ciudad = ciudad; }

    public String getIntensidadPercibida() { return intensidadPercibida; }
    public void setIntensidadPercibida(String intensidadPercibida) { this.intensidadPercibida = intensidadPercibida; }

    public String getComentario() { return comentario; }
    public void setComentario(String comentario) { this.comentario = comentario; }

    public String getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(String fechaCreacion) { this.fechaCreacion = fechaCreacion; }
}
