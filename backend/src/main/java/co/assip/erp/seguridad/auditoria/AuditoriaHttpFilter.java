package co.assip.erp.seguridad.auditoria;

import co.assip.erp.seguridad.sesion.SecurityUtils;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/** Registra una actuación HTTP autenticada por solicitud, sin alterar su resultado. */
@Component
@RequiredArgsConstructor
public class AuditoriaHttpFilter extends OncePerRequestFilter {

    private static final Logger LOGGER = LoggerFactory.getLogger(AuditoriaHttpFilter.class);
    private static final String AUDITORIA_FUNCIONAL = "ASSIP_AUDITORIA_FUNCIONAL_CONFIRMADA";

    private final LogEventoHttpWriter writer;
    private final LogSistemaWriter sistemaWriter;
    private final AuditoriaDescripcionNegocioService descripcionNegocioService;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return "OPTIONS".equalsIgnoreCase(request.getMethod())
                || (!request.getRequestURI().startsWith("/api/v1/")
                    && !request.getRequestURI().startsWith("/auth/"));
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain
    ) throws ServletException, IOException {

        long inicio = System.nanoTime();
        Throwable fallo = null;
        try {
            chain.doFilter(request, response);
        } catch (ServletException | IOException | RuntimeException ex) {
            fallo = ex;
            throw ex;
        } finally {
            registrarSistema(request, response, fallo, inicio);
            registrar(request, response, fallo);
        }
    }

    /** Registro técnico independiente, antes de aplicar exclusiones funcionales. */
    private void registrarSistema(
            HttpServletRequest request,
            HttpServletResponse response,
            Throwable fallo,
            long inicio
    ) {
        try {
            int codigo = response.getStatus();
            long duracion = java.util.concurrent.TimeUnit.NANOSECONDS.toMillis(
                    System.nanoTime() - inicio);

            String ruta = request.getRequestURI();
            String relativa = ruta.replaceFirst("^/api/v1/", "").replaceFirst("^/", "");
            String modulo = relativa.split("/", 2)[0];
            if (modulo.isBlank()) {
                modulo = "GENERAL";
            }

            // Usar el patrón MVC, no los valores de parámetros personales.
            Object patron = request.getAttribute(
                    org.springframework.web.servlet.HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
            String operacion = request.getMethod() + " "
                    + (patron != null ? patron.toString() : "/" + modulo + "/[RUTA RESERVADA]");
            String resultado = fallo != null || codigo >= 500 ? "FALLIDA"
                    : codigo == 401 || codigo == 403 ? "RECHAZADA"
                    : codigo >= 400 ? "FALLIDA" : "EXITOSA";
            String descripcion = operacion + " - estado HTTP observado " + codigo
                    + " - duración " + duracion + " ms";
            if (fallo != null) {
                descripcion += " - excepción " + fallo.getClass().getSimpleName();
            }

            sistemaWriter.registrar(LogEvento.builder()
                    .idUsuario(SecurityUtils.getIdUsuario())
                    .modulo(recortar(modulo.toUpperCase(java.util.Locale.ROOT), 100))
                    .accion(recortar(operacion, 100))
                    .descripcion(descripcion)
                    .fechaEvento(java.time.LocalDateTime.now())
                    .ipOrigen(recortar(request.getRemoteAddr(), 50))
                    .userAgent(request.getHeader("User-Agent"))
                    .resultado(resultado)
                    .build());
        } catch (Exception ex) {
            LOGGER.error("No fue posible persistir el registro técnico HTTP", ex);
        }
    }

    private void registrar(HttpServletRequest request, HttpServletResponse response, Throwable fallo) {
        try {
            Integer idUsuario = SecurityUtils.getIdUsuario();
            if (idUsuario == null) {
                return;
            }

            // La auditoría funcional confirmada sustituye al registro HTTP
            // únicamente si la petición terminó correctamente. Si hubo un
            // error posterior, conservamos también la evidencia del fallo.
            int codigo = response.getStatus();
            boolean errorHttp = fallo != null || codigo >= 400;
            if (!errorHttp && Boolean.TRUE.equals(request.getAttribute(AUDITORIA_FUNCIONAL))) {
                return;
            }

            String ruta = request.getRequestURI();
            // Cobro Prejurídico: selectores auxiliares exitosos.
            // Conservar el registro técnico y todos los fallos o rechazos.
            if (!errorHttp && codigo >= 200 && codigo < 300
                    && "GET".equalsIgnoreCase(request.getMethod())
                    && (ruta.equals("/api/v1/cartera/gestion-cobro/prejuridico/agencias")
                        || ruta.equals("/api/v1/cartera/gestion-cobro/prejuridico/abogados"))) {
                return;
            }

            // Cobro Preventivo: la carga de agencias no es una actuación funcional.
            // El registro masivo tiene auditoría propia cuando inserta gestiones.
            // Conservar errores, accesos rechazados y el registro técnico HTTP.
            if (!errorHttp && codigo >= 200 && codigo < 300
                    && (("GET".equalsIgnoreCase(request.getMethod())
                         && ruta.equals("/api/v1/cartera/gestion-cobro/preventivo/agencias"))
                        || ("POST".equalsIgnoreCase(request.getMethod())
                         && ruta.equals("/api/v1/cartera/gestion-cobro/preventivo/registrar")))) {
                return;
            }

            // Ajustes de Caja: las cargas y vistas previas exitosas no son
            // operaciones financieras. Mantener fallos y registro técnico.
            if (!errorHttp && codigo >= 200 && codigo < 300
                    && (("GET".equalsIgnoreCase(request.getMethod())
                         && ruta.equals("/api/v1/tesoreria/sobrantes-faltantes/cajas"))
                        || ("POST".equalsIgnoreCase(request.getMethod())
                         && ruta.equals("/api/v1/tesoreria/sobrantes-faltantes/preview-contable")))) {
                return;
            }
            // Cargas de contexto y catálogos de solo lectura. No omitir
            // fallos, redirecciones ni operaciones de escritura.
            if (fallo == null && codigo >= 200 && codigo < 300
                    && "GET".equalsIgnoreCase(request.getMethod())
                    && (esCargaAuxiliarGeneral(ruta)
                        || esCargaAuxiliarInforme(ruta))) {
                return;
            }
            if (!errorHttp && "GET".equalsIgnoreCase(request.getMethod())
                    && (ruta.equals("/api/v1/contabilidad/informes/libro-registro-social/agencias")
                    || ruta.equals("/api/v1/contabilidad/informes/libro-registro-social/periodos"))) {
                return;
            }

            if (fallo == null && codigo >= 200 && codigo < 300
                    && "GET".equalsIgnoreCase(request.getMethod())
                    && (ruta.equals("/api/v1/cartera/informes/intereses-causados/agencias")
                    || ruta.equals("/api/v1/cartera/informes/intereses-causados/filtros")
                    || ruta.equals("/api/v1/cartera/informes/causacion-intereses/agencias")
                    || ruta.equals("/api/v1/cartera/informes/movimientos-intereses-causados/agencias")
                    || ruta.equals("/api/v1/cartera/informes/causacion-intereses/filtros")
                    || ruta.equals("/api/v1/cartera/informes/movimientos-intereses-causados/filtros")
                    || ruta.equals("/api/v1/cartera/informes/intereses-causados/cortes"))) {
                return;
            }

            // Obligaciones como Codeudor: cargas auxiliares exitosas.
            if (fallo == null && codigo >= 200 && codigo < 300
                    && "GET".equalsIgnoreCase(request.getMethod())
                    && (ruta.equals("/api/v1/cartera/informes/obligaciones-codeudor/agencias")
                    || ruta.equals("/api/v1/cartera/informes/obligaciones-codeudor/filtros")
                    || ruta.equals("/api/v1/cartera/informes/cobro-juridico/agencias")
                    || ruta.equals("/api/v1/cartera/informes/cobro-juridico/filtros")
                    || ruta.equals("/api/v1/cartera/informes/cobro-juridico/cortes"))) {
                return;
            }

            // Dashboard de Nómina: el selector de agencias es una carga auxiliar.
            if (fallo == null && codigo >= 200 && codigo < 300
                    && "GET".equalsIgnoreCase(request.getMethod())
                    && ruta.equals("/api/v1/nomina/analisis/dashboard-nomina/agencias")) {
                return;
            }

            // Movimientos de Alivios: cargas auxiliares exitosas.
            if (fallo == null && codigo >= 200 && codigo < 300
                    && "GET".equalsIgnoreCase(request.getMethod())
                    && (ruta.equals("/api/v1/cartera/informes/movimientos-alivios/agencias")
                    || ruta.equals("/api/v1/cartera/informes/movimientos-alivios/filtros"))) {
                return;
            }

            // Alivios de Cartera: cargas auxiliares exitosas, no consultas funcionales.
            if (fallo == null && codigo >= 200 && codigo < 300
                    && "GET".equalsIgnoreCase(request.getMethod())
                    && (ruta.equals("/api/v1/cartera/informes/alivios-cartera/agencias")
                    || ruta.equals("/api/v1/cartera/informes/alivios-cartera/filtros")
                    || ruta.equals("/api/v1/cartera/informes/alivios-cartera/cortes"))) {
                return;
            }

            // T.A.C.: excluir únicamente las cargas auxiliares exitosas de agencias.
            if (!errorHttp && "GET".equalsIgnoreCase(request.getMethod())
                    && (ruta.equals("/api/v1/depositos/informes/tac/saldos/agencias")
                    || ruta.equals("/api/v1/depositos/informes/tac/verificacion/agencias")
                    || ruta.equals("/api/v1/depositos/informes/tac/novedades-titulos/agencias")
                    || ruta.equals("/api/v1/depositos/informes/tac/estadisticas/agencias"))) {
                return;
            }

            // Certificado de saldos: las cargas auxiliares exitosas no son
            // actuaciones funcionales. Conservar los errores HTTP.
            if (!errorHttp && "GET".equalsIgnoreCase(request.getMethod())
                    && (ruta.equals("/api/v1/depositos/informes/certificado-saldos/agencias")
                    || ruta.equals("/api/v1/depositos/informes/certificado-saldos/emisoras")
                    || ruta.equals("/api/v1/depositos/informes/certificado-saldos/periodos")
                    || ruta.equals("/api/v1/depositos/informes/certificado-saldos/asociados"))) {
                return;
            }

            if (!errorHttp && "GET".equalsIgnoreCase(request.getMethod())
                    && ruta.equals("/api/v1/depositos/informes/asociados-zona-estado/filtros")) {
                return;
            }
            // Informe de movimientos de recaudos: agencias y convenios son
            // cargas auxiliares, no acciones del funcionario. Mantener fallos HTTP.
            if (!errorHttp && "GET".equalsIgnoreCase(request.getMethod())
                    && (ruta.equals("/api/v1/cajas/informes/movimientos-recaudos-convenios/agencias")
                    || ruta.equals("/api/v1/cajas/informes/movimientos-recaudos-convenios/convenios"))) {
                return;
            }
            // Movimientos interagencia: búsqueda de cuentas y preview son
            // consultas auxiliares. La aplicación se registra funcionalmente.
            // Conservar siempre la auditoría de errores HTTP.
            if (!errorHttp && ruta.startsWith("/api/v1/cajas/movimientos_interagencia/")) {
                String metodo = request.getMethod();
                if (("GET".equalsIgnoreCase(metodo)
                        && ruta.equals("/api/v1/cajas/movimientos_interagencia/buscar-cuentas"))
                        || ("POST".equalsIgnoreCase(metodo)
                        && ruta.equals("/api/v1/cajas/movimientos_interagencia/preview"))) {
                    return;
                }
            }
            // Garantías y Cobertura: una consulta general genera un único evento
            // funcional desde /resumen. Las secciones de apoyo no generan HTTP
            // exitoso; los detalles solicitados expresamente sí se auditan.
            if (!errorHttp && "GET".equalsIgnoreCase(request.getMethod())
                    && (ruta.equals("/api/v1/cartera/analisis/garantias-cobertura/bienes")
                    || ruta.equals("/api/v1/cartera/analisis/garantias-cobertura/bienes/insuficientes")
                    || ruta.equals("/api/v1/cartera/analisis/garantias-cobertura/creditos")
                    || ruta.equals("/api/v1/cartera/analisis/garantias-cobertura/creditos/insuficientes")
                    || ruta.equals("/api/v1/cartera/analisis/garantias-cobertura/detalle"))) {
                return;
            }
            // Cartera / Análisis: excluir únicamente cargas auxiliares GET exitosas.
            // Las consultas funcionales (resumen, detalle, cálculos y secciones)
            // permanecen auditadas en sus controladores. Los errores HTTP
            // nunca se excluyen.
            if (!errorHttp && esCargaAuxiliarAnalisisCartera(ruta, request.getMethod())) {
                return;
            }
            // Tasas y condiciones CDAT: las cuatro cargas GET son una sola
            // consulta de pantalla. El resumen registra auditoría funcional
            // solo si el usuario la solicita expresamente.
            if (!errorHttp && "GET".equalsIgnoreCase(request.getMethod())
                    && ruta.startsWith("/api/v1/cdat/analisis/tasas-condiciones/")) {
                return;
            }
            // Causación mensual CDAT: las consultas auxiliares exitosas no
            // representan actuaciones funcionales. Los fallos se conservan.
            if (!errorHttp && ruta.startsWith("/api/v1/cdat/causacion-mensual-cdat/")) {
                String metodo = request.getMethod();
                boolean auxiliar = "GET".equalsIgnoreCase(metodo)
                        && (ruta.equals("/api/v1/cdat/causacion-mensual-cdat/listar")
                        || ruta.startsWith("/api/v1/cdat/causacion-mensual-cdat/proximo-comprobante/")
                        || ruta.matches("/api/v1/cdat/causacion-mensual-cdat/\\d+"));
                boolean preview = "POST".equalsIgnoreCase(metodo)
                        && ruta.equals("/api/v1/cdat/causacion-mensual-cdat/preview");
                if (auxiliar || preview) return;
            }
            // Liquidación diaria CDAT: consultas auxiliares y previsualización
            // no representan una segunda actuación. Los fallos se conservan.
            if (!errorHttp && ruta.startsWith("/api/v1/cdat/liquidacion-diaria/")) {
                boolean auxiliar = "GET".equalsIgnoreCase(request.getMethod())
                        && ruta.startsWith("/api/v1/cdat/liquidacion-diaria/proximo-comprobante/");
                boolean preview = "POST".equalsIgnoreCase(request.getMethod())
                        && ruta.equals("/api/v1/cdat/liquidacion-diaria/preview");
                if (auxiliar || preview) return;
            }
            // Cancelación CDAT: búsquedas y previsualizaciones exitosas son
            // auxiliares. El aplicar exitoso se audita desde el controlador.
            // Los errores HTTP nunca se excluyen.
            if (!errorHttp && ruta.startsWith("/api/v1/cdat/cancelacion/")) {
                String metodo = request.getMethod();
                boolean auxiliarGet = "GET".equalsIgnoreCase(metodo)
                        && (ruta.equals("/api/v1/cdat/cancelacion/cuentas-ahorro")
                        || ruta.startsWith("/api/v1/cdat/cancelacion/proximo-comprobante/"));
                boolean auxiliarPost = "POST".equalsIgnoreCase(metodo)
                        && (ruta.equals("/api/v1/cdat/cancelacion/buscar")
                        || ruta.equals("/api/v1/cdat/cancelacion/preview"));
                if (auxiliarGet || auxiliarPost) return;
            }
            // Inclusión de CDAT: las búsquedas y previsualizaciones son apoyo
            // de la apertura; la creación efectiva se audita funcionalmente.
            // Los errores HTTP permanecen auditados.
            if (!errorHttp && ruta.startsWith("/api/v1/cdat/cdats/")) {
                boolean consultaAuxiliar = "GET".equalsIgnoreCase(request.getMethod())
                        && (ruta.startsWith("/api/v1/cdat/cdats/validar-asociado/")
                        || ruta.equals("/api/v1/cdat/cdats/proximo-codigo")
                        || ruta.startsWith("/api/v1/cdat/cdats/buscar-cotitular/")
                        || ruta.equals("/api/v1/cdat/cdats/cuentas-ahorro")
                        || ruta.startsWith("/api/v1/cdat/cdats/proximo-comprobante/"));
                boolean previsualizacion = "POST".equalsIgnoreCase(request.getMethod())
                        && ruta.equals("/api/v1/cdat/cdats/apertura/preview-contable");
                if (consultaAuxiliar || previsualizacion) {
                    return;
                }
            }
            // Inclusión de CDAT: el listado posterior al guardado y las cargas
            // auxiliares exitosas no son nuevas actuaciones del funcionario.
            // Los errores HTTP siguen registrados.
            if (!errorHttp && "GET".equalsIgnoreCase(request.getMethod())
                    && (ruta.equals("/api/v1/cdat/cdats")
                    || ruta.equals("/api/v1/cajas/provisiones/abiertas")
                    || ruta.equals("/api/v1/contabilidad/tipos-comprobantes/por-agencia")
                    || ruta.equals("/api/v1/cdat/catalogos/amortizaciones")
                    || ruta.equals("/api/v1/catalogos/parentescos"))) {
                return;
            }
            // En Originación, las cargas automáticas, consultas de apoyo y
            // previsualizaciones no son actuaciones funcionales. Conservar
            // siempre los errores HTTP para diagnóstico y trazabilidad.
            if (!errorHttp && esConsultaAutomaticaOriginacion(ruta, request.getMethod())) {
                return;
            }
            // La bandeja y los detalles de Referencias se consultan automáticamente.
            // Los errores HTTP se conservan para diagnóstico.
            if (!errorHttp && "GET".equalsIgnoreCase(request.getMethod())
                    && (ruta.equals("/api/v1/cartera/referencias-personales")
                    || ruta.startsWith("/api/v1/cartera/referencias-personales/"))) {
                return;
            }
            // Pago de Cuotas V1: las consultas GET alimentan automáticamente
            // la pantalla y no representan actuaciones funcionales.
            // Se conservan los errores HTTP para diagnóstico.
            if (!errorHttp && "GET".equalsIgnoreCase(request.getMethod())
                    && (ruta.equals("/api/v1/cartera/pago-cuotas-v1")
                    || ruta.startsWith("/api/v1/cartera/pago-cuotas-v1/"))) {
                return;
            }
            // Prórrogas V1: consultas y previsualizaciones exitosas no
            // modifican información. Conservar los errores HTTP y las
            // confirmaciones, cuya auditoría funcional se registra aparte.
            if (!errorHttp && ruta.startsWith("/api/v1/cartera/prorrogas-v1/")
                    && ("GET".equalsIgnoreCase(request.getMethod())
                    || ("POST".equalsIgnoreCase(request.getMethod())
                    && ruta.equals("/api/v1/cartera/prorrogas-v1/comprobante/preview")))) {
                return;
            }
            // Referencias: los PUT de edición/entrevista sin cambios no son
            // actuaciones funcionales. El resto de modificaciones exitosas
            // se audita explícitamente en el Controller.
            if (!errorHttp && ruta.startsWith("/api/v1/cartera/referencias-personales/")
                    && "PUT".equalsIgnoreCase(request.getMethod())
                    && ruta.matches(".*/referencias/\\d+(?:/entrevista)?")) {
                return;
            }


            // Convenios de recaudo:
            // Las consultas del listado, detalle y búsqueda de cuentas
            // son auxiliares de la administración del convenio.
            // Las modificaciones se auditan funcionalmente.
            // Los errores HTTP permanecen registrados.
            if (!errorHttp
                    && "GET".equalsIgnoreCase(request.getMethod())
                    && (ruta.equals("/api/v1/cajas/convenios_recaudo")
                    || ruta.startsWith("/api/v1/cajas/convenios_recaudo/"))) {
                return;
            }

            // Tesorería: las cargas GET de Movimientos de Fondos,
            // Operaciones Pendientes y Autorización de Comprobantes
            // alimentan las pantallas y no constituyen operaciones financieras.
            // Solo se omiten respuestas exitosas; los errores HTTP se auditan.
            // Las confirmaciones, preparaciones y decisiones POST no se excluyen.
            if (!errorHttp && esConsultaAuxiliarTesoreria(ruta, request.getMethod())) {
                return;
            }

            // La vista previa contable no ejecuta movimientos ni modifica datos.
            // Se conservan los errores HTTP para diagnóstico.
            if (!errorHttp
                    && "POST".equalsIgnoreCase(request.getMethod())
                    && ruta.equals("/api/v1/tesoreria/movimientos-fondos/preview-contable")) {
                return;
            }

            // Las vistas previas de operaciones pendientes no persisten movimientos.
            // Conservar errores HTTP; las confirmaciones se auditan funcionalmente.
            if (!errorHttp
                    && "POST".equalsIgnoreCase(request.getMethod())
                    && (ruta.equals("/api/v1/tesoreria/operaciones-pendientes/preview")
                    || ruta.equals("/api/v1/tesoreria/operaciones-pendientes/preview-recaudo"))) {
                return;
            }

            // Se conserva la ruta concreta para identificar el registro consultado.
            // Nunca se incorporan parámetros de consulta ni cuerpos de solicitudes.
            String operacion = ruta;
            String resultado = fallo != null || codigo >= 500 ? "FALLIDA"
                    : codigo == 401 || codigo == 403 ? "RECHAZADA"
                    : codigo >= 400 ? "FALLIDA" : "EXITOSA";

            String rutaModulo = ruta.replaceFirst("^/api/v1/", "").replaceFirst("^/", "");
            String modulo = rutaModulo.contains("/")
                    ? rutaModulo.substring(0, rutaModulo.indexOf('/')) : rutaModulo;
            if (modulo.isBlank()) {
                modulo = "GENERAL";
            }

            // No se registran parámetros de consulta, cuerpos, tokens ni contraseñas.
            // Las rutas de identificación personal se redactan antes de persistir.
            operacion = protegerIdentificadores(operacion);
            String descripcion = "HTTP " + request.getMethod() + " " + operacion
                    + " - estado HTTP " + codigo;
            // Solo se decodifican consultas individuales autorizadas y exitosas.
            // Si falla la consulta de metadatos, se conserva el evento HTTP original.
            if (!errorHttp && "GET".equalsIgnoreCase(request.getMethod())) {
                descripcion = descripcionNegocioService.describirConsulta(ruta, descripcion);
            }
            LogEvento evento = LogEvento.builder()
                    .idUsuario(idUsuario)
                    .modulo(recortar(modulo.toUpperCase(), 100))
                    .accion(recortar(request.getMethod() + " " + operacion, 100))
                    .descripcion(descripcion)
                    .fechaEvento(java.time.LocalDateTime.now())
                    .ipOrigen(recortar(request.getRemoteAddr(), 50))
                    .userAgent(request.getHeader("User-Agent"))
                    .resultado(resultado)
                    .build();
            writer.registrar(evento);
        } catch (Exception ex) {
            // Una incidencia en la auditoría no modifica la respuesta financiera.
            LOGGER.error("No fue posible persistir la auditoría HTTP", ex);
        }
    }

    /**
     * Contexto de informes: solo rutas de colecciones auxiliares conocidas.
     * El llamador exige GET exitoso; consultas, detalles y errores conservan
     * el respaldo de auditoría existente.
     */
    private static boolean esCargaAuxiliarInforme(String ruta) {
        return ruta.matches(
                "/api/v1/[^/]+/informes/[^/]+(?:/[^/]+)*/(agencias|cajas|filtros|cortes|departamentos)"
        );
    }

    /** Lista explícita de rutas auxiliares revisadas; no incluye datos de asociados. */
    private static boolean esCargaAuxiliarGeneral(String ruta) {
        if (ruta.matches("/api/v1/general/(agencias|zonas|sub-zonas)(/\\d+)?")
                || ruta.matches("/api/v1/catalogos/departamentos/\\d+/ciudades")) {
            return true;
        }
        return switch (ruta) {
            case "/api/v1/contabilidad/dian/formatos/formato1008/agencias",
                 "/api/v1/contabilidad/dian/formatos/formato1008/conceptos",
                 "/api/v1/contabilidad/dian/formatos/formato1009/agencias",
                 "/api/v1/contabilidad/dian/formatos/formato1009/conceptos",
                 "/api/v1/contabilidad/dian/exogena/formato1001concepto5059/agencias",
                 "/api/v1/contabilidad/dian/exogena/formato1001concepto5063/agencias",
                 "/api/v1/contabilidad/dian/exogena/formato1010v9/agencias",
                 "/api/v1/contabilidad/dian/exogena/formato1010v9/periodos",
                 "/api/v1/auth/me", "/auth/me",
                 "/api/v1/catalogos/tipos-documentos",
                 "/api/v1/catalogos/paises",
                 "/api/v1/catalogos/departamentos",
                 "/api/v1/catalogos/ciudades",
                 "/api/v1/catalogos/generos",
                 "/api/v1/catalogos/estados-civiles",
                 "/api/v1/catalogos/niveles-escolares",
                 "/api/v1/catalogos/ocupaciones",
                 "/api/v1/catalogos/tipos-contratos",
                 "/api/v1/catalogos/tipos-empresas",
                 "/api/v1/catalogos/sectores-economicos",
                 "/api/v1/catalogos/actividades-economicas/ses",
                 "/api/v1/catalogos/actividades-economicas/dian",
                 "/api/v1/catalogos/tipos-peps",
                 "/api/v1/catalogos/parentescos",
                 "/api/v1/catalogos/tipos-bienes",
                 "/api/v1/catalogos/niveles-ingresos",
                 "/api/v1/catalogos/tipos-regimen",
                 "/api/v1/catalogos/tipos-viviendas",
                 "/api/v1/catalogos/jornadas-laborales",
                 "/api/v1/catalogos/tipos-directivos",
                 "/api/v1/catalogos/hoja-vida/tipos-bienes",
                 "/api/v1/catalogos/hoja-vida/tipos-inmuebles",
                 "/api/v1/catalogos/hoja-vida/tipos-vehiculos",
                 "/api/v1/catalogos/hoja-vida/tipos-zonas-inmuebles",
                 "/api/v1/catalogos/hoja-vida/tipos-gravamenes",
                 "/api/v1/catalogos/hoja-vida/tipos-maquinaria",
                 "/api/v1/catalogos/hoja-vida/tipos-inversiones",
                 "/api/v1/cartera/catalogos/lineas-credito",
                 "/api/v1/cartera/catalogos/lineas-credito/detalle",
                 "/api/v1/cartera/catalogos/edades-riesgo",
                 "/api/v1/cartera/catalogos/clasificaciones-credito",
                 "/api/v1/cartera/catalogos/clasificaciones-credito/detalle",
                 "/api/v1/cartera/catalogos/destinos-economicos",
                 "/api/v1/cartera/catalogos/garantias-credito",
                 "/api/v1/cartera/catalogos/garantias-credito/detalle",
                 "/api/v1/cartera/catalogos/subgarantias",
                 "/api/v1/cartera/catalogos/fondos-garantias",
                 "/api/v1/cartera/catalogos/estados-cartera",
                 "/api/v1/cartera/catalogos/estados-juridicos",
                 "/api/v1/cartera/catalogos/formas-pago",
                 "/api/v1/cartera/catalogos/formas-pago/detalle",
                 "/api/v1/cartera/catalogos/modalidades-interes",
                 "/api/v1/cartera/catalogos/tipos-cuota",
                 "/api/v1/cartera/catalogos/centrales-riesgo",
                 "/api/v1/cdat/catalogos/amortizaciones",
                 "/api/v1/shared/acciones-cuentas-conjuntas",
                 "/api/v1/shared/estado-ahorro",
                 "/api/v1/shared/estado-ahorro/operativos",
                 "/api/v1/shared/tipo-gmf",
                 "/api/v1/shared/catalogos/parentescos",
                 "/api/v1/contabilidad/tipos-comprobantes/por-agencia" -> true;
            default -> false;
        };
    }

    /** Consultas automáticas de pantallas de Tesorería; nunca excluye errores ni escrituras. */
    private static boolean esConsultaAuxiliarTesoreria(String ruta, String metodo) {
        if (!"GET".equalsIgnoreCase(metodo)) {
            return false;
        }
        return ruta.equals("/api/v1/tesoreria/informes/cheques-caja/agencias")
                || ruta.equals("/api/v1/tesoreria/informes/cheques-caja/cajas")
                || ruta.equals("/api/v1/tesoreria/informes/cheques-caja/bancos")
                || ruta.startsWith("/api/v1/tesoreria/movimientos-fondos/")
                || ruta.equals("/api/v1/tesoreria/operaciones-pendientes")
                || ruta.startsWith("/api/v1/tesoreria/operaciones-pendientes/")
                || ruta.equals("/api/v1/tesoreria/autorizacion-comprobantes/pendientes")
                || ruta.matches("/api/v1/tesoreria/autorizacion-comprobantes/\\d+");
    }

    /** Cargas de contexto y disponibilidad de cortes, no consultas funcionales. */
    private static boolean esCargaAuxiliarAnalisisCartera(String ruta, String metodo) {
        if (!"GET".equalsIgnoreCase(metodo)) {
            return false;
        }
        switch (ruta) {
            // Vector de Comportamiento.
            case "/api/v1/cartera/analisis/vector-comportamiento/corte/fechas":
            // Mora Temprana.
            case "/api/v1/cartera/analisis/mora-temprana/control":
            case "/api/v1/cartera/analisis/mora-temprana/agencias":
            case "/api/v1/cartera/analisis/mora-temprana/lineas":
            // Riesgo y Deterioro.
            case "/api/v1/cartera/analisis/riesgo-deterioro/cortes":
            // Cancelación y Prepago.
            case "/api/v1/cartera/analisis/cancelacion-prepago/control":
            case "/api/v1/cartera/analisis/cancelacion-prepago/cortes":
            // Concentración de Cartera.
            case "/api/v1/cartera/analisis/concentracion-cartera/control":
            case "/api/v1/cartera/analisis/concentracion-cartera/cortes":
            // Análisis de Cosechas.
            case "/api/v1/cartera/analisis/cosechas/cortes":
            // Curación y Reincidencia.
            case "/api/v1/cartera/analisis/curacion-reincidencia/control":
            // Garantías y Cobertura.
            case "/api/v1/cartera/analisis/garantias-cobertura/control":
            case "/api/v1/cartera/analisis/garantias-cobertura/cortes":
            // Matriz de Rodamiento.
            case "/api/v1/cartera/analisis/matriz-rodamiento/cortes":
            // Reciprocidad de Aportes.
            case "/api/v1/cartera/analisis/reciprocidad-aportes/control":
            case "/api/v1/cartera/analisis/reciprocidad-aportes/cortes":
            case "/api/v1/cartera/analisis/reciprocidad-aportes/personas":
            case "/api/v1/cartera/analisis/reciprocidad-aportes/detalle":
            // Roll Forward.
            case "/api/v1/cartera/analisis/roll-forward/cortes":
            case "/api/v1/cartera/analisis/roll-forward/resumen/historico":
            case "/api/v1/cartera/analisis/roll-forward/lineas":
            case "/api/v1/cartera/analisis/roll-forward/tipos-movimiento":
                return true;
            default:
                return false;
        }
    }

    private static boolean esConsultaAutomaticaOriginacion(String ruta, String metodo) {
        String base = "/api/v1/cartera/originacion/";
        if (!ruta.startsWith(base)) {
            return false;
        }
        String relativa = ruta.substring(base.length());
        if ("POST".equalsIgnoreCase(metodo)) {
            return "solicitudes/preview-ente-aprobador".equals(relativa)
                    || "financiero/guardar".equals(relativa);
        }
        if (!"GET".equalsIgnoreCase(metodo)) {
            return false;
        }
        // Los GET de Originación alimentan formularios, catálogos,
        // contexto y validaciones; las modificaciones se auditan al guardar.
        return true;
    }

    /** Oculta identificadores personales en segmentos de ruta conocidos. */
    private static String protegerIdentificadores(String ruta) {
        return ruta.replaceAll(
                "(?i)(/(?:documento|cedula|identificacion|numero-documento|numero_documento)/)[^/]+",
                "$1[RESERVADO]"
        );
    }

    private static String recortar(String valor, int longitud) {
        return valor == null || valor.length() <= longitud
                ? valor : valor.substring(0, longitud);
    }
}
