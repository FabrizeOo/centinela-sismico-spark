package com.centinela.sismico.infraestructura.adaptadores.salida.mongo;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "sismos_limpios_gold")
public class SismoGoldDocumento {

    @Id
    private String id;

    private String codigoEvento;

    @Indexed
    private String ubicacion;

    @Indexed
    private String zonaSismica;

    @Indexed
    private double magnitud;

    private String escalaMagnitud;
    private double profundidadKm;

    @Indexed
    private String categoriaProfundidad;

    private double latitud;
    private double longitud;

    @Indexed
    private double indiceSeveridad;

    @Indexed
    private String nivelRiesgo;

    private double energiaTntToneladas;
    private int alertaTsunami;
    private int confirmacionesCiudadanas;
    private int estacionesUsadas;
    private double errorRms;
    private String estadoRevision;
    private String urlUsgs;

    @Indexed
    private long tiempoEpochMs;

    private String fechaIso;
    private boolean destacado;

    public SismoGoldDocumento() {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getCodigoEvento() { return codigoEvento; }
    public void setCodigoEvento(String codigoEvento) { this.codigoEvento = codigoEvento; }

    public String getUbicacion() { return ubicacion; }
    public void setUbicacion(String ubicacion) { this.ubicacion = ubicacion; }

    public String getZonaSismica() { return zonaSismica; }
    public void setZonaSismica(String zonaSismica) { this.zonaSismica = zonaSismica; }

    public double getMagnitud() { return magnitud; }
    public void setMagnitud(double magnitud) { this.magnitud = magnitud; }

    public String getEscalaMagnitud() { return escalaMagnitud; }
    public void setEscalaMagnitud(String escalaMagnitud) { this.escalaMagnitud = escalaMagnitud; }

    public double getProfundidadKm() { return profundidadKm; }
    public void setProfundidadKm(double profundidadKm) { this.profundidadKm = profundidadKm; }

    public String getCategoriaProfundidad() { return categoriaProfundidad; }
    public void setCategoriaProfundidad(String categoriaProfundidad) { this.categoriaProfundidad = categoriaProfundidad; }

    public double getLatitud() { return latitud; }
    public void setLatitud(double latitud) { this.latitud = latitud; }

    public double getLongitud() { return longitud; }
    public void setLongitud(double longitud) { this.longitud = longitud; }

    public double getIndiceSeveridad() { return indiceSeveridad; }
    public void setIndiceSeveridad(double indiceSeveridad) { this.indiceSeveridad = indiceSeveridad; }

    public String getNivelRiesgo() { return nivelRiesgo; }
    public void setNivelRiesgo(String nivelRiesgo) { this.nivelRiesgo = nivelRiesgo; }

    public double getEnergiaTntToneladas() { return energiaTntToneladas; }
    public void setEnergiaTntToneladas(double energiaTntToneladas) { this.energiaTntToneladas = energiaTntToneladas; }

    public int getAlertaTsunami() { return alertaTsunami; }
    public void setAlertaTsunami(int alertaTsunami) { this.alertaTsunami = alertaTsunami; }

    public int getConfirmacionesCiudadanas() { return confirmacionesCiudadanas; }
    public void setConfirmacionesCiudadanas(int confirmacionesCiudadanas) { this.confirmacionesCiudadanas = confirmacionesCiudadanas; }

    public int getEstacionesUsadas() { return estacionesUsadas; }
    public void setEstacionesUsadas(int estacionesUsadas) { this.estacionesUsadas = estacionesUsadas; }

    public double getErrorRms() { return errorRms; }
    public void setErrorRms(double errorRms) { this.errorRms = errorRms; }

    public String getEstadoRevision() { return estadoRevision; }
    public void setEstadoRevision(String estadoRevision) { this.estadoRevision = estadoRevision; }

    public String getUrlUsgs() { return urlUsgs; }
    public void setUrlUsgs(String urlUsgs) { this.urlUsgs = urlUsgs; }

    public long getTiempoEpochMs() { return tiempoEpochMs; }
    public void setTiempoEpochMs(long tiempoEpochMs) { this.tiempoEpochMs = tiempoEpochMs; }

    public String getFechaIso() { return fechaIso; }
    public void setFechaIso(String fechaIso) { this.fechaIso = fechaIso; }

    public boolean isDestacado() { return destacado; }
    public void setDestacado(boolean destacado) { this.destacado = destacado; }
}
