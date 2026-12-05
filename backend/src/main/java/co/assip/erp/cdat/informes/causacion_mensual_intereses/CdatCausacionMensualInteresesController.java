package co.assip.erp.cdat.informes.causacion_mensual_intereses;

import co.assip.erp.cdat.informes.causacion_mensual_intereses.dto.*;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import java.util.*;
import java.math.BigDecimal;

@RestController
@RequestMapping("/cdat/informes/causacion-mensual-intereses")
@RequiredArgsConstructor
public class CdatCausacionMensualInteresesController {
    private final CdatCausacionMensualInteresesService service;
    private final CdatCausacionMensualInteresesPdfService pdf;
    private final UsuarioSesionService sesion;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private void validar() {
        Usuario u=new Usuario(); u.setIdUsuario(sesion.idUsuario());
        accessValidator.validarAcceso(u,"CDAT_INFORMES_VIEW");
    }
    @GetMapping("/agencias")
    public List<Map<String,Object>> agencias() { validar(); return service.agencias(); }
    @GetMapping("/periodos")
    public List<Map<String,Object>> periodos(@RequestParam(required=false) Integer idAgencia) { validar(); return service.periodos(idAgencia); }
    @PostMapping("/consultar")
    public CdatCausacionMensualInteresesResponseDTO consultar(@RequestBody CdatCausacionMensualInteresesRequestDTO r,HttpServletRequest http) {
        validar(); var resultado=service.consultar(r);
        registrar(resultado,"CONSULTAR CAUSACION MENSUAL INTERESES CDAT",http); return resultado;
    }
    @PostMapping("/pdf")
    public ResponseEntity<byte[]> pdf(@RequestBody CdatCausacionMensualInteresesRequestDTO r,HttpServletRequest http) {
        validar(); var resultado=service.consultar(r); byte[] bytes=pdf.generar(resultado);
        registrar(resultado,"GENERAR PDF CAUSACION MENSUAL INTERESES CDAT",http);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).header("Content-Disposition","attachment; filename=causacion_mensual_intereses_cdat.pdf").body(bytes);
    }
    @PostMapping("/auditoria-excel")
    public ResponseEntity<Void> auditarExcel(
            @RequestBody CdatCausacionMensualInteresesRequestDTO solicitud,
            HttpServletRequest http) {
        validar();
        var resultado = service.consultar(solicitud);
        registrar(resultado, "EXPORTAR EXCEL CAUSACION MENSUAL INTERESES CDAT", http);
        return ResponseEntity.noContent().build();
    }

    private void registrar(CdatCausacionMensualInteresesResponseDTO r,String accion,HttpServletRequest http) {
        var s=r.solicitud();
        String agencia=s.idAgencia()==null?"TODAS AUTORIZADAS":service.agencias().stream().filter(a->s.idAgencia().equals(((Number)a.get("id_agencia")).intValue())).map(a->a.get("codigo_agencia").toString()).findFirst().orElse("AUTORIZADA");
        String d="Agencia="+agencia+" | Periodo="+s.anio()+"-"+String.format("%02d",s.mes())+" | CDAT="+r.detalle().size();
        String[] campos = {"saldo_base", "valor_interes", "valor_retencion", "valor_neto"};
        String[] nombres = {"Capital base", "Intereses causados", "Retención", "Intereses netos"};
        for (int i = 0; i < campos.length; i++) {
            String campo = campos[i];
            BigDecimal total = r.detalle().stream()
                    .map(x -> x.get(campo) == null ? BigDecimal.ZERO : new BigDecimal(x.get(campo).toString()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            d += " | " + nombres[i] + "=" + total;
        }
        String pendientes = r.cobertura().stream()
                .filter(a -> !Boolean.TRUE.equals(a.get("generado")))
                .map(a -> a.get("codigo_agencia").toString())
                .collect(java.util.stream.Collectors.joining(", "));
        d += " | Agencias pendientes=" + (pendientes.isEmpty() ? "NINGUNA" : pendientes);
        logEventoService.registrarEvento(sesion.idUsuario(),"CDAT",accion,d,http);
    }
}
