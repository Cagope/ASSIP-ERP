
package co.assip.erp.cartera.costas_judiciales.administracion;

import co.assip.erp.cartera.costas_judiciales.administracion.dto.CostasJudicialesRequestDTO;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Expone la previsualización y confirmación de costas judiciales.
 * Las validaciones financieras se realizan en el servicio.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/cartera/costas-judiciales")
public class AdministracionCostasJudicialesController {

    private final AdministracionCostasJudicialesService service;
    private final LogEventoService logEventoService;
    private final UsuarioSesionService usuarioSesionService;
    private final JdbcTemplate jdbcTemplate;

    /** Consulta el comprobante sin registrar movimientos. */
    @PostMapping("/comprobante/preview")
    public ResponseEntity<AdministracionCostasJudicialesService.VistaPrevia> previsualizar(
            @RequestBody CostasJudicialesRequestDTO solicitud) {
        return ResponseEntity.ok(service.previsualizar(solicitud));
    }

    /** Confirma el cargo y genera el comprobante contable. */
    @Transactional
    @PostMapping("/confirmar")
    public ResponseEntity<AdministracionCostasJudicialesService.Resultado> confirmar(
            @RequestBody CostasJudicialesRequestDTO solicitud,
            HttpServletRequest request) {
        AdministracionCostasJudicialesService.Resultado resultado = service.confirmar(solicitud);

        Map<String, Object> datos = jdbcTemplate.queryForMap("""
                SELECT c.pagare_cartera, c.id_agencia, dp.documento,
                       TRIM(CONCAT_WS(' ', dp.nombres,
                           dp.primer_apellido, dp.segundo_apellido)) AS titular
                FROM cartera.carteras_creditos c
                JOIN hoja_vida.datos_personales dp
                  ON dp.id_datos_personal = c.id_datos_personal
                WHERE c.id_cartera_credito = ?
                """, solicitud.idCarteraCredito());

        String descripcion = "CAUSAR COSTAS JUDICIALES DE CREDITO: id crédito="
                + solicitud.idCarteraCredito()
                + "; pagaré=" + datos.get("pagare_cartera")
                + "; cédula titular=" + datos.get("documento")
                + "; nombre titular=" + datos.get("titular")
                + "; agencia=" + datos.get("id_agencia")
                + "; id detalle=" + resultado.idDetalle()
                + "; fecha movimiento=" + solicitud.fechaMovimiento()
                + "; valor causado=" + solicitud.valor()
                + "; comprobante=" + resultado.tipoComprobante() + "-"
                + resultado.numeroComprobante().trim()
                + "; saldo costas resultante=" + resultado.saldoCostasJudiciales()
                + "; tercero contrapartida=" + solicitud.idDatosPersonalTercero()
                + "; observación=" + solicitud.observacion().trim() + ".";

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(), "CARTERA",
                "CAUSAR COSTAS JUDICIALES DE CREDITO", descripcion, request);

        return ResponseEntity.ok(resultado);
    }
}
