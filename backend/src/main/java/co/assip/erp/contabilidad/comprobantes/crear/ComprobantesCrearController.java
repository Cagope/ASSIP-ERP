
package co.assip.erp.contabilidad.comprobantes.crear;

import co.assip.erp.contabilidad.comprobantes.crear.dto.ComprobanteCrearRequestDTO;

import co.assip.erp.general.agencia.AgenciaRepository;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;

import jakarta.servlet.http.HttpServletRequest;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import java.sql.SQLException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.springframework.transaction.annotation.Transactional;

/**
 * Controlador para la creación de comprobantes contables manuales.
 *
 * Expone el registro de comprobantes y la consulta
 * del catálogo de tipos de control documental.
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/contabilidad/comprobantes")
public class ComprobantesCrearController {

    private final ComprobantesCrearService service;

    private final NamedParameterJdbcTemplate jdbc;
    private final AgenciaRepository agenciaRepository;
    private final UsuarioSesionService usuarioSesionService;
    private final LogEventoService logEventoService;

    /**
     * Consulta los tipos de control de entrada y salida
     * configurados en Contabilidad.
     *
     * La obligatoriedad del documento se determina
     * mediante la parametrización de PostgreSQL.
     */
    @GetMapping("/tipos-control")
    public List<TipoControlResponse> listarTiposControl() {

        String sql = """
            SELECT
                id_tipos_control,
                descripcion,
                COALESCE(pide_documento, FALSE) AS pide_documento
            FROM contabilidad.tipos_control_ent_sal
            ORDER BY id_tipos_control
            """;

        return jdbc.query(
                sql,
                (rs, rowNum) -> new TipoControlResponse(
                        rs.getInt("id_tipos_control"),
                        rs.getString("descripcion"),
                        rs.getBoolean("pide_documento")
                )
        );
    }

    /**
     * Crea un comprobante contable manual.
     *
     * La validación de permisos, agencia, período y movimientos
     * se realiza en el servicio.
     *
     * @return comprobante creado con su consecutivo definitivo.
     */
    @PostMapping
    @Transactional
    public ResponseEntity<ComprobanteCreadoResponse> crear(
            @RequestBody ComprobanteCrearRequestDTO solicitud,
            HttpServletRequest request
    ) {

        String numeroComprobante = service.crear(
                solicitud,
                request
        );

        ComprobanteCreadoResponse respuesta =
                new ComprobanteCreadoResponse(
                        solicitud.idAgencia(),
                        solicitud.tipoComprobante().trim().toUpperCase(),
                        numeroComprobante,
                        "Comprobante creado correctamente."
                );

        registrarAuditoria(solicitud, respuesta, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(respuesta);
    }

    /** Traduce errores de integridad sin exponer detalles de PostgreSQL. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> manejarIntegridad(
            DataIntegrityViolationException ex
    ) {
        log.error("Error de integridad al crear comprobante", ex);
        for (Throwable causa = ex; causa != null; causa = causa.getCause()) {
            if (causa instanceof SQLException sql
                    && "23505".equals(sql.getSQLState())
                    && sql.getMessage() != null
                    && sql.getMessage().contains("ux_conceptos_agencia_tipo_numero")) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                        "message", "El consecutivo generado ya existe para la agencia "
                                + "y el tipo de comprobante seleccionados. Solicite al "
                                + "administrador revisar el consecutivo contable. "
                                + "No se registró el comprobante."
                ));
            }
        }
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                "message", "No se pudo registrar el comprobante por una restricción "
                        + "de integridad de datos. Comuníquese con el administrador."
        ));
    }

    /** Conserva los mensajes funcionales de las validaciones existentes. */
    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class})
    public ResponseEntity<Map<String, String>> manejarValidacion(RuntimeException ex) {
        String mensaje = ex.getMessage();
        // No mostrar identificadores internos de cuentas ni nombres técnicos de campos.
        if (mensaje == null || mensaje.isBlank()) {
            mensaje = "Revise los datos del comprobante.";
        } else if (mensaje.contains("control_entrada_salida=true")) {
            mensaje = "Una de las cuentas exige documento soporte. Revise los movimientos.";
        } else if (mensaje.contains("Cuenta=")) {
            mensaje = "El documento soporte supera 20 caracteres. Revise los movimientos.";
        } else if (mensaje.matches("(?s).*La cuenta [0-9]+ no requiere control documental.*")) {
            mensaje = "Una de las cuentas no requiere control documental. Revise los movimientos.";
        } else if (mensaje.matches("(?s).*(idAgencia|idCatalogoCuenta|idDatosPersonal|fechaAuxiliar|tipoComprobante|numeroComprobante|conceptoComprobante).*")) {
            mensaje = "Faltan datos obligatorios del comprobante o de sus movimientos. Revise la captura.";
        }
        return ResponseEntity.badRequest().body(Map.of("message", mensaje));
    }

    /** Registra un único evento funcional por comprobante creado. */
    private void registrarAuditoria(
            ComprobanteCrearRequestDTO solicitud,
            ComprobanteCreadoResponse respuesta,
            HttpServletRequest request
    ) {
        String agencia = agenciaRepository.findById(solicitud.idAgencia())
                .map(a -> a.getCodigoAgencia() + " - " + a.getNombreAgencia())
                .orElse("NO IDENTIFICADA");

        String tipo = respuesta.tipoComprobante();
        List<String> nombres = jdbc.query(
                """
                SELECT nombre_tipo_comprobante
                FROM contabilidad.tipos_comprobantes
                WHERE tipo_comprobante = :tipo AND id_agencia = :agencia
                """,
                Map.of("tipo", tipo, "agencia", solicitud.idAgencia()),
                (rs, rowNum) -> rs.getString("nombre_tipo_comprobante")
        );
        String tipoDescripcion = nombres.isEmpty() || nombres.get(0) == null
                ? tipo : tipo + " - " + nombres.get(0);

        BigDecimal debitos = solicitud.movimientos().stream()
                .map(ComprobanteCrearRequestDTO.Detalle::valorDebito)
                .filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal creditos = solicitud.movimientos().stream()
                .map(ComprobanteCrearRequestDTO.Detalle::valorCredito)
                .filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "CONTABILIDAD",
                "CREAR COMPROBANTE",
                "Agencia=" + agencia
                        + " | Tipo=" + tipoDescripcion
                        + " | Numero=" + respuesta.numeroComprobante()
                        + " | Fecha contable=" + solicitud.fechaContable()
                        + " | Concepto=" + solicitud.conceptoComprobante().trim()
                        + " | Debitos=" + debitos.toPlainString()
                        + " | Creditos=" + creditos.toPlainString()
                        + " | Movimientos=" + solicitud.movimientos().size()
                        + " | Origen=MANUAL",
                request
        );
    }

    /**
     * Datos públicos de un tipo de control documental.
     */
    public record TipoControlResponse(
            Integer idTiposControl,
            String nombreTipoControl,
            Boolean pideDocumento
    ) {
    }

    /**
     * Respuesta de la creación de un comprobante contable.
     */
    public record ComprobanteCreadoResponse(
            Integer idAgencia,
            String tipoComprobante,
            String numeroComprobante,
            String mensaje
    ) {
    }
}
