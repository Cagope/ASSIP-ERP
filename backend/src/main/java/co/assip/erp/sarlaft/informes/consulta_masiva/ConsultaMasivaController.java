package co.assip.erp.sarlaft.informes.consulta_masiva;

import co.assip.erp.sarlaft.informes.consulta_masiva.dto.InformeConsultaMasivaDTO;
import co.assip.erp.sarlaft.informes.consulta_masiva.dto.InformeConsultaMasivaDTO.*;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/sarlaft/informes/consulta-masiva")
public class ConsultaMasivaController {
    private final ConsultaMasivaService service;
    private final UsuarioSesionService sesion;
    private final AccessValidator acceso;
    private final LogEventoService log;

    private void validar() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(sesion.idUsuario());
        acceso.validarAcceso(usuario, "SARLAFT_INFORMES_VIEW");
    }

    @GetMapping("/agencias")
    public List<Agencia> agencias() {
        validar();
        return service.agencias();
    }

    @PostMapping
    public InformeConsultaMasivaDTO consultar(@RequestBody Solicitud q, HttpServletRequest request) {
        validar();
        var r = service.consultar(q);
        String agencia = q.idAgencia() == 0 ? "TODAS AUTORIZADAS" : service.agencias().stream()
                .filter(a -> a.id().equals(q.idAgencia())).map(a -> a.codigo() + " - " + a.nombre())
                .findFirst().orElse("NO IDENTIFICADA");
        log.registrarEvento(sesion.idUsuario(), "SARLAFT", "CONSULTAR INFORME PARA CONSULTA MASIVA",
                "Agencia=" + agencia + " | Fecha referencia=" + r.fechaReferencia()
                + " | Días antigüedad=" + r.diasAntiguedad() + " | Registros=" + r.totalPersonas(), request);
        return r;
    }

    @PostMapping(value = "/excel", produces = "application/vnd.ms-excel")
    public ResponseEntity<byte[]> excel(@RequestBody Solicitud q) throws IOException {
        validar();
        var r = service.consultar(q);
        String codigo = q.idAgencia() == 0 ? "00" : service.agencias().stream()
                .filter(a -> a.id().equals(q.idAgencia())).map(Agencia::codigo)
                .findFirst().orElseThrow();
        String nombre = "SARLAFT_CONSULTA_MASIVA_"
                + r.fechaReferencia().format(DateTimeFormatter.BASIC_ISO_DATE) + "_" + codigo + ".xls";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nombre + "\"")
                .contentType(MediaType.parseMediaType("application/vnd.ms-excel"))
                .body(service.excel(r));
    }
}
