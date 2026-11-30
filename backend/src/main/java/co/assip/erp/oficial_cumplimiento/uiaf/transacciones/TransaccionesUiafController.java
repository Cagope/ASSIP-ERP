package co.assip.erp.oficial_cumplimiento.uiaf.transacciones;

import co.assip.erp.oficial_cumplimiento.uiaf.transacciones.dto.TransaccionUiafDTO;
import co.assip.erp.oficial_cumplimiento.uiaf.transacciones.dto.TransaccionesUiafRequestDTO;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/oficial-cumplimiento/uiaf/transacciones")
@RequiredArgsConstructor
public class TransaccionesUiafController {
    private final TransaccionesUiafService service;
    private final TransaccionesUiafExcelService excel;
    private final LogEventoService logEventoService;
    private final UsuarioSesionService usuarioSesionService;

    @PostMapping("/consultar")
    public List<TransaccionUiafDTO> consultar(
            @Valid @RequestBody TransaccionesUiafRequestDTO solicitud,
            HttpServletRequest request) {
        List<TransaccionUiafDTO> resultados = service.consultar(solicitud);
        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "OFICIAL DE CUMPLIMIENTO",
                "CONSULTAR TRANSACCIONES UIAF",
                "Informe=Transacciones UIAF (diagnóstico) | Periodo=" + periodo(solicitud)
                        + " | Agencia=" + agencia(solicitud)
                        + " | Registros=" + resultados.size(),
                request);
        return resultados;
    }

    /** Exportación diagnóstica, NO archivo oficial UIAF. */
    @PostMapping("/excel-diagnostico")
    public ResponseEntity<byte[]> excelDiagnostico(
            @Valid @RequestBody TransaccionesUiafRequestDTO solicitud,
            HttpServletRequest request) throws IOException {
        service.validar(solicitud, "UIAF_TRANSACCIONES_EXPORT");
        byte[] contenido = excel.generarDiagnostico(service.consultar(solicitud));
        String nombre = "UIAF_TRANSACCIONES_DIAGNOSTICO_" + solicitud.anio()
                + String.format("%02d", solicitud.mes()) + ".xlsx";
        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "OFICIAL DE CUMPLIMIENTO",
                "EXPORTAR DIAGNOSTICO TRANSACCIONES UIAF",
                "Informe=Transacciones UIAF (diagnóstico, NO oficial) | Periodo=" + periodo(solicitud)
                        + " | Agencia=" + agencia(solicitud)
                        + " | Archivo=" + nombre,
                request);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nombre + "\"")
                .body(contenido);
    }

    private String periodo(TransaccionesUiafRequestDTO solicitud) {
        return solicitud.anio() + "-" + String.format("%02d", solicitud.mes());
    }

    private String agencia(TransaccionesUiafRequestDTO solicitud) {
        return solicitud.idAgencia() == null
                ? "TODAS AUTORIZADAS"
                : String.valueOf(solicitud.idAgencia());
    }

}
