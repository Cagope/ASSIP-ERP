package co.assip.erp.contabilidad.dian.herramientas.auxiliarresumido;

import co.assip.erp.contabilidad.dian.herramientas.auxiliarresumido.dto.*;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/contabilidad/dian/herramientas/auxiliarresumido")
@RequiredArgsConstructor
public class AuxiliarResumidoController {

    private final AuxiliarResumidoService service;
    private final AuxiliarResumidoExcelService excel;
    private final UsuarioSesionService sesion;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    @GetMapping("/agencias")
    public List<Map<String, Object>> agencias() {
        validar();
        return service.agencias();
    }

    @PostMapping("/consultar")
    public AuxiliarResumidoResponseDTO consultar(
            @RequestBody AuxiliarResumidoRequestDTO filtro, HttpServletRequest http) {
        validar();
        var resultado = service.consultar(filtro);
        auditar("CONSULTAR AUXILIAR " + modalidad(filtro) + " EXOGENA", filtro, resultado, http);
        return resultado.vistaPrevia();
    }

    @PostMapping("/exportar")
    public ResponseEntity<byte[]> exportar(
            @RequestBody AuxiliarResumidoRequestDTO filtro, HttpServletRequest http)
            throws IOException {
        validar();
        var resultado = service.consultar(filtro);
        byte[] archivo = excel.generar(resultado, filtro.detallado());
        auditar("EXPORTAR AUXILIAR " + modalidad(filtro) + " EXOGENA", filtro, resultado, http);
        String codigoAgencia = resultado.agencia().split(" - ", 2)[0];
        var formato = java.time.format.DateTimeFormatter.BASIC_ISO_DATE;
        String nombre = "DIAN_AUXILIAR_" + modalidad(filtro)
                + "_AG" + codigoAgencia
                + "_" + filtro.desde().format(formato)
                + "_" + filtro.hasta().format(formato) + ".xlsx";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + nombre)
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(archivo);
    }

    private String modalidad(AuxiliarResumidoRequestDTO filtro) {
        return filtro.detallado() ? "DETALLADO" : "RESUMIDO";
    }

    private void validar() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(sesion.idUsuario());
        accessValidator.validarAcceso(usuario, "CONTABILIDAD_VIEW");
    }

    private void auditar(String accion, AuxiliarResumidoRequestDTO filtro,
            AuxiliarResumidoService.Resultado resultado, HttpServletRequest http) {
        var t = resultado.totales();
        String descripcion = "Agencia=" + resultado.agencia()
                + " | Desde=" + filtro.desde() + " | Hasta=" + filtro.hasta()
                + " | Cuentas=" + valor(filtro.cuentaDesde()) + " a " + valor(filtro.cuentaHasta())
                + " | Terceros=" + valor(filtro.documento())
                + " | Registros=" + t.registros() + " | Cuentas contables=" + t.cuentas()
                + " | Terceros identificados=" + t.terceros() + " | Movimientos=" + t.movimientos()
                + " | Débitos=" + t.totalDebitos().toPlainString()
                + " | Créditos=" + t.totalCreditos().toPlainString();
        logEventoService.registrarEvento(sesion.idUsuario(), "CONTABILIDAD", accion, descripcion, http);
    }

    private String valor(String texto) {
        return texto == null || texto.isBlank() ? "TODOS" : texto.trim();
    }
}
