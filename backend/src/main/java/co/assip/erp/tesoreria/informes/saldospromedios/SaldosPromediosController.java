package co.assip.erp.tesoreria.informes.saldospromedios;

import co.assip.erp.tesoreria.informes.saldospromedios.dto.*;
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
@RequestMapping("/tesoreria/informes/saldos-promedios")
@RequiredArgsConstructor
public class SaldosPromediosController {
    private static final String PERMISO = "TESORERIA_INFORMES_SALDOS_PROMEDIOS_VIEW";
    private final SaldosPromediosService service;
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
    public SaldosPromediosResponseDTO consultar(@RequestBody SaldosPromediosRequestDTO request,
            HttpServletRequest http) {
        validarAcceso();
        var datos = service.consultar(request);
        auditar("CONSULTAR SALDOS PROMEDIOS DIARIOS", datos, http, "");
        return datos;
    }

    @PostMapping("/exportar/excel")
    public ResponseEntity<byte[]> exportar(@RequestBody SaldosPromediosRequestDTO request,
            HttpServletRequest http) throws IOException {
        return exportar(request, http, false);
    }

    @PostMapping("/diarios/exportar/excel")
    public ResponseEntity<byte[]> exportarDiarios(@RequestBody SaldosPromediosRequestDTO request,
            HttpServletRequest http) throws IOException {
        return exportar(request, http, true);
    }

    private ResponseEntity<byte[]> exportar(SaldosPromediosRequestDTO request,
            HttpServletRequest http, boolean diarios) throws IOException {
        validarAcceso();
        var datos = service.consultar(request);
        byte[] archivo = SaldosPromediosExcel.generar(datos, diarios);
        auditar(diarios ? "EXPORTAR SALDOS DIARIOS" : "EXPORTAR SALDOS PROMEDIOS DIARIOS",
                datos, http, " | Formato=Excel");
        String nombre = (diarios ? "saldos_diarios_" : "saldos_promedios_")
                + datos.fechaInicial() + "_" + datos.fechaFinal() + ".xlsx";
        return ResponseEntity.ok().header("Content-Disposition", "attachment; filename=" + nombre)
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(archivo);
    }

    private void auditar(String accion, SaldosPromediosResponseDTO datos,
            HttpServletRequest http, String adicional) {
        String agencias = datos.agencias().stream().map(a -> a.get("codigo_agencia").toString())
                .collect(Collectors.joining(", "));
        String descripcion = "Agencias=" + agencias + " | Desde=" + datos.fechaInicial()
                + " | Hasta=" + datos.fechaFinal() + " | Grupo=" + datos.grupo()
                + " | Modalidad=" + datos.modalidad() + " | Registros=" + datos.filas().size()
                + " | Promedio=" + datos.total().get("saldo_promedio") + adicional;
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "TESORERIA", accion, descripcion, http);
    }

    private void validarAcceso() {
        var usuario = usuarioRepository.findById(usuarioSesionService.idUsuario())
                .filter(u -> Boolean.TRUE.equals(u.getActivo()))
                .orElseThrow(() -> new SecurityException("El usuario autenticado no está activo."));
        accessValidator.validarAcceso(usuario, PERMISO);
    }
}
