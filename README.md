# Centinela Sísmico — Big Data con Apache Spark + MongoDB Atlas + Spring Boot Hexagonal

Plataforma de monitoreo de **riesgo sísmico, calidad de datos y alertas de desastres** que resuelve el problema real del ruido instrumental, duplicidad entre estaciones y desestandarización en redes sísmicas globales.

## Arquitectura Medallion + Hexagonal

1. **Capa Bronze (Data Cruda en MongoDB Atlas - `sismos_crudos_bronze`):**
   - Ingesta masiva de **+80,000 registros crudos reales** desde el catálogo del **USGS (United States Geological Survey)**, conservando lecturas de micro-ruido, valores nulos, profundidades negativas de calibración, escalas mixtas (`ml`, `mb`, `mw`, `md`) y duplicados de retransmisión entre estaciones.
2. **Motor de Limpieza y Métricas en Apache Spark (`spark-pipeline/etl_spark_sismos.py`):**
   - Ejecuta **PySpark (`SparkSession`, DataFrames, Spark SQL y `Window` Functions)** sobre Java 21:
     - `dropDuplicates(["codigoEvento"])` para eliminar reportes repetidos entre redes sísmicas.
     - Filtrado de coordenadas inválidas, magnitudes nulas/ruido instrumental y outliers de profundidad (`< 0 km` o `> 750 km`).
     - Imputación de métricas técnicas (`gap`, `rms`, `nst`), normalización de escalas y clasificación en 7 regiones tectónicas.
     - Cálculo científico de **Energía Sísmica en toneladas de TNT** (Gutenberg-Richter), **Índice de Severidad (0–100)** y **Nivel de Riesgo (`CRITICO`, `ALTO`, `MODERADO`, `BAJO`)**.
3. **Capa Gold (Data Limpia en MongoDB Atlas):**
   - `sismos_limpios_gold`: Eventos validados y enriquecidos listos para consulta ciudadana.
   - `metricas_zonas_spark`: Agregaciones regionales calculadas por Apache Spark.
   - `auditoria_limpieza_spark`: Trazabilidad exacta de cuántos datos sucios depuró Spark.
   - `reportes_ciudadanos`: Red ciudadana en tiempo real (*"¿Lo sentiste?"*) con CRUD completo (`POST`, `PUT`, `DELETE`) y SSE.
4. **Backend Spring Boot 3 (Java 21 - Arquitectura Hexagonal) + Frontend Responsivo:**
   - Dominio puro desacoplado de infraestructura, Docker Multi-Stage para Render y Frontend estático listo para Vercel.
