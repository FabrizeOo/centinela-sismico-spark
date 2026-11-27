package com.centinela.sismico.dominio.puertos.salida;

public interface NotificadorSismicoPort {

    void publicarEvento(String tipo, Object payload);
}
