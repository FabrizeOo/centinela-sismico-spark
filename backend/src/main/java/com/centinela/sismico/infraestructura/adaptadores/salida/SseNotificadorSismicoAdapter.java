package com.centinela.sismico.infraestructura.adaptadores.salida;

import com.centinela.sismico.dominio.puertos.salida.NotificadorSismicoPort;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
public class SseNotificadorSismicoAdapter implements NotificadorSismicoPort {

    private final List<SseEmitter> clientes = new CopyOnWriteArrayList<>();

    public SseEmitter suscribir() {
        SseEmitter emitter = new SseEmitter(0L);
        clientes.add(emitter);
        emitter.onCompletion(() -> clientes.remove(emitter));
        emitter.onTimeout(() -> clientes.remove(emitter));
        emitter.onError(e -> clientes.remove(emitter));
        try {
            emitter.send(SseEmitter.event().name("conectado").data("ok"));
        } catch (IOException e) {
            clientes.remove(emitter);
        }
        return emitter;
    }

    @Override
    public void publicarEvento(String tipo, Object payload) {
        for (SseEmitter emitter : clientes) {
            try {
                emitter.send(SseEmitter.event().name(tipo).data(payload));
            } catch (Exception e) {
                clientes.remove(emitter);
            }
        }
    }
}
