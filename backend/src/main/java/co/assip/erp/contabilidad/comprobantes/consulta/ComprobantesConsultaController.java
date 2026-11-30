package co.assip.erp.contabilidad.comprobantes.consulta;

import lombok.RequiredArgsConstructor;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import java.math.BigDecimal;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * Expone la búsqueda y recuperación de comprobantes contables manuales.
 * Las validaciones de permiso y agencia se realizan en el servicio.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/contabilidad/comprobantes")
public class ComprobantesConsultaController {

    private final ComprobantesConsultaService service;
    private final LogEventoService logEventoService;
    private final UsuarioSesionService usuarioSesionService;
    private final JdbcTemplate jdbc;

    /**
     * Busca comprobantes manuales mediante filtros opcionales.
     * El servicio restringe los resultados a las agencias autorizadas.
     */
    @GetMapping("/buscar")
    public List<ComprobantesConsultaRepository.ResumenComprobante> buscar(
            @RequestParam(required = false) Integer idAgencia,
            @RequestParam(required = false) String tipoComprobante,
            @RequestParam(required = false) String numeroComprobante,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta,
            @RequestParam(required = false) String concepto,
            @RequestParam(required = false) Integer idDatosPersonal,
            @RequestParam(defaultValue = "false") boolean auditar,
            HttpServletRequest request
    ) {
        var resultados = service.buscar(idAgencia, tipoComprobante, numeroComprobante,
                fechaDesde, fechaHasta, concepto, idDatosPersonal);
        if (auditar) {
            String agencia = idAgencia == null ? "TODAS LAS AUTORIZADAS" : resolver(
                    "SELECT concat_ws(' - ', trim(codigo_agencia), trim(nombre_agencia)) FROM general.datos_agencias WHERE id_agencia = ?",
                    idAgencia);
            String tercero = idDatosPersonal == null ? "TODOS" : resolver(
                    "SELECT concat_ws(' - ', trim(documento), trim(concat_ws(' ', nombres, primer_apellido, segundo_apellido))) FROM hoja_vida.datos_personales WHERE id_datos_personal = ?",
                    idDatosPersonal);
            String tipo = texto(tipoComprobante);
            if (tipoComprobante != null && !tipoComprobante.isBlank() && idAgencia != null) {
                tipo = tipoComprobante.trim() + " - " + resolver(
                        "SELECT nombre_tipo_comprobante FROM contabilidad.tipos_comprobantes WHERE id_agencia = ? AND trim(tipo_comprobante) = ?",
                        idAgencia, tipoComprobante.trim());
            }
            registrar("BUSCAR COMPROBANTES CONTABLES",
                    "Agencia=" + agencia + " | Tipo=" + tipo
                    + " | Numero=" + texto(numeroComprobante)
                    + " | Desde=" + texto(fechaDesde) + " | Hasta=" + texto(fechaHasta)
                    + " | Concepto=" + texto(concepto) + " | Tercero=" + tercero
                    + " | Resultados mostrados=" + resultados.size(), request);
        }
        return resultados;
    }

    /**
     * Recupera la cabecera, los movimientos y sus controles documentales.
     * La consulta no modifica ni abre períodos contables.
     */
    @GetMapping("/{idAgencia}/{tipoComprobante}/{numeroComprobante}")
    public ComprobantesConsultaService.ComprobanteCompleto consultar(
            @PathVariable Integer idAgencia,
            @PathVariable String tipoComprobante,
            @PathVariable String numeroComprobante,
            @RequestParam(defaultValue = "false") boolean auditar,
            HttpServletRequest request
    ) {
        var comprobante = service.consultar(idAgencia, tipoComprobante, numeroComprobante);
        if (auditar) {
            var c = comprobante.cabecera();
            BigDecimal debitos = comprobante.movimientos().stream()
                    .map(m -> m.valorDebito() == null ? BigDecimal.ZERO : m.valorDebito())
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal creditos = comprobante.movimientos().stream()
                    .map(m -> m.valorCredito() == null ? BigDecimal.ZERO : m.valorCredito())
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            registrar("CONSULTAR COMPROBANTE CONTABLE",
                    "Agencia=" + texto(c.codigoAgencia()) + " - " + texto(c.nombreAgencia())
                    + " | Tipo=" + texto(c.tipoComprobante()) + " - " + texto(c.nombreTipoComprobante())
                    + " | Numero=" + texto(c.numeroComprobante())
                    + " | Fecha contable=" + texto(c.fechaContable())
                    + " | Concepto=" + texto(c.conceptoComprobante())
                    + " | Debitos=" + debitos.toPlainString() + " | Creditos=" + creditos.toPlainString()
                    + " | Movimientos=" + comprobante.movimientos().size()
                    + " | Origen=" + texto(c.origenTipo()) + " | Estado=" + texto(c.estadoOrigen()), request);
        }
        return comprobante;
    }
    private void registrar(String accion, String descripcion, HttpServletRequest request) {
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(),
                "CONTABILIDAD", accion, descripcion, request);
    }

    private String resolver(String sql, Object... parametros) {
        return jdbc.queryForList(sql, String.class, parametros).stream()
                .filter(v -> v != null && !v.isBlank())
                .findFirst().orElse("SIN CORRESPONDENCIA");
    }

    private String texto(Object valor) {
        return valor == null || valor.toString().isBlank() ? "SIN FILTRO" : valor.toString().trim();
    }
}
