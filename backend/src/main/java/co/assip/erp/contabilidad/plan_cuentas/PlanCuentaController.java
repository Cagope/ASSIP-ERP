package co.assip.erp.contabilidad.plan_cuentas;

import org.springframework.web.bind.annotation.*;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;

import java.util.List;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.contabilidad.informes.balances.balance_detallado_mensual.BalanceDetalladoMensualRepository;

@RestController
@RequestMapping("/contabilidad/plan-cuentas")
public class PlanCuentaController {

    private final PlanCuentaService service;
    private final AccessValidator accessValidator;
    private final UsuarioSesionService usuarioSesionService;

    private final LogEventoService logEventoService;
    private final BalanceDetalladoMensualRepository agencias;

    public PlanCuentaController(PlanCuentaService service, AccessValidator accessValidator, UsuarioSesionService usuarioSesionService, LogEventoService logEventoService, BalanceDetalladoMensualRepository agencias) {
        this.service = service;
        this.accessValidator = accessValidator;
        this.usuarioSesionService = usuarioSesionService;
        this.logEventoService = logEventoService;
        this.agencias = agencias;
    }

    // ==========================================================
    // LISTAR POR AGENCIA
    // GET /contabilidad/plan-cuentas/agencia/{idAgencia}
    // ==========================================================
    @GetMapping("/agencia/{idAgencia}")
    public List<PlanCuenta> listarPorAgencia(@PathVariable Integer idAgencia) {
        return service.listarPorAgencia(idAgencia);
    }

    // ==========================================================
    // OBTENER DETALLE POR ID
    // GET /contabilidad/plan-cuentas/{id}
    // ==========================================================
    @GetMapping("/{id}")
    public PlanCuenta obtener(@PathVariable Integer id) {
        return service.obtener(id);
    }

    // ==========================================================
    // CREAR
    // POST /contabilidad/plan-cuentas
    // ==========================================================
    @PostMapping
    public PlanCuenta crear(@RequestBody PlanCuenta dto, HttpServletRequest request) {
        validarAdministracion();
        PlanCuenta cuenta = service.guardar(dto);
        registrarCuenta("CREAR CUENTA CONTABLE", cuenta, request);
        return cuenta;
    }

    // ==========================================================
    // ACTUALIZAR
    // PUT /contabilidad/plan-cuentas/{id}
    // ==========================================================
    @PutMapping("/{id}")
    public PlanCuenta actualizar(@PathVariable Integer id, @RequestBody PlanCuenta dto, HttpServletRequest request) {
        dto.setId(id); // nos aseguramos que use el id de la URL
        validarAdministracion();
        PlanCuenta cuenta = service.guardar(dto);
        registrarCuenta("MODIFICAR CUENTA CONTABLE", cuenta, request);
        return cuenta;
    }

    // ==========================================================
    // ELIMINAR
    // DELETE /contabilidad/plan-cuentas/{id}
    // ==========================================================
    @DeleteMapping("/{id}")
    public void eliminar(@PathVariable Integer id, HttpServletRequest request) {
        validarAdministracion();
        PlanCuenta cuenta = service.obtener(id);
        service.eliminar(id);
        registrarCuenta("ELIMINAR CUENTA CONTABLE", cuenta, request);
    }

    // ==========================================================
// BUSCAR CUENTAS (AUTOCOMPLETE)
// GET /contabilidad/plan-cuentas/buscar
// ==========================================================
    @GetMapping("/buscar")
    public List<PlanCuenta> buscar(
            @RequestParam Integer idAgencia,
            @RequestParam String q
    ) {
        if (q == null || q.trim().length() < 2) {
            return List.of();
        }

        return service.buscarPorAgenciaYTexto(idAgencia, q.trim());
    }
    @PostMapping("/auditoria-listado")
    public void auditarListado(@RequestParam Integer idAgencia,
                               @RequestParam String operacion,
                               @RequestParam Integer registros,
                               HttpServletRequest request) {
        usuarioSesionService.validarAgencia(idAgencia);
        String accion = switch (operacion) {
            case "CONSULTA" -> "CONSULTAR PLAN DE CUENTAS";
            case "EXCEL" -> "EXPORTAR PLAN DE CUENTAS";
            case "IMPRESION" -> "SOLICITAR IMPRESION PLAN DE CUENTAS";
            default -> throw new IllegalArgumentException("Operación no válida.");
        };
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "CONTABILIDAD", accion,
                "Agencia=" + nombreAgencia(idAgencia) + " | Registros=" + registros
                        + " | Operacion=" + operacion, request);
    }

    private String nombreAgencia(Integer idAgencia) {
        return agencias.listarAgencias().stream()
                .filter(a -> a.idAgencia().equals(idAgencia))
                .map(a -> a.codigo() + " - " + a.nombre())
                .findFirst().orElse("NO IDENTIFICADA");
    }

    private void registrarCuenta(String accion, PlanCuenta cuenta, HttpServletRequest request) {
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "CONTABILIDAD", accion,
                "Agencia=" + nombreAgencia(cuenta.getIdAgencia())
                        + " | Cuenta=" + cuenta.getCodigoCuenta() + " - " + cuenta.getNombre()
                        + " | Naturaleza=" + cuenta.getNaturaleza()
                        + " | Nivel=" + cuenta.getNivel()
                        + " | Operable=" + (Boolean.TRUE.equals(cuenta.getOperable()) ? "SI" : "NO"), request);
    }

    /** Exige el permiso funcional vigente para modificar la parametrización. */
    private void validarAdministracion() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(usuarioSesionService.idUsuario());
        accessValidator.validarAcceso(usuario, "CONTABILIDAD_PARAMETRIZACION_ADMIN");
    }
}
