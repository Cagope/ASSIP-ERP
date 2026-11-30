package co.assip.erp.reporting.api;

import co.assip.erp.reporting.impl.ReportesRepositoryImpl;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import co.assip.erp.reporting.metadata.ReportingMetadataService;
import org.springframework.web.bind.annotation.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.util.List;
import java.util.Map;

/**
 * 📊 ReportingController — Módulo Reporting ASSIP-ERP
 * ==============================================================
 * Endpoint REST principal del módulo de reportes.
 *
 * 🔹 Endpoints:
 *   GET  /api/v1/reporting/metadata  → Listar vistas disponibles
 *   POST /api/v1/reporting/query     → Ejecutar consulta dinámica segura
 *
 * Autor: Carlos González Pérez
 * Empresa: ERP ASSIP SOLIDARIA Y FINANCIERA
 * Fecha: 2025-11-03
 * ==============================================================
 */
@RestController
@RequestMapping(value = "/reporting", produces = MediaType.APPLICATION_JSON_VALUE)

public class ReportingController {

    private static final Logger LOGGER = LoggerFactory.getLogger(ReportingController.class);
    private final LogEventoService logEventoService;
    private final org.springframework.jdbc.core.JdbcTemplate auditoriaJdbc;
    private final ReportesRepositoryImpl repository;
    private final ReportingMetadataService metadataService;

    @Autowired
    public ReportingController(ReportesRepositoryImpl repository,
                               ReportingMetadataService metadataService,
                               LogEventoService logEventoService,
                               org.springframework.jdbc.core.JdbcTemplate auditoriaJdbc) {
        this.repository = repository;
        this.metadataService = metadataService;
        this.logEventoService = logEventoService;
        this.auditoriaJdbc = auditoriaJdbc;
    }

    /**
     * 🔹 Ejecutar una consulta dinámica segura sobre una vista del esquema reporting.
     */
    @PostMapping("/query")
    public ReportResult ejecutarConsulta(@RequestBody ReportQueryRequest request,
                                         HttpServletRequest httpRequest) {
        // Se mantiene intacta la ejecución y autorización de la consulta original.
        ReportResult resultado = repository.ejecutarConsultaSegura(request);
        registrarConsultaFuncional(request, resultado, httpRequest);
        return resultado;
    }

    /** Registra únicamente consultas cuya vista permite identificar el proceso real. */
    private void registrarConsultaFuncional(ReportQueryRequest request,
                                           ReportResult resultado,
                                           HttpServletRequest httpRequest) {
        if (request == null || request.getSchema() == null || request.getView() == null) {
            return;
        }
        String esquema = request.getSchema().trim();
        String vista = request.getView().trim();
        String modulo;
        String descripcion;

        if ("depositos".equalsIgnoreCase(esquema)
                && "vw_depositos_cuentas_ahorro_total".equalsIgnoreCase(vista)) {
            modulo = "DEPOSITOS";
            descripcion = "Consultó el listado de cuentas de ahorro";
        } else if ("depositos".equalsIgnoreCase(esquema)
                && "vw_extracto_cuentas_persona_total".equalsIgnoreCase(vista)) {
            registrarExtracto(request.getFilters(), resultado, httpRequest);
            return;
        } else if ("reporting".equalsIgnoreCase(esquema)
                && "vw_hoja_vida_general_total_reciente".equalsIgnoreCase(vista)) {
            modulo = "HOJA_VIDA";
            descripcion = "Consultó información general de hoja de vida";
        } else {
            // Otras vistas conservan la auditoría HTTP existente.
            return;
        }

        String filtros = describirFiltros(request.getFilters());
        if (!filtros.isEmpty()) {
            descripcion += "; criterios: " + filtros;
        }
        descripcion += "; registros devueltos: " + resultado.getTotal() + ".";

        try {
            Integer idUsuario = SecurityUtils.getIdUsuario();
            if (idUsuario != null) {
                logEventoService.registrarEvento(idUsuario, modulo,
                        "CONSULTAR " + esquema.toUpperCase() + "." + vista.toUpperCase(),
                        descripcion, httpRequest);
            }
        } catch (RuntimeException ex) {
            // Una incidencia de auditoría no debe impedir la consulta operativa.
            LOGGER.error("No fue posible registrar la consulta funcional de Reporting", ex);
        }
    }

    /** La cuenta se identifica y decodifica en BD, no con nombres enviados por Angular. */
    private void registrarExtracto(Map<String, Object> filtros, ReportResult resultado,
                                  HttpServletRequest httpRequest) {
        if (filtros == null) return;
        Object codigo = filtros.get("codigo_cuenta");
        Object agencia = filtros.get("id_agencia");
        Object forma = filtros.get("id_forma_ahorro");
        Object inicio = filtros.get("fecha_inicial");
        Object fin = filtros.get("fecha_final");
        if (codigo == null || agencia == null || forma == null || inicio == null || fin == null) return;
        try {
            java.time.LocalDate fechaInicio = java.time.LocalDate.parse(String.valueOf(inicio));
            java.time.LocalDate fechaFin = java.time.LocalDate.parse(String.valueOf(fin));
            if (fechaInicio.isAfter(fechaFin)) return;
            java.util.List<Map<String, Object>> filas = auditoriaJdbc.queryForList("""
                    SELECT ca.codigo_cuenta AS cuenta,
                           fa.codigo_forma AS forma_codigo, fa.nombre_forma AS forma_nombre,
                           ag.codigo_agencia AS agencia_codigo, ag.nombre_agencia AS agencia_nombre,
                           dp.documento AS documento
                    FROM depositos.cuentas_ahorro ca
                    LEFT JOIN depositos.formas_ahorro fa ON fa.id_forma_ahorro = ca.id_forma_ahorro
                    LEFT JOIN general.datos_agencias ag ON ag.id_agencia = ca.id_agencia
                    LEFT JOIN hoja_vida.datos_personales dp ON dp.id_datos_personal = ca.id_datos_personal
                    WHERE ca.codigo_cuenta = ? AND ca.id_agencia = ? AND ca.id_forma_ahorro = ?
                    """, String.valueOf(codigo), Integer.valueOf(String.valueOf(agencia)),
                    Integer.valueOf(String.valueOf(forma)));
            if (filas.size() != 1) return;
            Map<String, Object> f = filas.get(0);
            Integer usuario = SecurityUtils.getIdUsuario();
            if (usuario == null) return;
            String descripcion = "Consultó el extracto de la cuenta de ahorro " + f.get("cuenta")
                    + ", forma " + f.get("forma_codigo") + " - " + f.get("forma_nombre")
                    + ", agencia " + f.get("agencia_codigo") + " - " + f.get("agencia_nombre")
                    + ", titular con documento " + f.get("documento")
                    + ", período " + fechaInicio + " a " + fechaFin
                    + "; registros devueltos: " + resultado.getTotal() + ".";
            logEventoService.registrarEvento(usuario, "DEPOSITOS", "CONSULTAR EXTRACTO CUENTA",
                    descripcion, httpRequest);
        } catch (RuntimeException ex) {
            LOGGER.error("No fue posible registrar el extracto de cuenta de ahorro", ex);
        }
    }

    /** Limita los criterios registrados; no almacena el cuerpo completo de la petición. */
    private String describirFiltros(Map<String, Object> filtros) {
        if (filtros == null || filtros.isEmpty()) {
            return "sin filtros";
        }
        StringBuilder descripcion = new StringBuilder();
        int cantidad = 0;
        for (Map.Entry<String, Object> filtro : filtros.entrySet()) {
            if (cantidad >= 8) {
                break;
            }
            String clave = filtro.getKey();
            if (clave == null || !clave.matches("[a-zA-Z_][a-zA-Z0-9_.]{0,59}")) {
                continue;
            }
            String nombre = clave.toLowerCase(java.util.Locale.ROOT);
            if (nombre.contains("password") || nombre.contains("token")
                    || nombre.contains("clave") || nombre.contains("secret")) {
                continue;
            }
            Object valor = filtro.getValue();
            if (valor == null || valor instanceof Map || valor instanceof java.util.Collection) {
                continue;
            }
            String texto = String.valueOf(valor).replaceAll("[\r\n\t]", " ");
            if (texto.length() > 100) {
                texto = texto.substring(0, 100);
            }
            if (descripcion.length() > 0) {
                descripcion.append(", ");
            }
            descripcion.append(clave).append("=").append(texto);
            cantidad++;
        }
        return descripcion.length() == 0 ? "sin criterios simples" : descripcion.toString();
    }

    /**
     * 🔹 Listar metadatos y vistas disponibles en el esquema reporting.
     */
    @GetMapping("/metadata")
    public List<Map<String, Object>> listarMetadata() {
        return repository.listarMetadata();
    }

    /**
     * 🔹 Listar las vistas detectadas con sus descripciones (usando pg_catalog).
     */
    @GetMapping("/vistas")
    public Object listarVistas() {
        return metadataService.listarVistas();
    }
}
