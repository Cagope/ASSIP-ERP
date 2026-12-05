package co.assip.erp.cdat.informes.consulta_cdats;

import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/cdat/informes/consulta-cdats")
@RequiredArgsConstructor
public class ConsultaCdatsController {

    private static final String PERMISO =
            "CDAT_INFORMES_VIEW";

    private final ConsultaCdatsService service;
    private final ConsultaCdatsExtractoPdfService pdfService;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    @GetMapping
    public List<Map<String, Object>> consultarCdats(
            @RequestParam(required = false) String documento,
            @RequestParam(required = false) String nombres,
            @RequestParam(required = false) String primerApellido,
            @RequestParam(required = false) String segundoApellido,
            @RequestParam(required = false) String codigoCdat,
            HttpServletRequest request
    ) {

        validarAcceso();

        List<Map<String, Object>> resultado = service.consultarCdats(
                documento,
                nombres,
                primerApellido,
                segundoApellido,
                codigoCdat
        );

        String descripcion = "CONSULTAR CDATS: documento=" + filtro(documento)
                + "; nombres=" + filtro(nombres)
                + "; primer apellido=" + filtro(primerApellido)
                + "; segundo apellido=" + filtro(segundoApellido)
                + "; número CDAT=" + filtro(codigoCdat)
                + "; resultados=" + resultado.size() + ".";

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "CDAT",
                "CONSULTAR CDATS",
                descripcion,
                request
        );

        return resultado;
    }

    @GetMapping("/{idCuentaCdat}/extracto")
    public List<Map<String, Object>> consultarExtracto(
            @PathVariable long idCuentaCdat,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaInicial,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaFinal,
            HttpServletRequest request
    ) {

        validarAcceso();

        List<Map<String, Object>> resultado = service.consultarExtracto(
                idCuentaCdat,
                fechaInicial,
                fechaFinal
        );

        String descripcion = "CONSULTAR EXTRACTO CDAT: número=" + service.codigoCdat(idCuentaCdat)
                + "; fecha inicial=" + fechaInicial
                + "; fecha final=" + fechaFinal
                + "; movimientos=" + resultado.size() + ".";

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "CDAT",
                "CONSULTAR EXTRACTO CDAT",
                descripcion,
                request
        );

        return resultado;
    }

    @GetMapping("/pdf/{idCuentaCdat}")
    public org.springframework.http.ResponseEntity<byte[]> generarPdf(
            @PathVariable long idCuentaCdat,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicial,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFinal,
            HttpServletRequest request) {
        validarAcceso();
        var resultado = pdfService.generar(idCuentaCdat, fechaInicial, fechaFinal);
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "CDAT",
                "GENERAR EXTRACTO CDAT PDF", resultado.descripcion(), request);
        return org.springframework.http.ResponseEntity.ok()
                .contentType(org.springframework.http.MediaType.APPLICATION_PDF)
                .header("Content-Disposition", "attachment; filename=extracto-cdat.pdf")
                .header("Cache-Control", "no-store")
                .body(resultado.pdf());
    }

    private String filtro(String valor) {
        return valor == null || valor.isBlank() ? "TODOS" : valor.trim();
    }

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