package com.centinela.sismico.infraestructura.adaptadores.salida.mongo;

import com.centinela.sismico.dominio.modelo.ReporteCiudadano;
import com.centinela.sismico.dominio.puertos.salida.ReporteCiudadanoRepositorioPort;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
public class MongoReporteCiudadanoAdapter implements ReporteCiudadanoRepositorioPort {

    private final MongoTemplate mongoTemplate;

    public MongoReporteCiudadanoAdapter(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public ReporteCiudadano guardar(ReporteCiudadano r) {
        ReporteCiudadanoDocumento doc = new ReporteCiudadanoDocumento();
        doc.setCodigoEvento(r.getCodigoEvento());
        doc.setUbicacionEvento(r.getUbicacionEvento());
        doc.setAutor(r.getAutor());
        doc.setCiudad(r.getCiudad());
        doc.setIntensidadPercibida(r.getIntensidadPercibida());
        doc.setComentario(r.getComentario());
        doc.setFechaCreacion(r.getFechaCreacion());

        ReporteCiudadanoDocumento guardado = mongoTemplate.save(doc);
        return mapearADominio(guardado);
    }

    @Override
    public List<ReporteCiudadano> listarRecientes(int limite) {
        Query q = new Query().with(Sort.by(Sort.Order.desc("fechaCreacion"))).limit(limite);
        return mongoTemplate.find(q, ReporteCiudadanoDocumento.class)
                .stream()
                .map(this::mapearADominio)
                .collect(Collectors.toList());
    }

    @Override
    public List<ReporteCiudadano> listarPorEvento(String codigoEvento) {
        Query q = Query.query(Criteria.where("codigoEvento").is(codigoEvento))
                .with(Sort.by(Sort.Order.desc("fechaCreacion")));
        return mongoTemplate.find(q, ReporteCiudadanoDocumento.class)
                .stream()
                .map(this::mapearADominio)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<ReporteCiudadano> actualizar(String id, String intensidad, String comentario) {
        ReporteCiudadanoDocumento doc = mongoTemplate.findById(id, ReporteCiudadanoDocumento.class);
        if (doc == null) {
            return Optional.empty();
        }
        doc.setIntensidadPercibida(intensidad);
        doc.setComentario(comentario);
        return Optional.of(mapearADominio(mongoTemplate.save(doc)));
    }

    @Override
    public boolean eliminarPorId(String id) {
        if (id == null) return false;
        long borrados = mongoTemplate.remove(
                Query.query(Criteria.where("_id").is(id)),
                ReporteCiudadanoDocumento.class
        ).getDeletedCount();
        return borrados > 0;
    }

    @Override
    public long contarTotal() {
        return mongoTemplate.getCollection("reportes_ciudadanos").estimatedDocumentCount();
    }

    private ReporteCiudadano mapearADominio(ReporteCiudadanoDocumento doc) {
        return new ReporteCiudadano(
                doc.getId(),
                doc.getCodigoEvento(),
                doc.getUbicacionEvento(),
                doc.getAutor(),
                doc.getCiudad(),
                doc.getIntensidadPercibida(),
                doc.getComentario(),
                doc.getFechaCreacion()
        );
    }
}
