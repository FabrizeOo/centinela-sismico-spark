// URL del backend (en local usa localhost:8080; en Vercel usa el backend en Render)
const DEFAULT_API = (window.location.hostname === "localhost" || window.location.hostname === "127.0.0.1" || window.location.protocol === "file:")
    ? "http://localhost:8080"
    : "https://centinela-sismico-spark.onrender.com";
const API_BASE_URL = new URLSearchParams(window.location.search).get("api") || DEFAULT_API;

let paginaActual = 0;
const TAMANO_PAGINA = 25;
let zonaSeleccionada = "TODAS";
let eventoObjetivo = "GENERAL";
let sismosActuales = [];
let eventSource = null;
let debounceTimer = null;
let googleMap = null;
let googleMarkers = [];
let googleInfoWindow = null;

const ESTILO_MAPA_OSCURO = [
    { elementType: "geometry", stylers: [{ color: "#0b1220" }] },
    { elementType: "labels.text.stroke", stylers: [{ color: "#0b1220" }] },
    { elementType: "labels.text.fill", stylers: [{ color: "#8b9bb4" }] },
    { featureType: "administrative.country", elementType: "geometry.stroke", stylers: [{ color: "#233554" }] },
    { featureType: "landscape", elementType: "geometry", stylers: [{ color: "#10192c" }] },
    { featureType: "poi", stylers: [{ visibility: "off" }] },
    { featureType: "road", stylers: [{ visibility: "off" }] },
    { featureType: "water", elementType: "geometry", stylers: [{ color: "#050811" }] },
    { featureType: "water", elementType: "labels.text.fill", stylers: [{ color: "#334155" }] }
];

const COLOR_RIESGO = {
    CRITICO: "#f43f5e",
    ALTO: "#fb923c",
    MODERADO: "#fbbf24",
    BAJO: "#34d399"
};

const el = {
    tickerTrack: document.getElementById("tickerTrack"),
    statCrudos: document.getElementById("statCrudos"),
    statSubSpark: document.getElementById("statSubSpark"),
    statPurezaPct: document.getElementById("statPurezaPct"),
    donutPurezaCircle: document.getElementById("donutPurezaCircle"),
    statLimpios: document.getElementById("statLimpios"),
    statDescartados: document.getElementById("statDescartados"),
    statAltoRiesgo: document.getElementById("statAltoRiesgo"),
    statMagMax: document.getElementById("statMagMax"),
    statTsunamis: document.getElementById("statTsunamis"),
    statReportesCount: document.getElementById("statReportesCount"),
    statEnergiaTnt: document.getElementById("statEnergiaTnt"),
    distRiesgoBars: document.getElementById("distRiesgoBars"),
    distProfundidadBars: document.getElementById("distProfundidadBars"),
    sparkBadgeVersion: document.getElementById("sparkBadgeVersion"),
    selectSparkMinMag: document.getElementById("selectSparkMinMag"),
    selectSparkMaxProf: document.getElementById("selectSparkMaxProf"),
    btnEjecutarSpark: document.getElementById("btnEjecutarSpark"),
    btnVerCrudos: document.getElementById("btnVerCrudos"),
    btnResetLimpios: document.getElementById("btnResetLimpios"),
    btnResetMapa: document.getElementById("btnResetMapa"),
    btnMapaOscuro: document.getElementById("btnMapaOscuro"),
    btnMapaRelieve: document.getElementById("btnMapaRelieve"),
    btnMapaSatelite: document.getElementById("btnMapaSatelite"),
    rawSampleDrawer: document.getElementById("rawSampleDrawer"),
    qualityMetricsRow: document.getElementById("qualityMetricsRow"),
    zonasGrid: document.getElementById("zonasGrid"),
    btnVerTodasZonas: document.getElementById("btnVerTodasZonas"),
    inputBuscar: document.getElementById("inputBuscar"),
    selectRiesgo: document.getElementById("selectRiesgo"),
    selectProfundidad: document.getElementById("selectProfundidad"),
    selectOrden: document.getElementById("selectOrden"),
    zonaPills: document.getElementById("zonaPills"),
    tablaSismos: document.getElementById("tablaSismos"),
    btnPrev: document.getElementById("btnPrev"),
    btnNext: document.getElementById("btnNext"),
    paginaLabel: document.getElementById("paginaLabel"),
    formReporte: document.getElementById("formReporte"),
    targetLabel: document.getElementById("targetLabel"),
    btnLimpiarTarget: document.getElementById("btnLimpiarTarget"),
    inputAutor: document.getElementById("inputAutor"),
    inputCiudad: document.getElementById("inputCiudad"),
    inputComentario: document.getElementById("inputComentario"),
    selectIntensidad: document.getElementById("selectIntensidad"),
    feedReportes: document.getElementById("feedReportes"),
    modalDetalle: document.getElementById("modalDetalle"),
    btnCerrarDetalle: document.getElementById("btnCerrarDetalle"),
    detalleBody: document.getElementById("detalleBody")
};

function iniciar() {
    registrarEventos();
    cargarTodo();
    conectarTiempoReal();
}

window.initGoogleMaps = function () {
    const contenedor = document.getElementById("mapaSismico");
    if (!contenedor || typeof google === "undefined" || !google.maps) return;
    googleMap = new google.maps.Map(contenedor, {
        center: { lat: 5, lng: -75 },
        zoom: 2,
        minZoom: 2,
        mapTypeId: "roadmap",
        styles: ESTILO_MAPA_OSCURO,
        mapTypeControl: false,
        streetViewControl: false,
        fullscreenControl: true
    });
    googleInfoWindow = new google.maps.InfoWindow();
    if (sismosActuales.length > 0) {
        pintarMapaYAnaliticaLote(sismosActuales);
    }
};

function registrarEventos() {
    el.inputBuscar.addEventListener("input", () => {
        clearTimeout(debounceTimer);
        debounceTimer = setTimeout(() => {
            paginaActual = 0;
            cargarSismos();
        }, 220);
    });

    el.selectRiesgo.addEventListener("change", () => {
        paginaActual = 0;
        cargarSismos();
    });

    el.selectProfundidad.addEventListener("change", () => {
        paginaActual = 0;
        cargarSismos();
    });

    el.selectOrden.addEventListener("change", () => {
        paginaActual = 0;
        cargarSismos();
    });

    el.zonaPills.addEventListener("click", (e) => {
        const btn = e.target.closest(".pill");
        if (!btn) return;
        seleccionarZonaUI(btn.dataset.zona);
    });

    el.btnVerTodasZonas.addEventListener("click", () => seleccionarZonaUI("TODAS"));

    if (el.btnResetMapa) {
        el.btnResetMapa.addEventListener("click", () => {
            if (googleMap) {
                googleMap.panTo({ lat: 10, lng: -30 });
                googleMap.setZoom(2);
            }
        });
    }
    if (el.btnMapaOscuro) {
        el.btnMapaOscuro.addEventListener("click", () => {
            if (googleMap) {
                googleMap.setMapTypeId("roadmap");
                googleMap.setOptions({ styles: ESTILO_MAPA_OSCURO });
            }
        });
    }
    if (el.btnMapaRelieve) {
        el.btnMapaRelieve.addEventListener("click", () => {
            if (googleMap) {
                googleMap.setMapTypeId("terrain");
                googleMap.setOptions({ styles: [] });
            }
        });
    }
    if (el.btnMapaSatelite) {
        el.btnMapaSatelite.addEventListener("click", () => {
            if (googleMap) {
                googleMap.setMapTypeId("hybrid");
                googleMap.setOptions({ styles: [] });
            }
        });
    }

    el.btnPrev.addEventListener("click", () => {
        if (paginaActual > 0) {
            paginaActual--;
            cargarSismos();
        }
    });

    el.btnNext.addEventListener("click", () => {
        paginaActual++;
        cargarSismos();
    });

    el.formReporte.addEventListener("submit", enviarReporte);
    el.btnLimpiarTarget.addEventListener("click", () => seleccionarEventoObjetivo("GENERAL", "Monitoreo General"));
    el.btnCerrarDetalle.addEventListener("click", () => el.modalDetalle.classList.add("hidden"));
    el.modalDetalle.addEventListener("click", (e) => {
        if (e.target === el.modalDetalle) el.modalDetalle.classList.add("hidden");
    });
    if (el.btnEjecutarSpark) el.btnEjecutarSpark.addEventListener("click", solicitarLimpiezaSpark);
    if (el.btnVerCrudos) el.btnVerCrudos.addEventListener("click", alternarMuestraCruda);
    if (el.btnResetLimpios) el.btnResetLimpios.addEventListener("click", reiniciarEstadoCrudo);
}

function seleccionarZonaUI(zona) {
    zonaSeleccionada = zona;
    paginaActual = 0;
    el.zonaPills.querySelectorAll(".pill").forEach(p => {
        p.classList.toggle("active", p.dataset.zona === zona);
    });
    el.btnVerTodasZonas.classList.toggle("hidden", zona === "TODAS");
    cargarSismos();
}

async function cargarTodo() {
    await Promise.all([cargarResumen(), cargarSismos(), cargarReportes()]);
}

async function cargarResumen() {
    try {
        const res = await fetch(`${API_BASE_URL}/api/sismos/resumen`);
        if (!res.ok) throw new Error();
        pintarResumen(await res.json());
    } catch {
        // Silencioso
    }
}

function pintarResumen(r) {
    const aud = r.auditoriaSpark || {};
    const crudos = aud.registrosCrudosTotales || r.totalCrudosEnAtlas || 0;
    const validados = aud.registrosLimpiosValidados || r.totalLimpiosEnGold || 0;
    const descartados = (aud.duplicadosEliminados || 0) + (aud.nulosYRuidoDescartados || 0) + (aud.outliersProfundidadDescartados || 0);

    el.statCrudos.textContent = crudos.toLocaleString("es-ES");
    el.statLimpios.textContent = validados.toLocaleString("es-ES");
    el.statDescartados.textContent = `-${descartados.toLocaleString("es-ES")}`;
    el.statAltoRiesgo.textContent = (r.sismosCriticosYAltos || 0).toLocaleString("es-ES");
    el.statMagMax.textContent = `Máx M ${r.magnitudMaximaGlobal ?? 0}`;
    el.statTsunamis.textContent = (r.alertasTsunamiActivas || 0).toLocaleString("es-ES");
    el.statReportesCount.textContent = (r.totalReportesCiudadanos || 0).toLocaleString("es-ES");

    if (aud.sparkVersion) {
        el.sparkBadgeVersion.textContent = "Monitoreo Verificado";
    }

    const base = Math.max(1, crudos);
    const pctPureza = r.totalLimpiosEnGold === 0 ? 0 : (aud.porcentajeDatosValidos || Math.round((validados / base) * 100));
    el.statPurezaPct.textContent = `${pctPureza}%`;
    const circunferencia = 251.2;
    const trazo = ((pctPureza / 100) * circunferencia).toFixed(1);
    if (el.donutPurezaCircle) {
        el.donutPurezaCircle.setAttribute("stroke-dasharray", `${trazo} ${circunferencia}`);
    }

    el.qualityMetricsRow.innerHTML = `
        <div class="qm-pill"><span>Ruido leve:</span><strong class="mono accent-rose">-${(aud.nulosYRuidoDescartados || 0).toLocaleString("es-ES")}</strong></div>
        <div class="qm-pill"><span>Repetidos:</span><strong class="mono accent-amber">-${(aud.duplicadosEliminados || 0).toLocaleString("es-ES")}</strong></div>
        <div class="qm-pill"><span>Error sensor:</span><strong class="mono">-${(aud.outliersProfundidadDescartados || 0).toLocaleString("es-ES")}</strong></div>
        <div class="qm-pill"><span>En boletín:</span><strong class="mono accent-cyan">${(r.totalLimpiosEnGold || 0).toLocaleString("es-ES")}</strong></div>
    `;

    const zonas = r.metricasPorZona || [];
    const maxSismosZona = Math.max(1, ...zonas.map(z => z.totalSismos || 1));
    el.zonasGrid.innerHTML = zonas.map(z => {
        const pct = Math.round(((z.totalSismos || 0) / maxSismosZona) * 100);
        return `
            <article class="zone-card" onclick="seleccionarZonaDesdeCard('${escaparHtml(z.zonaSismica)}')">
                <div class="zone-card-head">
                    <strong>#${z.rankRiesgo} ${escaparHtml(z.zonaSismica)}</strong>
                    <span class="zone-max-badge">Máx M ${z.magnitudMaxima}</span>
                </div>
                <div class="zone-stats-line">
                    <span><strong class="mono" style="color:var(--text)">${(z.totalSismos || 0).toLocaleString("es-ES")}</strong> sismos</span>
                    <span class="accent-rose"><strong>${(z.sismosAltoRiesgo || 0).toLocaleString("es-ES")}</strong> riesgo alto</span>
                </div>
                <div class="zone-stats-line">
                    <span>Prof. media: ${z.profundidadPromedioKm} km</span>
                    <span>Severidad: ${z.severidadPromedio}/100</span>
                </div>
                <div class="q-bar-track"><div class="q-bar-fill" style="--bar-pct: ${pct}%"></div></div>
            </article>
        `;
    }).join("");
}

window.seleccionarZonaDesdeCard = function (zona) {
    seleccionarZonaUI(zona);
};

async function cargarSismos() {
    const params = new URLSearchParams({
        q: el.inputBuscar.value.trim(),
        zona: zonaSeleccionada,
        riesgo: el.selectRiesgo.value,
        profundidad: el.selectProfundidad.value,
        orden: el.selectOrden.value,
        pagina: paginaActual,
        tamano: TAMANO_PAGINA
    });

    el.paginaLabel.textContent = `Página ${paginaActual + 1}`;
    el.btnPrev.disabled = paginaActual === 0;

    try {
        const res = await fetch(`${API_BASE_URL}/api/sismos?${params.toString()}`);
        if (!res.ok) throw new Error();
        sismosActuales = await res.json();
        if (paginaActual === 0 && sismosActuales.length > 0) {
            pintarTicker(sismosActuales.slice(0, 14));
        }
        pintarTablaSismos(sismosActuales);
        pintarMapaYAnaliticaLote(sismosActuales);
        el.btnNext.disabled = sismosActuales.length < TAMANO_PAGINA;
    } catch {
        el.tablaSismos.innerHTML = `<tr><td colspan="7" class="empty-row">No se pudo conectar con el servidor de monitoreo sísmico.</td></tr>`;
    }
}

function pintarMapaYAnaliticaLote(lista) {
    // 1. Pintar epicentros en Google Maps
    if (googleMap && typeof google !== "undefined" && google.maps) {
        for (const m of googleMarkers) {
            m.setMap(null);
        }
        googleMarkers = [];
        const coordsValidas = [];

        for (const s of lista) {
            if (!Number.isFinite(s.latitud) || !Number.isFinite(s.longitud)) continue;
            const pos = { lat: Number(s.latitud), lng: Number(s.longitud) };
            coordsValidas.push(pos);
            const color = COLOR_RIESGO[s.nivelRiesgo] || "#38bdf8";
            const escala = Math.max(6, Math.min(22, (s.magnitud - 2.0) * 4.2));

            const marker = new google.maps.Marker({
                position: pos,
                map: googleMap,
                title: `M ${Number(s.magnitud).toFixed(1)} · ${s.ubicacion}`,
                icon: {
                    path: google.maps.SymbolPath.CIRCLE,
                    scale: escala,
                    fillColor: color,
                    fillOpacity: 0.48,
                    strokeColor: color,
                    strokeWeight: 2
                }
            });

            marker.addListener("click", () => {
                googleInfoWindow.setContent(`
                    <div style="min-width:205px;color:#0f172a;padding:2px 4px;">
                        <strong style="color:${color};font-family:monospace;font-size:0.88rem;">M ${Number(s.magnitud).toFixed(1)} · PELIGRO ${escaparHtml(s.nivelRiesgo)}</strong>
                        <div style="font-weight:700;margin:4px 0;color:#0f172a;">${escaparHtml(s.ubicacion)}</div>
                        <div style="font-size:0.76rem;color:#334155;">Profundidad: <b>${s.profundidadKm} km</b> (${escaparHtml(s.categoriaProfundidad)})</div>
                        <div style="font-size:0.76rem;color:#334155;">Energía equiv.: <b>${Number(s.energiaTntToneladas || 0).toLocaleString("es-ES")} t TNT</b></div>
                    </div>
                `);
                googleInfoWindow.open(googleMap, marker);
            });
            googleMarkers.push(marker);
        }

        if (coordsValidas.length > 0 && zonaSeleccionada !== "TODAS") {
            googleMap.panTo(coordsValidas[0]);
            googleMap.setZoom(4);
        }
    }

    // 2. Calcular distribuciones analíticas del lote activo
    const total = Math.max(1, lista.length);
    const tntTotal = lista.reduce((acc, s) => acc + Number(s.energiaTntToneladas || 0), 0);
    el.statEnergiaTnt.textContent = `${Math.round(tntTotal).toLocaleString("es-ES")} t`;

    const conteoRiesgo = { CRITICO: 0, ALTO: 0, MODERADO: 0, BAJO: 0 };
    const conteoProf = { SUPERFICIAL: 0, INTERMEDIO: 0, PROFUNDO: 0 };
    for (const s of lista) {
        if (conteoRiesgo[s.nivelRiesgo] !== undefined) conteoRiesgo[s.nivelRiesgo]++;
        if (conteoProf[s.categoriaProfundidad] !== undefined) conteoProf[s.categoriaProfundidad]++;
    }

    const filasRiesgo = [
        { k: "CRITICO", label: "Crítico", cls: "fill-crit" },
        { k: "ALTO", label: "Alto", cls: "fill-high" },
        { k: "MODERADO", label: "Moderado", cls: "fill-mod" },
        { k: "BAJO", label: "Bajo", cls: "fill-low" }
    ];
    el.distRiesgoBars.innerHTML = filasRiesgo.map(r => {
        const cant = conteoRiesgo[r.k] || 0;
        const pct = lista.length ? Math.round((cant / total) * 100) : 0;
        return `
            <div class="dist-row">
                <span>${r.label} (${cant})</span>
                <div class="q-bar-track"><div class="q-bar-fill ${r.cls}" style="--bar-pct: ${pct}%"></div></div>
                <span class="mono" style="text-align:right">${pct}%</span>
            </div>
        `;
    }).join("");

    const filasProf = [
        { k: "SUPERFICIAL", label: "Superficial (<70km)" },
        { k: "INTERMEDIO", label: "Intermedio" },
        { k: "PROFUNDO", label: "Profundo (>300km)" }
    ];
    el.distProfundidadBars.innerHTML = filasProf.map(p => {
        const cant = conteoProf[p.k] || 0;
        const pct = lista.length ? Math.round((cant / total) * 100) : 0;
        return `
            <div class="dist-row">
                <span>${p.label}</span>
                <div class="q-bar-track"><div class="q-bar-fill" style="--bar-pct: ${pct}%"></div></div>
                <span class="mono" style="text-align:right">${pct}%</span>
            </div>
        `;
    }).join("");
}

window.enfocarEnMapa = function (lat, lon, codigoEvento) {
    if (googleMap && Number.isFinite(lat) && Number.isFinite(lon)) {
        googleMap.panTo({ lat: Number(lat), lng: Number(lon) });
        googleMap.setZoom(7);
        document.getElementById("mapaSismico")?.scrollIntoView({ behavior: "smooth", block: "center" });
    }
};

function pintarTicker(lista) {
    const items = lista.map(s => `
        <span class="ticker-item" onclick="abrirDetalle('${escaparHtml(s.codigoEvento)}')">
            <span class="ticker-mag risk-${escaparHtml(s.nivelRiesgo)}">M ${Number(s.magnitud).toFixed(1)}</span>
            <strong>${escaparHtml(s.ubicacion)}</strong>
            <span>(${s.profundidadKm} km)</span>
        </span>
    `).join("");
    el.tickerTrack.innerHTML = items + items;
}

function pintarTablaSismos(lista) {
    if (!lista || lista.length === 0) {
        el.tablaSismos.innerHTML = `<tr><td colspan="7" class="empty-row">No hay sismos que coincidan con este filtro. Pulsa "Actualizar Boletín y Mapa Sísmico" arriba.</td></tr>`;
        return;
    }

    el.tablaSismos.innerHTML = lista.map(s => {
        const fecha = s.fechaIso ? new Date(s.fechaIso).toLocaleString("es-ES") : "";
        return `
        <tr data-event-id="${escaparHtml(s.codigoEvento)}" onclick="abrirDetalle('${escaparHtml(s.codigoEvento)}')">
            <th scope="row">
                <span class="mag-badge risk-${escaparHtml(s.nivelRiesgo)}">M ${Number(s.magnitud).toFixed(1)}</span>
            </th>
            <td>
                <span class="place-main">
                    ${escaparHtml(s.ubicacion)}
                    ${s.alertaTsunami === 1 ? `<span class="tsunami-tag">TSUNAMI</span>` : ""}
                </span>
                <span class="place-sub">${escaparHtml(s.zonaSismica)} · Escala ${escaparHtml(s.escalaMagnitud)}</span>
            </td>
            <td class="num mono">${s.profundidadKm} km <span class="place-sub">${escaparHtml(s.categoriaProfundidad)}</span></td>
            <td class="num mono"><strong>${s.indiceSeveridad}</strong>/100</td>
            <td><span class="risk-pill risk-${escaparHtml(s.nivelRiesgo)}">${escaparHtml(s.nivelRiesgo)}</span></td>
            <td><span class="place-sub">${fecha}</span></td>
            <td onclick="event.stopPropagation()">
                <div class="row-btns">
                    <button type="button" class="btn btn-glass" onclick="enfocarEnMapa(${s.latitud}, ${s.longitud}, '${escaparHtml(s.codigoEvento)}')" title="Localizar epicentro en el mapa" aria-label="Ver en mapa">
                        ${icono("pin")}
                    </button>
                    <button type="button" class="btn btn-glass" onclick="confirmarSentido('${escaparHtml(s.codigoEvento)}')" title="Confirmar que lo sentí" aria-label="Lo sentí">
                        ${icono("radio")} <span class="felt-count">${s.confirmacionesCiudadanas || 0}</span>
                    </button>
                    <button type="button" class="btn btn-glass ${s.destacado ? "is-starred" : ""}" onclick="alternarDestacado('${escaparHtml(s.codigoEvento)}', ${!s.destacado})" title="Marcar en vigilancia" aria-label="Vigilar sismo">
                        ${icono("star")}
                    </button>
                    <button type="button" class="btn btn-glass" onclick="seleccionarEventoObjetivo('${escaparHtml(s.codigoEvento)}', 'M ${s.magnitud} · ${escaparHtml(s.ubicacion)}')" title="Reportar percepción" aria-label="Reportar percepción">
                        ${icono("message")}
                    </button>
                </div>
            </td>
        </tr>`;
    }).join("");
}

window.abrirDetalle = async function (codigoEvento) {
    let s = sismosActuales.find(x => x.codigoEvento === codigoEvento);
    if (!s) {
        try {
            const res = await fetch(`${API_BASE_URL}/api/sismos/${encodeURIComponent(codigoEvento)}`);
            if (res.ok) s = await res.json();
        } catch {
            return;
        }
    }
    if (!s) return;

    el.detalleBody.innerHTML = `
        <div style="padding-right:2.2rem;">
            <span class="risk-pill risk-${escaparHtml(s.nivelRiesgo)}">PELIGRO ${escaparHtml(s.nivelRiesgo)} · IMPACTO ${s.indiceSeveridad}/100</span>
            <h2 style="margin-top:0.45rem;font-size:1.3rem;">M ${Number(s.magnitud).toFixed(1)} (${escaparHtml(s.escalaMagnitud)}) — ${escaparHtml(s.ubicacion)}</h2>
            <p style="font-size:0.82rem;color:var(--muted);">${escaparHtml(s.zonaSismica)} · Registro: <code class="mono">${escaparHtml(s.codigoEvento)}</code></p>
        </div>

        <div id="mapaDetalleModal" class="map-frame" aria-label="Mapa satelital del epicentro"></div>

        <div class="detail-grid">
            <div class="detail-box">
                <span>Profundidad focal</span>
                <strong class="mono">${s.profundidadKm} km (${escaparHtml(s.categoriaProfundidad)})</strong>
            </div>
            <div class="detail-box">
                <span>Energía sísmica liberada</span>
                <strong class="mono">${Number(s.energiaTntToneladas || 0).toLocaleString("es-ES")} t TNT</strong>
            </div>
            <div class="detail-box">
                <span>Coordenadas limpias</span>
                <strong class="mono">${s.latitud}°, ${s.longitud}°</strong>
            </div>
            <div class="detail-box">
                <span>Estaciones sísmicas / RMS</span>
                <strong class="mono">${s.estacionesUsadas} est. · ±${s.errorRms}s</strong>
            </div>
            <div class="detail-box">
                <span>Alerta de Tsunami</span>
                <strong>${s.alertaTsunami === 1 ? "SÍ (Vigilancia Costera)" : "Descartada"}</strong>
            </div>
            <div class="detail-box">
                <span>Confirmaciones ciudadanas</span>
                <strong class="mono">${(s.confirmacionesCiudadanas || 0).toLocaleString("es-ES")}</strong>
            </div>
        </div>

        <div style="display:flex;gap:0.6rem;flex-wrap:wrap;margin-top:0.8rem;">
            <button type="button" class="btn btn-spark-run" onclick="reportarDesdeModal('${escaparHtml(s.codigoEvento)}', 'M ${s.magnitud} · ${escaparHtml(s.ubicacion)}')">
                ${icono("message")} Reportar intensidad en mi zona
            </button>
            ${s.urlUsgs ? `<a class="btn btn-glass" href="${escaparHtml(s.urlUsgs)}" target="_blank" rel="noopener noreferrer">Ficha oficial USGS ${icono("external")}</a>` : ""}
        </div>
    `;
    el.modalDetalle.classList.remove("hidden");

    if (typeof google !== "undefined" && google.maps) {
        const contModal = document.getElementById("mapaDetalleModal");
        if (contModal) {
            const centerPos = { lat: Number(s.latitud), lng: Number(s.longitud) };
            const color = COLOR_RIESGO[s.nivelRiesgo] || "#38bdf8";
            const modalMap = new google.maps.Map(contModal, {
                center: centerPos,
                zoom: 7,
                mapTypeId: "hybrid",
                streetViewControl: false,
                mapTypeControl: true
            });
            new google.maps.Marker({
                position: centerPos,
                map: modalMap,
                title: s.ubicacion
            });
            new google.maps.Circle({
                strokeColor: color,
                strokeOpacity: 0.9,
                strokeWeight: 2,
                fillColor: color,
                fillOpacity: 0.28,
                map: modalMap,
                center: centerPos,
                radius: Math.max(25000, s.magnitud * 18000)
            });
        }
    }
};

window.reportarDesdeModal = function (codigo, etiqueta) {
    el.modalDetalle.classList.add("hidden");
    seleccionarEventoObjetivo(codigo, etiqueta);
};

window.confirmarSentido = async function (codigoEvento) {
    try {
        const res = await fetch(`${API_BASE_URL}/api/sismos/${encodeURIComponent(codigoEvento)}/sentido`, { method: "POST" });
        if (res.ok) actualizarFilaSismo(await res.json());
    } catch {
        // Silencioso
    }
};

window.alternarDestacado = async function (codigoEvento, destacado) {
    try {
        const res = await fetch(`${API_BASE_URL}/api/sismos/${encodeURIComponent(codigoEvento)}/destacar`, {
            method: "PATCH",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ destacado })
        });
        if (res.ok) cargarSismos();
    } catch {
        // Silencioso
    }
};

function actualizarFilaSismo(sismo) {
    const idx = sismosActuales.findIndex(x => x.codigoEvento === sismo.codigoEvento);
    if (idx !== -1) sismosActuales[idx] = sismo;
    const row = document.querySelector(`tr[data-event-id="${CSS.escape(sismo.codigoEvento)}"]`);
    if (row) {
        const span = row.querySelector(".felt-count");
        if (span) span.textContent = sismo.confirmacionesCiudadanas;
    }
}

window.seleccionarEventoObjetivo = function (codigo, label) {
    eventoObjetivo = codigo;
    el.targetLabel.querySelector("strong").textContent = label;
    el.btnLimpiarTarget.classList.toggle("hidden", codigo === "GENERAL");
    if (codigo !== "GENERAL") el.inputComentario.focus();
};

async function cargarReportes() {
    try {
        const res = await fetch(`${API_BASE_URL}/api/reportes?limite=30`);
        if (!res.ok) throw new Error();
        pintarReportes(await res.json());
    } catch {
        // Silencioso
    }
}

function pintarReportes(lista) {
    if (!lista || lista.length === 0) {
        el.feedReportes.innerHTML = `<div class="empty-row">Sé el primero en registrar un reporte ciudadano.</div>`;
        return;
    }
    el.feedReportes.innerHTML = lista.map(renderReporteHtml).join("");
}

function renderReporteHtml(r) {
    const fecha = r.fechaCreacion ? new Date(r.fechaCreacion).toLocaleString("es-ES") : "Recién publicado";
    return `
        <div class="report-card" data-report-id="${escaparHtml(r.id || "")}">
            <div class="report-head">
                <strong>${escaparHtml(r.autor)} · <span style="color:var(--muted);font-weight:500;">${escaparHtml(r.ciudad)}</span></strong>
                <span class="intensity-tag">${escaparHtml(r.intensidadPercibida)}</span>
            </div>
            <div class="report-event">${escaparHtml(r.ubicacionEvento || "Monitoreo General")}</div>
            <p class="report-body">${escaparHtml(r.comentario)}</p>
            <div class="report-foot">
                <span>${fecha}</span>
                ${r.id ? `
                <div class="row-btns">
                    <button type="button" class="icon-btn" onclick="editarReporteUI('${escaparHtml(r.id)}', '${escaparHtml(r.intensidadPercibida)}')" aria-label="Editar reporte">${icono("edit")}</button>
                    <button type="button" class="icon-btn" onclick="eliminarReporteUI('${escaparHtml(r.id)}')" aria-label="Eliminar reporte">${icono("trash")}</button>
                </div>` : ""}
            </div>
        </div>
    `;
}

async function enviarReporte(e) {
    e.preventDefault();
    const payload = {
        codigoEvento: eventoObjetivo,
        autor: el.inputAutor.value.trim(),
        ciudad: el.inputCiudad.value.trim(),
        intensidadPercibida: el.selectIntensidad.value,
        comentario: el.inputComentario.value.trim()
    };
    if (!payload.comentario) return;

    try {
        const res = await fetch(`${API_BASE_URL}/api/reportes`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(payload)
        });
        if (res.ok) {
            el.inputComentario.value = "";
            cargarReportes();
            cargarResumen();
        }
    } catch {
        alert("No se pudo enviar el reporte ciudadano.");
    }
}

window.editarReporteUI = async function (id, intensidadActual) {
    const card = el.feedReportes.querySelector(`[data-report-id="${CSS.escape(id)}"]`);
    const actual = card ? card.querySelector(".report-body")?.textContent || "" : "";
    const nuevo = prompt("Editar reporte ciudadano:", actual);
    if (nuevo === null || !nuevo.trim()) return;
    const nuevaInt = prompt("Intensidad percibida:", intensidadActual || "III - Leve") || intensidadActual;
    try {
        const res = await fetch(`${API_BASE_URL}/api/reportes/${encodeURIComponent(id)}`, {
            method: "PUT",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ intensidadPercibida: nuevaInt.trim(), comentario: nuevo.trim() })
        });
        if (res.ok) cargarReportes();
    } catch {
        alert("No se pudo actualizar el reporte.");
    }
};

window.eliminarReporteUI = async function (id) {
    if (!confirm("¿Eliminar este reporte ciudadano?")) return;
    try {
        const res = await fetch(`${API_BASE_URL}/api/reportes/${encodeURIComponent(id)}`, { method: "DELETE" });
        if (res.ok) {
            cargarReportes();
            cargarResumen();
        }
    } catch {
        alert("No se pudo eliminar el reporte.");
    }
};

function conectarTiempoReal() {
    if (eventSource) eventSource.close();
    eventSource = new EventSource(`${API_BASE_URL}/api/sismos/stream`);

    eventSource.addEventListener("percepcion", (e) => {
        actualizarFilaSismo(JSON.parse(e.data));
    });

    eventSource.addEventListener("reporte", () => {
        cargarReportes();
    });

    eventSource.addEventListener("reporte_actualizado", () => {
        cargarReportes();
    });

    eventSource.addEventListener("reporte_eliminado", () => {
        cargarReportes();
    });

    eventSource.addEventListener("limpieza_spark", (e) => {
        pintarResumen(JSON.parse(e.data));
        cargarSismos();
    });
}

async function solicitarLimpiezaSpark() {
    const minMag = el.selectSparkMinMag.value;
    const maxProf = el.selectSparkMaxProf.value;
    const originalHtml = el.btnEjecutarSpark.innerHTML;
    el.btnEjecutarSpark.disabled = true;
    el.btnEjecutarSpark.innerHTML = `<span>Verificando señales de estaciones sísmicas...</span>`;
    el.sparkBadgeVersion.textContent = "Actualizando boletín...";

    try {
        const res = await fetch(`${API_BASE_URL}/api/sismos/limpiar-spark?minMag=${encodeURIComponent(minMag)}&maxProf=${encodeURIComponent(maxProf)}`, {
            method: "POST"
        });
        if (!res.ok) throw new Error();
        const resumen = await res.json();
        pintarResumen(resumen);
        paginaActual = 0;
        await cargarSismos();
    } catch {
        alert("No se pudo actualizar el boletín sísmico en este momento.");
    } finally {
        el.btnEjecutarSpark.disabled = false;
        el.btnEjecutarSpark.innerHTML = originalHtml;
    }
}

async function alternarMuestraCruda() {
    if (!el.rawSampleDrawer.classList.contains("hidden")) {
        el.rawSampleDrawer.classList.add("hidden");
        return;
    }
    el.rawSampleDrawer.classList.remove("hidden");
    el.rawSampleDrawer.textContent = "Consultando señales recientes descartadas por las estaciones...";
    try {
        const res = await fetch(`${API_BASE_URL}/api/sismos/crudos-muestra?limite=10`);
        const lista = await res.json();
        el.rawSampleDrawer.innerHTML = `
            <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:0.5rem;">
                <strong>Señales descartadas automáticamente antes de publicar el boletín oficial:</strong>
                <button type="button" class="btn btn-glass-sm" onclick="document.getElementById('rawSampleDrawer').classList.add('hidden')">Ocultar detalle</button>
            </div>
            <table class="raw-sample-table">
                <thead>
                    <tr>
                        <th>Código Estación</th>
                        <th>Zona Reportada</th>
                        <th>Lectura de Magnitud</th>
                        <th>Profundidad</th>
                        <th>Motivo de Descarte</th>
                    </tr>
                </thead>
                <tbody>
                    ${lista.map(d => `
                        <tr>
                            <td class="mono">${escaparHtml(d.codigoEvento)}</td>
                            <td>${escaparHtml(d.lugarCrudo || "Sin ubicación")}</td>
                            <td class="mono">${d.magnitudCruda === null || d.magnitudCruda === undefined ? "Sin lectura" : d.magnitudCruda} (${escaparHtml(d.tipoMagnitud || "-")})</td>
                            <td class="mono">${d.profundidadKm === null || d.profundidadKm === undefined ? "Sin lectura" : Number(d.profundidadKm).toFixed(2) + " km"}</td>
                            <td class="raw-anomaly">${escaparHtml(d.anomaliaDetectada)}</td>
                        </tr>
                    `).join("")}
                </tbody>
            </table>
        `;
    } catch {
        el.rawSampleDrawer.textContent = "No se pudo consultar el registro de señales.";
    }
}

async function reiniciarEstadoCrudo() {
    if (!confirm("¿Vaciar las colecciones limpias para dejar únicamente los +67,900 registros crudos en MongoDB Atlas y demostrar la limpieza desde cero?")) return;
    try {
        const res = await fetch(`${API_BASE_URL}/api/sismos/limpios`, { method: "DELETE" });
        if (res.ok) {
            const resumen = await res.json();
            pintarResumen(resumen);
            paginaActual = 0;
            await cargarSismos();
        }
    } catch {
        alert("No se pudo reiniciar la vista limpia.");
    }
}

function icono(nombre) {
    return `<svg class="i" aria-hidden="true"><use href="#i-${nombre}"/></svg>`;
}

function escaparHtml(texto) {
    if (texto === null || texto === undefined) return "";
    return String(texto)
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;")
        .replace(/'/g, "&#039;");
}

iniciar();
