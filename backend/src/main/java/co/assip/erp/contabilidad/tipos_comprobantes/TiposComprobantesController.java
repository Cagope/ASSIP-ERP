package co.assip.erp.contabilidad.tipos_comprobantes;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;

import java.util.List;
import java.util.Objects;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.contabilidad.informes.balances.balance_detallado_mensual.BalanceDetalladoMensualRepository;

@RestController
@RequestMapping("/contabilidad/tipos-comprobantes")
@RequiredArgsConstructor
public class TiposComprobantesController {

    private final TiposComprobantesService service;
    private final AccessValidator accessValidator;
    private final UsuarioSesionService usuarioSesionService;
    private final LogEventoService logEventoService;
    private final BalanceDetalladoMensualRepository agenciasRepository;

    // =================================================
    // LISTAR POR AGENCIA (ACTIVOS + INACTIVOS)
    // =================================================
    @GetMapping
    public List<TipoComprobante> listar(
            @RequestParam(defaultValue = "false") boolean auditar,
            HttpServletRequest request
    ) {
        // CRUD ADMIN → todos (globales + todas las agencias)
        List<TipoComprobante> tipos = service.listar(null, null);
        if (auditar) {
            registrar("CONSULTAR TIPOS DE COMPROBANTES",
                    "Ambito=TODAS LAS AGENCIAS | Registros=" + tipos.size(), request);
        }
        return tipos;
    }

    // =================================================
    // OBTENER (EDITAR)
    // =================================================
    @GetMapping("/{tipo}/{idAgencia}")
    public TipoComprobante obtener(
            @PathVariable String tipo,
            @PathVariable Integer idAgencia
    ) {
        return service.obtener(tipo, idAgencia);
    }

    // =================================================
    // CREAR
    // =================================================
    @PostMapping
    public void crear(@RequestBody TipoComprobante t, HttpServletRequest request) {
        validarAdministracion();
        service.crear(t);
        registrar("CREAR TIPO DE COMPROBANTE", descripcion(t), request);
    }

    // =================================================
    // ACTUALIZAR
    // =================================================
    @PutMapping
    public void actualizar(@RequestBody TipoComprobante t, HttpServletRequest request) {
        validarAdministracion();
        service.actualizar(t);
        registrar("MODIFICAR TIPO DE COMPROBANTE", descripcion(t), request);
    }

    // =========================================================
    // LISTAR PARA PROCESOS (FILTRADO POR AGENCIA)
    // =========================================================
    @GetMapping("/por-agencia")
    public List<TipoComprobante> listarPorAgencia(
            @RequestParam Integer idAgencia
    ) {
        return service.listar(idAgencia, true); // o null si quieres activos+inactivos
    }

    

    private String descripcion(TipoComprobante t) {
        String agencia = agenciasRepository.listarAgencias().stream()
                .filter(a -> Objects.equals(a.idAgencia(), t.getIdAgencia()))
                .map(a -> a.codigo() + " - " + a.nombre())
                .findFirst().orElse("NO IDENTIFICADA");
        return "Agencia=" + agencia
                + " | Tipo=" + t.getTipoComprobante()
                + " | Nombre=" + t.getNombreTipoComprobante()
                + " | Consecutivo=" + t.getCscComprobante()
                + " | Activo=" + (Boolean.TRUE.equals(t.getComprobanteActivo()) ? "SI" : "NO");
    }

    private void registrar(String accion, String descripcion, HttpServletRequest request) {
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(),
                "CONTABILIDAD", accion, descripcion, request);
    }

    /** Exige el permiso funcional vigente para modificar la parametrización. */
    private void validarAdministracion() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(usuarioSesionService.idUsuario());
        accessValidator.validarAcceso(usuario, "CONTABILIDAD_PARAMETRIZACION_ADMIN");
    }
}
