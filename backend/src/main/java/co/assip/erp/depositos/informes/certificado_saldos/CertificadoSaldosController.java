package co.assip.erp.depositos.informes.certificado_saldos;
import co.assip.erp.depositos.informes.certificado_saldos.dto.*;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/depositos/informes/certificado-saldos")
@RequiredArgsConstructor
public class CertificadoSaldosController {
    private final CertificadoSaldosService service;
    private final CertificadoSaldosPdfService pdf;
    private final UsuarioSesionService sesion;
    private final AccessValidator acceso;
    private final LogEventoService log;
    private void validar(){ Usuario u=new Usuario(); u.setIdUsuario(sesion.idUsuario()); acceso.validarAcceso(u,"DEPOSITOS_CERTIFICADO_SALDOS"); }
    @GetMapping("/agencias") public List<CertificadoSaldosAgenciaDTO> agencias(){validar();return service.agencias();}
    @GetMapping("/emisoras") public List<CertificadoSaldosAgenciaDTO> emisoras(){validar();return service.emisoras();}
    @GetMapping("/periodos") public List<LocalDate> periodos(@RequestParam Integer agencia){validar();return service.periodos(agencia);}
    @GetMapping("/asociados") public List<CertificadoSaldosAsociadoDTO> buscar(@RequestParam(defaultValue="") String documento,@RequestParam(defaultValue="") String nombres,@RequestParam(defaultValue="") String primero,@RequestParam(defaultValue="") String segundo){validar();return service.buscar(documento,nombres,primero,segundo);}
    @PostMapping public CertificadoSaldosResponseDTO consultar(@RequestBody CertificadoSaldosRequestDTO q,HttpServletRequest h){validar();var r=service.consultar(q);auditar("CONSULTAR CERTIFICADO DE SALDOS",r,q,h);return r;}
    @PostMapping("/pdf") public ResponseEntity<byte[]> generar(@RequestBody CertificadoSaldosRequestDTO q,HttpServletRequest h){validar();var r=service.consultar(q);byte[] bytes=pdf.generar(r);auditar("GENERAR CERTIFICADO DE SALDOS",r,q,h);return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename("Certificado_saldos_"+r.corte().toString().replace("-","")+"_"+r.expedicion().toString().replace("-","")+"_"+r.asociado().documento()+".pdf").build().toString()).body(bytes);}
    private void auditar(String accion, CertificadoSaldosResponseDTO r,
                         CertificadoSaldosRequestDTO q, HttpServletRequest h) {
        String agencias = r.agencias().stream()
                .map(this::descripcionAgencia)
                .collect(java.util.stream.Collectors.joining("; "));
        String alcance = Integer.valueOf(0).equals(q.agencia())
                ? "Alcance=TODAS | Agencias certificadas=" + agencias
                : "Agencia certificada=" + agencias;
        String descripcion = "Documento=" + r.asociado().documento()
                + " | Asociado=" + r.asociado().nombre()
                + " | Agencia emisora=" + descripcionAgencia(r.emisora())
                + " | " + alcance
                + " | Fecha de corte=" + r.corte()
                + " | Fecha de expedición=" + r.expedicion();
        log.registrarEvento(sesion.idUsuario(), "DEPOSITOS", accion, descripcion, h);
    }

    private String descripcionAgencia(CertificadoSaldosAgenciaDTO agencia) {
        return agencia.codigo().trim() + " - " + agencia.nombre().trim();
    }
}
