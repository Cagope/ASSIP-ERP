package co.assip.erp.cdat.informes.nuevos_vencer;

import co.assip.erp.cdat.informes.nuevos_vencer.dto.*;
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
@RequestMapping("/cdat/informes/nuevos-vencer")
@RequiredArgsConstructor
public class CdatNuevosVencerController {
    private final CdatNuevosVencerService service;
    private final CdatNuevosVencerPdfService pdf;
    private final UsuarioSesionService sesion;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private void validar() {
        Usuario u=new Usuario(); u.setIdUsuario(sesion.idUsuario());
        accessValidator.validarAcceso(u,"CDAT_INFORMES_VIEW");
    }
    @GetMapping("/agencias")
    public List<Map<String,Object>> agencias() { validar(); return service.agencias(); }
    @PostMapping("/consultar")
    public CdatNuevosVencerResponseDTO consultar(@RequestBody CdatNuevosVencerRequestDTO r,HttpServletRequest http) {
        validar(); var resultado=service.consultar(r);
        registrar(resultado,"CONSULTAR NUEVOS O A VENCER CDAT",http); return resultado;
    }
    @PostMapping("/pdf")
    public ResponseEntity<byte[]> pdf(@RequestBody CdatNuevosVencerRequestDTO r,HttpServletRequest http) {
        validar(); var resultado=service.consultar(r); byte[] bytes=pdf.generar(resultado);
        registrar(resultado,"GENERAR PDF NUEVOS O A VENCER CDAT",http);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).header("Content-Disposition","attachment; filename=nuevos_vencer_cdat.pdf").body(bytes);
    }
    @PostMapping("/auditar-excel")
    public ResponseEntity<Void> auditarExcel(
            @RequestBody CdatNuevosVencerRequestDTO r, HttpServletRequest http) {
        validar();
        registrar(service.consultar(r), "EXPORTAR EXCEL NUEVOS O A VENCER CDAT", http);
        return ResponseEntity.noContent().build();
    }

    private void registrar(CdatNuevosVencerResponseDTO r,String accion,HttpServletRequest http) {
        var s=r.solicitud();
        String agencia=s.idAgencia()==null?"TODAS AUTORIZADAS":service.agencias().stream().filter(a->s.idAgencia().equals(((Number)a.get("id_agencia")).intValue())).map(a->a.get("codigo_agencia").toString()).findFirst().orElse("AUTORIZADA");
        String d = "Agencia=" + agencia + " | Tipo=" + s.tipo() + " | Desde=" + s.desde()
                + " | Hasta=" + s.hasta() + " | Comparativo=" + s.comparar()
                + " | Incluir vencidos=" + s.incluirVencidos()
                + " | CDAT=" + r.detalle().size() + " | Valor=" + r.resumen().get("valor");
        logEventoService.registrarEvento(sesion.idUsuario(),"CDAT",accion,d,http);
    }
}
