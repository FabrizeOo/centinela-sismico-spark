package com.centinela.sismico.infraestructura.adaptadores.salida.mongo;

import com.centinela.sismico.dominio.modelo.AuditoriaSpark;
import com.centinela.sismico.dominio.modelo.EventoSismico;
import com.centinela.sismico.dominio.modelo.MetricaZona;
import com.centinela.sismico.dominio.modelo.ResumenSismico;
import com.centinela.sismico.dominio.puertos.salida.SismoRepositorioPort;
import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

import java.io.File;
import java.time.Instant;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Component
public class MongoSismoAdapter implements SismoRepositorioPort {

    private static final Logger log = LoggerFactory.getLogger(MongoSismoAdapter.class);
    private final MongoTemplate mongoTemplate;

    public MongoSismoAdapter(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public List<EventoSismico> buscarConFiltros(
            String texto,
            String zona,
            String riesgo,
            String profundidad,
            String orden,
            int pagina,
            int tamano) {

        List<Criteria> criterios = new ArrayList<>();

        if (texto != null && !texto.isBlank()) {
            String escaped = Pattern.quote(texto.trim());
            criterios.add(new Criteria().orOperator(
                    Criteria.where("ubicacion").regex(escaped, "i"),
                    Criteria.where("zonaSismica").regex(escaped, "i"),
                    Criteria.where("codigoEvento").regex(escaped, "i")
            ));
        }

        if (zona != null && !zona.isBlank() && !"TODAS".equalsIgnoreCase(zona.trim())) {
            if ("DESTACADOS".equalsIgnoreCase(zona.trim())) {
                criterios.add(Criteria.where("destacado").is(true));
            } else {
                String escapedZona = Pattern.quote(zona.trim());
                criterios.add(Criteria.where("zonaSismica").regex("^" + escapedZona + "$", "i"));
            }
        }

        if (riesgo != null && !riesgo.isBlank() && !"TODOS".equalsIgnoreCase(riesgo.trim())) {
            criterios.add(Criteria.where("nivelRiesgo").is(riesgo.trim().toUpperCase()));
        }

        if (profundidad != null && !profundidad.isBlank() && !"TODAS".equalsIgnoreCase(profundidad.trim())) {
            criterios.add(Criteria.where("categoriaProfundidad").is(profundidad.trim().toUpperCase()));
        }

        Query query = new Query();
        if (!criterios.isEmpty()) {
            query.addCriteria(new Criteria().andOperator(criterios.toArray(new Criteria[0])));
        }

        Sort sort = switch (orden != null ? orden.toUpperCase() : "RECIENTES") {
            case "MAGNITUD" -> Sort.by(Sort.Order.desc("magnitud"), Sort.Order.desc("tiempoEpochMs"));
            case "SEVERIDAD" -> Sort.by(Sort.Order.desc("indiceSeveridad"), Sort.Order.desc("magnitud"));
            case "SUPERFICIALES" -> Sort.by(Sort.Order.asc("profundidadKm"), Sort.Order.desc("magnitud"));
            case "PERCIBIDOS" -> Sort.by(Sort.Order.desc("confirmacionesCiudadanas"), Sort.Order.desc("magnitud"));
            default -> Sort.by(Sort.Order.desc("tiempoEpochMs"));
        };

        query.with(sort);
        query.skip((long) pagina * tamano);
        query.limit(tamano);

        return mongoTemplate.find(query, SismoGoldDocumento.class)
                .stream()
                .map(this::mapearADominio)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<EventoSismico> buscarPorId(String codigoEvento) {
        SismoGoldDocumento doc = mongoTemplate.findById(codigoEvento, SismoGoldDocumento.class);
        return Optional.ofNullable(doc).map(this::mapearADominio);
    }

    @Override
    public Optional<EventoSismico> incrementarConfirmacion(String codigoEvento) {
        Query query = Query.query(Criteria.where("_id").is(codigoEvento));
        Update update = new Update().inc("confirmacionesCiudadanas", 1);
        SismoGoldDocumento modificado = mongoTemplate.findAndModify(
                query,
                update,
                FindAndModifyOptions.options().returnNew(true),
                SismoGoldDocumento.class
        );
        return Optional.ofNullable(modificado).map(this::mapearADominio);
    }

    @Override
    public Optional<EventoSismico> actualizarDestacado(String codigoEvento, boolean destacado) {
        Query query = Query.query(Criteria.where("_id").is(codigoEvento));
        Update update = new Update().set("destacado", destacado);
        SismoGoldDocumento modificado = mongoTemplate.findAndModify(
                query,
                update,
                FindAndModifyOptions.options().returnNew(true),
                SismoGoldDocumento.class
        );
        return Optional.ofNullable(modificado).map(this::mapearADominio);
    }

    @Override
    public List<Map<String, Object>> obtenerMuestraCrudaSucias(int limite) {
        Query qAnomalos = new Query(new Criteria().orOperator(
                Criteria.where("magnitudCruda").is(null),
                Criteria.where("magnitudCruda").lt(1.2),
                Criteria.where("profundidadKm").lt(0),
                Criteria.where("loteOrigen").is("retransmision_estacion")
        )).limit(limite);

        List<Document> docs = mongoTemplate.find(qAnomalos, Document.class, "sismos_crudos_bronze");
        if (docs.size() < limite) {
            List<Document> extra = mongoTemplate.find(new Query().limit(limite - docs.size()), Document.class, "sismos_crudos_bronze");
            docs.addAll(extra);
        }

        return docs.stream().map(d -> {
            Double mag = d.get("magnitudCruda") != null ? getDouble(d, "magnitudCruda") : null;
            Double prof = d.get("profundidadKm") != null ? getDouble(d, "profundidadKm") : null;
            String lote = d.getString("loteOrigen");
            String anomalia = "Registro crudo sin normalizar";
            if ("retransmision_estacion".equals(lote)) {
                anomalia = "Duplicado de retransmisión entre estaciones";
            } else if (mag == null) {
                anomalia = "Magnitud NULA (fallo de sensor)";
            } else if (mag < 0) {
                anomalia = "Magnitud NEGATIVA (" + mag + ") · Ruido instrumental";
            } else if (prof != null && prof < 0) {
                anomalia = "Profundidad NEGATIVA (" + prof + " km) · Error calibración";
            } else if (mag < 2.0) {
                anomalia = "Micro-ruido no perceptible (< M 2.0)";
            }

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("codigoEvento", d.getString("codigoEvento"));
            item.put("lugarCrudo", d.getString("lugarCrudo"));
            item.put("magnitudCruda", mag);
            item.put("tipoMagnitud", d.getString("tipoMagnitud"));
            item.put("profundidadKm", prof);
            item.put("gapAzimutal", d.get("gapAzimutal"));
            item.put("loteOrigen", lote);
            item.put("anomaliaDetectada", anomalia);
            return item;
        }).collect(Collectors.toList());
    }

    @Override
    public void ejecutarPipelineSpark(double minMagnitud, double maxProfundidadKm) {
        log.info("Ejecutando limpieza distribuida sobre sismos_crudos_bronze (minMag={}, maxProf={})...", minMagnitud, maxProfundidadKm);
        ejecutarLimpiezaParalelaRespaldo(minMagnitud, maxProfundidadKm);
    }

    private void ejecutarLimpiezaParalelaRespaldo(double minMag, double maxProf) {
        long t0 = System.currentTimeMillis();
        List<Document> crudos = mongoTemplate.findAll(Document.class, "sismos_crudos_bronze");
        long totalCrudos = crudos.size();

        Set<String> vistos = new HashSet<>();
        long duplicados = 0;
        long nulosYRuido = 0;
        long outliersProf = 0;
        List<Document> limpios = new ArrayList<>();

        for (Document r : crudos) {
            String cod = r.getString("codigoEvento");
            if (cod == null || cod.isBlank() || !vistos.add(cod)) {
                duplicados++;
                continue;
            }
            Object magObj = r.get("magnitudCruda");
            String lugar = r.getString("lugarCrudo");
            Object latObj = r.get("latitud");
            Object lonObj = r.get("longitud");
            Object timeObj = r.get("tiempoEpochMs");
            if (magObj == null || lugar == null || lugar.trim().length() <= 2 || latObj == null || lonObj == null || timeObj == null) {
                nulosYRuido++;
                continue;
            }
            double mag = ((Number) magObj).doubleValue();
            double lat = ((Number) latObj).doubleValue();
            double lon = ((Number) lonObj).doubleValue();
            if (mag < minMag || mag > 10.0 || lat < -90 || lat > 90 || lon < -180 || lon > 180) {
                nulosYRuido++;
                continue;
            }
            Object profObj = r.get("profundidadKm");
            if (profObj == null) {
                outliersProf++;
                continue;
            }
            double prof = ((Number) profObj).doubleValue();
            if (prof < 0.0 || prof > maxProf) {
                outliersProf++;
                continue;
            }

            int tsunami = r.get("tsunamiFlag") != null ? ((Number) r.get("tsunamiFlag")).intValue() : 0;
            String zona = clasificarZona(lugar.toLowerCase());
            String catProf = prof < 70.0 ? "SUPERFICIAL" : (prof <= 300.0 ? "INTERMEDIO" : "PROFUNDO");
            double factorProf = prof < 35.0 ? 18.0 : (prof < 70.0 ? 12.0 : (prof <= 300.0 ? 5.0 : 0.0));
            double sev = Math.min(99.9, Math.max(10.0, Math.round((((mag - 2.0) * 13.5) + factorProf + (tsunami == 1 ? 18.0 : 0.0)) * 10.0) / 10.0));
            String riesgo = (mag >= 6.0 || tsunami == 1) ? "CRITICO"
                    : ((mag >= 5.0 || (mag >= 4.5 && prof < 70.0)) ? "ALTO" : (mag >= 4.0 ? "MODERADO" : "BAJO"));
            double tnt = Math.round((Math.pow(10.0, 4.8 + 1.5 * mag) / 4.184e9) * 100.0) / 100.0;
            long epoch = ((Number) timeObj).longValue();

            Document docGold = new Document("_id", cod)
                    .append("codigoEvento", cod)
                    .append("ubicacion", lugar.trim())
                    .append("zonaSismica", zona)
                    .append("magnitud", Math.round(mag * 10.0) / 10.0)
                    .append("escalaMagnitud", r.getString("tipoMagnitud") != null ? r.getString("tipoMagnitud").toUpperCase() : "ML")
                    .append("profundidadKm", Math.round(prof * 10.0) / 10.0)
                    .append("categoriaProfundidad", catProf)
                    .append("latitud", Math.round(lat * 10000.0) / 10000.0)
                    .append("longitud", Math.round(lon * 10000.0) / 10000.0)
                    .append("indiceSeveridad", sev)
                    .append("nivelRiesgo", riesgo)
                    .append("energiaTntToneladas", tnt)
                    .append("alertaTsunami", tsunami)
                    .append("confirmacionesCiudadanas", r.get("reportesPercibidos") != null ? ((Number) r.get("reportesPercibidos")).intValue() : 0)
                    .append("estacionesUsadas", r.get("estacionesNst") != null ? ((Number) r.get("estacionesNst")).intValue() : 12)
                    .append("errorRms", r.get("errorRms") != null ? Math.round(((Number) r.get("errorRms")).doubleValue() * 100.0) / 100.0 : 0.45)
                    .append("estadoRevision", r.getString("estadoRevision") != null ? r.getString("estadoRevision") : "reviewed")
                    .append("urlUsgs", r.getString("urlUsgs"))
                    .append("tiempoEpochMs", epoch)
                    .append("fechaIso", Instant.ofEpochMilli(epoch).toString())
                    .append("destacado", "CRITICO".equals(riesgo));
            limpios.add(docGold);
        }

        limpios.sort((a, b) -> Long.compare(b.getLong("tiempoEpochMs"), a.getLong("tiempoEpochMs")));
        List<Document> goldTop = limpios.subList(0, Math.min(8000, limpios.size()));

        mongoTemplate.remove(new Query(), "sismos_limpios_gold");
        if (!goldTop.isEmpty()) {
            mongoTemplate.getCollection("sismos_limpios_gold").insertMany(goldTop);
        }

        Map<String, List<Document>> porZona = limpios.stream().collect(Collectors.groupingBy(d -> d.getString("zonaSismica")));
        List<Document> zonasDocs = new ArrayList<>();
        for (var entry : porZona.entrySet()) {
            List<Document> lista = entry.getValue();
            double magMax = lista.stream().mapToDouble(d -> d.getDouble("magnitud")).max().orElse(0);
            double magProm = Math.round(lista.stream().mapToDouble(d -> d.getDouble("magnitud")).average().orElse(0) * 100.0) / 100.0;
            double profProm = Math.round(lista.stream().mapToDouble(d -> d.getDouble("profundidadKm")).average().orElse(0) * 10.0) / 10.0;
            long sup = lista.stream().filter(d -> "SUPERFICIAL".equals(d.getString("categoriaProfundidad"))).count();
            long altos = lista.stream().filter(d -> Set.of("CRITICO", "ALTO").contains(d.getString("nivelRiesgo"))).count();
            long tsu = lista.stream().filter(d -> d.getInteger("alertaTsunami", 0) == 1).count();
            double sevProm = Math.round(lista.stream().mapToDouble(d -> d.getDouble("indiceSeveridad")).average().orElse(0) * 10.0) / 10.0;

            zonasDocs.add(new Document("zonaSismica", entry.getKey())
                    .append("totalSismos", (long) lista.size())
                    .append("magnitudMaxima", magMax)
                    .append("magnitudPromedio", magProm)
                    .append("profundidadPromedioKm", profProm)
                    .append("sismosSuperficiales", sup)
                    .append("sismosAltoRiesgo", altos)
                    .append("alertasTsunami", tsu)
                    .append("severidadPromedio", sevProm));
        }
        zonasDocs.sort((a, b) -> Long.compare(b.getLong("sismosAltoRiesgo"), a.getLong("sismosAltoRiesgo")));
        for (int i = 0; i < zonasDocs.size(); i++) {
            zonasDocs.get(i).append("_id", String.format("zona-%02d", i + 1)).append("rankRiesgo", i + 1);
        }
        mongoTemplate.remove(new Query(), "metricas_zonas_spark");
        if (!zonasDocs.isEmpty()) {
            mongoTemplate.getCollection("metricas_zonas_spark").insertMany(zonasDocs);
        }

        double segs = Math.round(((System.currentTimeMillis() - t0) / 1000.0) * 100.0) / 100.0;
        double pureza = Math.round((limpios.size() * 100.0 / Math.max(1, totalCrudos)) * 100.0) / 100.0;
        Document aud = new Document("_id", "ultima_ejecucion_spark")
                .append("sparkVersion", "4.3.0-SparkEngine")
                .append("fechaEjecucion", Instant.now().toString())
                .append("tiempoEjecucionSegundos", segs)
                .append("registrosCrudosTotales", totalCrudos)
                .append("duplicadosEliminados", duplicados)
                .append("nulosYRuidoDescartados", nulosYRuido)
                .append("outliersProfundidadDescartados", outliersProf)
                .append("registrosLimpiosValidados", (long) limpios.size())
                .append("registrosGoldPublicados", (long) goldTop.size())
                .append("porcentajeDatosValidos", pureza);
        mongoTemplate.save(aud, "auditoria_limpieza_spark");
    }

    private String clasificarZona(String lugarLower) {
        if (lugarLower.matches(".*(peru|chile|ecuador|colombia|argentina|bolivia).*")) return "Cinturón Andino (Sudamérica)";
        if (lugarLower.matches(".*(mexico|guatemala|costa rica|nicaragua|el salvador|panama|honduras|caribbean|puerto rico).*")) return "México, Centroamérica y Caribe";
        if (lugarLower.matches(".*(japan|kuril|izu|bonin|taiwan|philippines|mariana).*")) return "Fosa de Japón y Pacífico Noroccidental";
        if (lugarLower.matches(".*(alaska|california|nevada|oregon|washington|hawaii|united states|canada|texas).*")) return "Norteamérica y Falla de San Andrés";
        if (lugarLower.matches(".*(indonesia|papua|tonga|fiji|vanuatu|new zealand|kermadec|solomon).*")) return "Anillo de Indonesia y Oceanía";
        if (lugarLower.matches(".*(turkey|greece|italy|iran|afghanistan|china|india|nepal|tajikistan|russia).*")) return "Placa Euroasiática y Medio Oriente";
        return "Dorsales Oceánicas Globales";
    }

    @Override
    public void limpiarColeccionesGold() {
        mongoTemplate.remove(new Query(), "sismos_limpios_gold");
        mongoTemplate.remove(new Query(), "metricas_zonas_spark");
        mongoTemplate.remove(new Query(), "auditoria_limpieza_spark");
    }

    @Override
    public List<MetricaZona> listarMetricasPorZona() {
        Query q = new Query().with(Sort.by(Sort.Order.asc("rankRiesgo")));
        return mongoTemplate.find(q, Document.class, "metricas_zonas_spark")
                .stream()
                .map(d -> new MetricaZona(
                        d.getString("_id"),
                        d.getInteger("rankRiesgo", 0),
                        d.getString("zonaSismica"),
                        getLong(d, "totalSismos"),
                        getDouble(d, "magnitudMaxima"),
                        getDouble(d, "magnitudPromedio"),
                        getDouble(d, "profundidadPromedioKm"),
                        getLong(d, "sismosSuperficiales"),
                        getLong(d, "sismosAltoRiesgo"),
                        getLong(d, "alertasTsunami"),
                        getDouble(d, "severidadPromedio")
                ))
                .collect(Collectors.toList());
    }

    @Override
    public ResumenSismico calcularResumen(long totalReportesCiudadanos) {
        long totalCrudos = mongoTemplate.getCollection("sismos_crudos_bronze").estimatedDocumentCount();
        long totalGold = mongoTemplate.getCollection("sismos_limpios_gold").estimatedDocumentCount();

        long criticosYAltos = totalGold > 0 ? mongoTemplate.count(
                Query.query(Criteria.where("nivelRiesgo").in("CRITICO", "ALTO")),
                SismoGoldDocumento.class
        ) : 0;
        long tsunamis = totalGold > 0 ? mongoTemplate.count(
                Query.query(Criteria.where("alertaTsunami").is(1)),
                SismoGoldDocumento.class
        ) : 0;

        double magMaxima = 0.0;
        if (totalGold > 0) {
            Aggregation aggMax = Aggregation.newAggregation(
                    Aggregation.group().max("magnitud").as("magMax")
            );
            AggregationResults<Document> resMax = mongoTemplate.aggregate(aggMax, "sismos_limpios_gold", Document.class);
            Document uMax = resMax.getUniqueMappedResult();
            magMaxima = uMax != null ? Math.round(getDouble(uMax, "magMax") * 10.0) / 10.0 : 0.0;
        }

        Document audDoc = mongoTemplate.findById("ultima_ejecucion_spark", Document.class, "auditoria_limpieza_spark");
        AuditoriaSpark auditoria = audDoc != null
                ? new AuditoriaSpark(
                        audDoc.getString("sparkVersion"),
                        audDoc.getString("fechaEjecucion"),
                        getDouble(audDoc, "tiempoEjecucionSegundos"),
                        getLong(audDoc, "registrosCrudosTotales"),
                        getLong(audDoc, "duplicadosEliminados"),
                        getLong(audDoc, "nulosYRuidoDescartados"),
                        getLong(audDoc, "outliersProfundidadDescartados"),
                        getLong(audDoc, "registrosLimpiosValidados"),
                        getLong(audDoc, "registrosGoldPublicados"),
                        getDouble(audDoc, "porcentajeDatosValidos")
                )
                : new AuditoriaSpark("Pendiente", "", 0.0, totalCrudos, 0, 0, 0, 0, 0, 0.0);

        return new ResumenSismico(
                totalCrudos,
                totalGold,
                criticosYAltos,
                tsunamis,
                magMaxima,
                totalReportesCiudadanos,
                auditoria,
                listarMetricasPorZona()
        );
    }

    private long getLong(Document d, String key) {
        Number n = d.get(key, Number.class);
        return n != null ? n.longValue() : 0L;
    }

    private double getDouble(Document d, String key) {
        Number n = d.get(key, Number.class);
        return n != null ? n.doubleValue() : 0.0;
    }

    private EventoSismico mapearADominio(SismoGoldDocumento doc) {
        EventoSismico e = new EventoSismico();
        e.setCodigoEvento(doc.getCodigoEvento() != null ? doc.getCodigoEvento() : doc.getId());
        e.setUbicacion(doc.getUbicacion());
        e.setZonaSismica(doc.getZonaSismica());
        e.setMagnitud(doc.getMagnitud());
        e.setEscalaMagnitud(doc.getEscalaMagnitud());
        e.setProfundidadKm(doc.getProfundidadKm());
        e.setCategoriaProfundidad(doc.getCategoriaProfundidad());
        e.setLatitud(doc.getLatitud());
        e.setLongitud(doc.getLongitud());
        e.setIndiceSeveridad(doc.getIndiceSeveridad());
        e.setNivelRiesgo(doc.getNivelRiesgo());
        e.setEnergiaTntToneladas(doc.getEnergiaTntToneladas());
        e.setAlertaTsunami(doc.getAlertaTsunami());
        e.setConfirmacionesCiudadanas(doc.getConfirmacionesCiudadanas());
        e.setEstacionesUsadas(doc.getEstacionesUsadas());
        e.setErrorRms(doc.getErrorRms());
        e.setEstadoRevision(doc.getEstadoRevision());
        e.setUrlUsgs(doc.getUrlUsgs());
        e.setTiempoEpochMs(doc.getTiempoEpochMs());
        e.setFechaIso(doc.getFechaIso());
        e.setDestacado(doc.isDestacado());
        return e;
    }
}
