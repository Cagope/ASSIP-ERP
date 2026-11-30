package co.assip.erp.cartera.calculosprevios;

import co.assip.erp.cartera.calculosprevios.dto.DetalleCalculosCierreDTO;
import co.assip.erp.cartera.calculosprevios.dto.ResumenAportesGarantiasDTO;
import co.assip.erp.cartera.calculosprevios.dto.ResumenControlesCalculosDTO;
import co.assip.erp.cartera.calculosprevios.dto.ResumenEdadMoraDTO;
import co.assip.erp.cartera.cierremensual.dto.CierreMensualDTO;
import co.assip.erp.cartera.cierremensual.CierreMensualService;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.transaction.annotation.Transactional;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/cartera/calculos-previos")
@RequiredArgsConstructor
public class CalculosPreviosController {

    private static final String PERMISO_VIEW =
            "CARTERA_CIERRE_VIEW";

    private static final String PERMISO_EXECUTE =
            "CARTERA_CIERRE_EXECUTE";

    // =========================================================
    // DEPENDENCIAS
    // =========================================================

    private final CalculosPreviosService service;
    private final CierreMensualService cierreMensualService;
    private final LogEventoService logEventoService;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;

    // =========================================================
    // EJECUTAR CÁLCULOS PREVIOS
    //
    // POST
    // /api/v1/cartera/calculos-previos/{idCierreCartera}/ejecutar
    //
    // REQUISITOS:
    // - fotografía cerrada en firme
    // - cálculos no cerrados en firme
    //
    // RESULTADO:
    // - estado_calculos = E
    // - fecha_calculos_inicio registrada
    //
    // PROCESO:
    // - mora
    // - edad de mora
    // - banderas comunes
    // - edades de riesgo
    // - edades de reestructuración
    // - prorrateo de aportes
    // - prorrateo de garantías
    // - consolidación de garantías
    // - costas judiciales
    //
    // Todavía NO calcula:
    // - VEA
    // - deterioros
    // - edad de PE
    // - edad de homologación
    // - edad contable
    // =========================================================

    @PostMapping("/{idCierreCartera}/ejecutar")
    @Transactional
    public ResponseEntity<Integer> ejecutar(
            @PathVariable Integer idCierreCartera,
            HttpServletRequest request
    ) {

        validarEjecucion();

        Integer resultado = service.ejecutar(idCierreCartera);
        auditar(request, "EJECUTAR CALCULOS PREVIOS DE CARTERA", idCierreCartera, resultado, cierreMensualService.buscarPorId(idCierreCartera));
        return ResponseEntity.ok(resultado);
    }

    // =========================================================
    // CERRAR CÁLCULOS EN FIRME
    //
    // POST
    // /api/v1/cartera/calculos-previos/{idCierreCartera}/cerrar
    //
    // REQUISITOS:
    // - fotografía cerrada en firme
    // - cálculos en estado E
    // - resultados existentes
    // - controles de integridad correctos
    //
    // RESULTADO:
    // - estado_calculos = C
    // - fecha_calculos_firme registrada
    //
    // Una vez cerrado:
    // - no permite volver a ejecutar cálculos
    // - habilita la etapa de Anexo 1
    // =========================================================

    @PostMapping("/{idCierreCartera}/cerrar")
    @Transactional
    public ResponseEntity<CierreMensualDTO> cerrarCalculos(
            @PathVariable Integer idCierreCartera,
            HttpServletRequest request
    ) {

        validarEjecucion();

        CierreMensualDTO resultado = service.cerrarCalculos(idCierreCartera);
        auditar(request, "CERRAR CALCULOS PREVIOS DE CARTERA", idCierreCartera, null, resultado);
        return ResponseEntity.ok(resultado);
    }

    // =========================================================
    // CALCULAR SOLAMENTE MORA
    //
    // Endpoint específico para pruebas y validaciones.
    //
    // POST
    // /api/v1/cartera/calculos-previos/{idCierreCartera}/mora
    // =========================================================

    @PostMapping("/{idCierreCartera}/mora")
    @Transactional
    public ResponseEntity<Integer> calcularMora(
            @PathVariable Integer idCierreCartera,
            HttpServletRequest request
    ) {

        validarEjecucion();

        Integer resultado = service.calcularMora(idCierreCartera);
        auditar(request, "CALCULAR MORA DE CIERRE DE CARTERA", idCierreCartera, resultado, cierreMensualService.buscarPorId(idCierreCartera));
        return ResponseEntity.ok(resultado);
    }

    // =========================================================
    // CALCULAR SOLO PRORRATEO DE APORTES
    //
    // POST
    // /api/v1/cartera/calculos-previos/{idCierreCartera}/aportes
    //
    // Método de soporte.
    // Puede utilizarse para cierres históricos migrados.
    // =========================================================

    @PostMapping("/{idCierreCartera}/aportes")
    @Transactional
    public ResponseEntity<Integer> calcularProrrateoAportes(
            @PathVariable Integer idCierreCartera,
            HttpServletRequest request
    ) {

        validarEjecucion();

        Integer resultado = service.calcularProrrateoAportes(idCierreCartera);
        auditar(request, "CALCULAR PRORRATEO DE APORTES DE CARTERA", idCierreCartera, resultado, cierreMensualService.buscarPorId(idCierreCartera));
        return ResponseEntity.ok(resultado);
    }

    // =========================================================
    // RESUMEN POR CLASIFICACIÓN Y EDAD DE MORA
    // =========================================================

    @GetMapping("/{idCierreCartera}/resumen-edad-mora")
    public ResponseEntity<List<ResumenEdadMoraDTO>>
    obtenerResumenEdadMora(
            @PathVariable Integer idCierreCartera
    ) {

        validarConsulta();

        return ResponseEntity.ok(
                service.obtenerResumenEdadMora(
                        idCierreCartera
                )
        );
    }

    // =========================================================
    // RESUMEN DE CONTROLES DE CÁLCULOS
    //
    // GET
    // /api/v1/cartera/calculos-previos/
    // {idCierreCartera}/resumen-controles
    //
    // NO ejecuta cálculos.
    // NO modifica información.
    // =========================================================

    @GetMapping("/{idCierreCartera}/resumen-controles")
    public ResponseEntity<ResumenControlesCalculosDTO>
    obtenerResumenControles(
            @PathVariable Integer idCierreCartera
    ) {

        validarConsulta();

        return ResponseEntity.ok(
                service.obtenerResumenControles(
                        idCierreCartera
                )
        );
    }

    // =========================================================
    // RESUMEN DE APORTES Y GARANTÍAS
    //
    // GET
    // /api/v1/cartera/calculos-previos/
    // {idCierreCartera}/resumen-aportes-garantias
    //
    // NO ejecuta cálculos.
    // NO modifica información.
    // =========================================================

    @GetMapping("/{idCierreCartera}/resumen-aportes-garantias")
    public ResponseEntity<ResumenAportesGarantiasDTO>
    obtenerResumenAportesGarantias(
            @PathVariable Integer idCierreCartera
    ) {

        validarConsulta();

        return ResponseEntity.ok(
                service.obtenerResumenAportesGarantias(
                        idCierreCartera
                )
        );
    }

    // =========================================================
    // DETALLE COMPLETO DE CÁLCULOS DEL CIERRE
    //
    // GET
    // /api/v1/cartera/calculos-previos/
    // {idCierreCartera}/detalle-calculos
    //
    // Fuente para:
    // - revisión
    // - auditoría
    // - Excel
    //
    // NO ejecuta cálculos.
    // NO modifica información.
    // =========================================================

    @GetMapping("/{idCierreCartera}/detalle-calculos")
    public ResponseEntity<List<DetalleCalculosCierreDTO>>
    obtenerDetalleCalculosCierre(
            @PathVariable Integer idCierreCartera
    ) {

        validarConsulta();

        return ResponseEntity.ok(
                service.obtenerDetalleCalculosCierre(
                        idCierreCartera
                )
        );
    }

    // =========================================================
    // SEGURIDAD
    // =========================================================

    private void validarConsulta() {

        Usuario usuarioActual = usuarioActual();

        accessValidator.validarAcceso(
                usuarioActual,
                PERMISO_VIEW
        );
    }

    private void validarEjecucion() {

        Usuario usuarioActual = usuarioActual();

        accessValidator.validarAcceso(
                usuarioActual,
                PERMISO_EXECUTE
        );
    }

    private Usuario usuarioActual() {

        Usuario usuarioActual = new Usuario();

        usuarioActual.setIdUsuario(
                usuarioSesionService.idUsuario()
        );

        return usuarioActual;
    }
    // Auditoría funcional: se registra únicamente después de completar la operación.
    private void auditar(
            HttpServletRequest request,
            String accion,
            Integer idCierreSolicitado,
            Integer cantidadProcesada,
            CierreMensualDTO cierre
    ) {
        String descripcion = accion
                + ": id cierre solicitado=" + idCierreSolicitado
                + "; id cierre=" + cierre.getIdCierreCartera()
                + "; agencia=" + cierre.getIdAgencia()
                + "; fecha corte=" + cierre.getFechaCorte()
                + "; estado cierre=" + cierre.getEstadoCierre()
                + "; estado fotografia=" + cierre.getEstadoFotografia()
                + "; estado calculos=" + cierre.getEstadoCalculos()
                + "; cantidad creditos=" + cierre.getCantidadCreditos()
                + (cantidadProcesada != null
                    ? "; registros procesados=" + cantidadProcesada
                    : "");

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "CARTERA",
                accion,
                descripcion,
                request
        );
    }

}