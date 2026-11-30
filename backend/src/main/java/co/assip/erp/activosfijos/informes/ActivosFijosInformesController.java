package co.assip.erp.activosfijos.informes;

import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/activos-fijos/informes")
@RequiredArgsConstructor
public class ActivosFijosInformesController {

    private static final String PERMISO =
            "ACTIVOS_FIJOS_INFORMES_VIEW";

    private final ActivosFijosInformesService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    // ============================================================
    // INFORME MAESTRO DE ACTIVOS FIJOS
    // GET /activos-fijos/informes/maestro-activos
    // ============================================================
    @GetMapping("/maestro-activos")
    public List<Map<String, Object>> maestroActivos() {

        validarAcceso();

        return service.obtenerMaestroActivos();
    }

    // ============================================================
    // MOVIMIENTOS / KARDEX GENERAL DE ACTIVOS FIJOS
    // GET /activos-fijos/informes/movimientos-activos
    //
    // Filtros opcionales:
    // - idAgencia
    // - codigoMovimiento
    // - fechaIni (yyyy-MM-dd)
    // - fechaFin (yyyy-MM-dd)
    // - idActivoFijo
    // ============================================================
    @GetMapping("/movimientos-activos")
    public List<Map<String, Object>> movimientosActivos(
            @RequestParam(required = false) Integer idAgencia,
            @RequestParam(required = false) String codigoMovimiento,
            @RequestParam(required = false) String fechaIni,
            @RequestParam(required = false) String fechaFin,
            @RequestParam(required = false) Long idActivoFijo,
            HttpServletRequest httpRequest
    ) {

        validarAcceso();

        List<Map<String, Object>> resultados = service.obtenerMovimientosActivos(
                idAgencia,
                codigoMovimiento,
                fechaIni,
                fechaFin,
                idActivoFijo
        );

        String descripcion = "Informe=Movimientos de activos"
                + " | Agencia=" + (idAgencia == null ? "TODAS" : idAgencia)
                + " | Activo=" + (idActivoFijo == null ? "TODOS" : idActivoFijo)
                + " | Movimiento=" + (codigoMovimiento == null || codigoMovimiento.isBlank()
                        ? "TODOS" : codigoMovimiento)
                + " | Fecha inicial=" + (fechaIni == null || fechaIni.isBlank() ? "SIN FILTRO" : fechaIni)
                + " | Fecha final=" + (fechaFin == null || fechaFin.isBlank() ? "SIN FILTRO" : fechaFin)
                + " | Registros=" + resultados.size();

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "ACTIVOS FIJOS",
                "CONSULTAR MOVIMIENTOS DE ACTIVOS",
                descripcion,
                httpRequest
        );

        return resultados;
    }


    // Consulta funcional independiente del informe Movimientos de activos.
    @GetMapping("/kardex-activo")
    public List<Map<String, Object>> kardexActivo(
            @RequestParam Integer idAgencia,
            @RequestParam Long idActivoFijo,
            @RequestParam String fechaIni,
            @RequestParam String fechaFin,
            HttpServletRequest httpRequest
    ) {
        validarAcceso();

        List<Map<String, Object>> resultados = service.obtenerMovimientosActivos(
                idAgencia, null, fechaIni, fechaFin, idActivoFijo
        );

        String placa = "NO DISPONIBLE";
        String nombreActivo = "NO DISPONIBLE";
        if (!resultados.isEmpty()) {
            Map<String, Object> primero = resultados.get(0);
            placa = String.valueOf(primero.getOrDefault("placa_activo", "NO DISPONIBLE"));
            nombreActivo = String.valueOf(primero.getOrDefault("nombre_activo", "NO DISPONIBLE"));
        }

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "ACTIVOS FIJOS",
                "CONSULTAR KARDEX POR ACTIVO",
                "Informe=Kardex por activo | Agencia=" + idAgencia
                        + " | Placa=" + placa
                        + " | Activo=" + nombreActivo
                        + " | Fecha inicial=" + fechaIni
                        + " | Fecha final=" + fechaFin
                        + " | Movimientos=" + resultados.size(),
                httpRequest
        );
        return resultados;
    }

    // ============================================================
    // RESUMEN DE MOVIMIENTOS
    // ============================================================
    @GetMapping("/resumen-movimientos")
    public List<Map<String, Object>> resumenMovimientos(
            @RequestParam(required = false) Integer idAgencia,
            @RequestParam(required = false) String codigoMovimiento,
            HttpServletRequest httpRequest
    ) {

        validarAcceso();

        List<Map<String, Object>> resultados = service.obtenerResumenMovimientos(
                idAgencia,
                codigoMovimiento
        );

        String descripcion = "Informe=Resumen mensual de movimientos"
                + " | Agencia=" + (idAgencia == null ? "TODAS" : idAgencia)
                + " | Movimiento=" + (codigoMovimiento == null || codigoMovimiento.isBlank()
                        ? "TODOS" : codigoMovimiento)
                + " | Registros=" + resultados.size();

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "ACTIVOS FIJOS",
                "CONSULTAR RESUMEN MENSUAL ACTIVOS",
                descripcion,
                httpRequest
        );

        return resultados;
    }

    // ============================================================
    // DEPRECIACIÓN ENTRE FECHAS: consulta funcional independiente.
    // ============================================================
    @GetMapping("/depreciacion-entre-fechas")
    public List<Map<String, Object>> depreciacionEntreFechas(
            @RequestParam Integer idAgencia,
            @RequestParam(required = false) Long idActivoFijo,
            @RequestParam String fechaIni,
            @RequestParam String fechaFin,
            HttpServletRequest httpRequest
    ) {
        validarAcceso();

        List<Map<String, Object>> resultados = service.obtenerMovimientosActivos(
                idAgencia, "71", fechaIni, fechaFin, idActivoFijo
        );

        String descripcion = "Informe=Depreciación entre fechas"
                + " | Agencia=" + idAgencia
                + " | Activo=" + (idActivoFijo == null ? "TODOS" : idActivoFijo)
                + " | Fecha inicial=" + fechaIni
                + " | Fecha final=" + fechaFin
                + " | Movimientos=" + resultados.size();

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "ACTIVOS FIJOS",
                "CONSULTAR DEPRECIACION ENTRE FECHAS",
                descripcion,
                httpRequest
        );
        return resultados;
    }

    // ============================================================
    // ACTIVOS PARA CONSULTA DE MOVIMIENTOS
    // ============================================================
    @GetMapping("/activos-movimientos")
    public List<Map<String, Object>> activosMovimientos() {

        validarAcceso();

        return service.obtenerActivosMovimientos();
    }

    // ============================================================
    // SEGURIDAD
    // ============================================================
    private void validarAcceso() {

        Usuario usuarioActual = new Usuario();
        usuarioActual.setIdUsuario(
                usuarioSesionService.idUsuario()
        );

        accessValidator.validarAcceso(
                usuarioActual,
                PERMISO
        );
    }
}