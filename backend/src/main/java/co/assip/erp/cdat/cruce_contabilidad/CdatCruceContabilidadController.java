package co.assip.erp.cdat.cruce_contabilidad;

import co.assip.erp.cdat.cruce_contabilidad.dto.*;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/cdat/cruce-contabilidad")
@RequiredArgsConstructor
public class CdatCruceContabilidadController {
    private final CdatCruceContabilidadService service;
    private final CdatCruceContabilidadPdfService pdfService;
    private final UsuarioSesionService sesion;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    private void validar() {
        Usuario u = new Usuario();
        u.setIdUsuario(sesion.idUsuario());
        accessValidator.validarAcceso(u, "CDAT_INFORMES_VIEW");
    }

    @GetMapping("/agencias")
    public List<Map<String,Object>> agencias() {
        validar();
        return service.agencias();
    }

    @PostMapping("/consultar")
    public CdatCruceContabilidadResponseDTO consultar(@RequestBody CdatCruceContabilidadRequestDTO r, HttpServletRequest http) {
        validar();
        var resultado = service.consultar(r);
        String agencias = resultado.detalle().stream()
            .map(f -> String.valueOf(f.get("codigo_agencia"))).distinct()
            .collect(java.util.stream.Collectors.joining(", "));
        String descripcion = "Agencias=" + agencias + " | Corte=" + r.fechaCorte()
            + " | Saldo de títulos=" + resultado.resumen().get("saldo_cdat")
            + " | Saldo contable=" + resultado.resumen().get("saldo_contabilidad")
            + " | Diferencia=" + resultado.resumen().get("diferencia");
        logEventoService.registrarEvento(sesion.idUsuario(), "CDAT", "VERIFICAR CRUCE CDAT CONTABILIDAD", descripcion, http);
        return resultado;
    }
    @PostMapping("/pdf")
    public org.springframework.http.ResponseEntity<byte[]> imprimir(
            @RequestBody CdatCruceContabilidadResponseDTO verificado, HttpServletRequest http) {
        validar();
        var actual = service.consultar(verificado.solicitud());
        pdfService.validarResultado(verificado, actual);
        byte[] pdf = pdfService.generar(actual, sesion.idUsuario());
        logEventoService.registrarEvento(sesion.idUsuario(), "CDAT",
            "IMPRIMIR CRUCE CDAT CONTABILIDAD",
            "Corte=" + actual.solicitud().fechaCorte()
                + " | Agencias=" + actual.detalle().stream().map(x -> String.valueOf(x.get("codigo_agencia"))).distinct().toList()
                + " | Saldo contable=" + actual.resumen().get("saldo_contabilidad")
                + " | Saldo de títulos=" + actual.resumen().get("saldo_cdat")
                + " | Diferencia=" + actual.resumen().get("diferencia"), http);
        return org.springframework.http.ResponseEntity.ok()
            .contentType(org.springframework.http.MediaType.APPLICATION_PDF)
            .header("Content-Disposition", "inline; filename=cruce-cdat.pdf")
            .body(pdf);
    }
}
