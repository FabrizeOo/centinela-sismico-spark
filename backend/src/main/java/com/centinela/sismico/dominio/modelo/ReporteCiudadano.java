package com.centinela.sismico.dominio.modelo;

public class ReporteCiudadano {

    private String id;
    private String codigoEvento;
    private String ubicacionEvento;
    private String autor;
    private String ciudad;
    private String intensidadPercibida;
    private String comentario;
    private String fechaCreacion;

    public ReporteCiudadano() {
    }

    public ReporteCiudadano(
            String id,
            String codigoEvento,
            String ubicacionEvento,
            String autor,
            String ciudad,
            String intensidadPercibida,
            String comentario,
            String fechaCreacion) {
        this.id = id;
        this.codigoEvento = codigoEvento;
        this.ubicacionEvento = ubicacionEvento;
        this.autor = autor;
        this.ciudad = ciudad;
        this.intensidadPercibida = intensidadPercibida;
        this.comentario = comentario;
        this.fechaCreacion = fechaCreacion;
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
