package co.assip.erp.tesoreria.informes.cuentas_compensatorias;

import co.assip.erp.tesoreria.informes.cuentas_compensatorias.dto.*;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.UsuarioRepository;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/tesoreria/informes/cuentas-compensatorias")
@RequiredArgsConstructor
public class CuentasCompensatoriasController {
    private static final String PERMISO = "TESORERIA_INFORMES_CUENTAS_COMPENSATORIAS_VIEW";
    private final CuentasCompensatoriasService service;
    private final UsuarioSesionService usuarioSesionService;
    private final UsuarioRepository usuarioRepository;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    @GetMapping("/agencias")
    public List<Map<String, Object>> agencias() {
        validarAcceso();
        return service.agencias();
    }

    @PostMapping("/consultar")
    public CuentasCompensatoriasResponseDTO consultar(@RequestBody CuentasCompensatoriasRequestDTO request,
            HttpServletRequest http) {
        validarAcceso();
        var datos = service.consultar(request);
        auditar("CONSULTAR CUENTAS COMPENSATORIAS", datos, http, "");
        return datos;
    }

    @PostMapping("/exportar/excel")
    public ResponseEntity<byte[]> exportar(@RequestBody CuentasCompensatoriasRequestDTO request,
            HttpServletRequest http) throws IOException {
        return exportar(request, http, false);
    }

    @PostMapping("/diarios/exportar/excel")
    public ResponseEntity<byte[]> exportarDiarios(@RequestBody CuentasCompensatoriasRequestDTO request,
            HttpServletRequest http) throws IOException {
        return exportar(request, http, true);
    }

    private ResponseEntity<byte[]> exportar(CuentasCompensatoriasRequestDTO request,
            HttpServletRequest http, boolean diarios) throws IOException {
        validarAcceso();
        var datos = service.consultar(request);
        byte[] archivo = CuentasCompensatoriasExcel.generar(datos, true);
        auditar(diarios ? "EXPORTAR DETALLE CUENTAS COMPENSATORIAS" : "EXPORTAR CUENTAS COMPENSATORIAS",
                datos, http, " | Formato=Excel");
        String nombre = (diarios ? "cuentas_compensatorias_detalle_" : "cuentas_compensatorias_")
                + datos.fechaInicial() + "_" + datos.fechaFinal() + ".xlsx";
        return ResponseEntity.ok().header("Content-Disposition", "attachment; filename=" + nombre)
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(archivo);
    }

    private void auditar(String accion, CuentasCompensatoriasResponseDTO datos,
            HttpServletRequest http, String adicional) {
        String agencias = datos.agencias().stream().map(a -> a.get("codigo_agencia").toString())
                .collect(Collectors.joining(", "));
        String descripcion = "Agencias=" + agencias + " | Desde=" + datos.fechaInicial()
                + " | Hasta=" + datos.fechaFinal() + " | Cuenta=" + datos.grupo()
                + " | Modalidad=" + datos.modalidad() + " | Registros=" + datos.filas().size()
                + " | Saldo final=" + datos.total().get("saldo_final")
                + " | Entradas=" + datos.total().get("entradas")
                + " | Salidas=" + datos.total().get("salidas") + adicional;
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "TESORERIA", accion, descripcion, http);
    }

    private void validarAcceso() {
        var usuario = usuarioRepository.findById(usuarioSesionService.idUsuario())
                .filter(u -> Boolean.TRUE.equals(u.getActivo()))
                .orElseThrow(() -> new SecurityException("El usuario autenticado no está activo."));
        accessValidator.validarAcceso(usuario, PERMISO);
    }
}
