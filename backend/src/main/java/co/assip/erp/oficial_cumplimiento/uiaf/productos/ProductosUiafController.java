package co.assip.erp.oficial_cumplimiento.uiaf.productos;

import co.assip.erp.oficial_cumplimiento.uiaf.productos.dto.*;
import lombok.RequiredArgsConstructor;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/oficial-cumplimiento/uiaf/productos")
@RequiredArgsConstructor
public class ProductosUiafController {
    private final ProductosUiafService service;
    private final ProductosUiafExcelService excel;
    private final LogEventoService logEventoService;
    private final UsuarioSesionService usuarioSesionService;

    @PostMapping("/consultar")
    public List<ProductoUiafDTO> consultar(
            @Valid @RequestBody ProductosUiafRequestDTO solicitud,
            HttpServletRequest request) {
        List<ProductoUiafDTO> resultado = service.consultar(solicitud);
        registrar("CONSULTAR PRODUCTOS UIAF", solicitud,
                "Registros=" + resultado.size(), request);
        return resultado;
    }

    @PostMapping("/excel")
    public ResponseEntity<byte[]> excel(
            @Valid @RequestBody ProductosUiafRequestDTO solicitud,
            HttpServletRequest request) throws IOException {
        service.validar(solicitud, "UIAF_PRODUCTOS_EXPORT");
        List<ProductoUiafDTO> productos = service.consultar(solicitud);
        byte[] contenido = excel.productos(productos);
        String archivo = nombre(solicitud, "1");
        registrar("EXPORTAR PRODUCTOS UIAF ARCHIVO 1", solicitud,
                "Registros=" + productos.size() + " | Archivo=" + archivo, request);
        return archivo(contenido, archivo);
    }

    @PostMapping("/titulares/excel")
    public ResponseEntity<byte[]> titulares(
            @Valid @RequestBody ProductosUiafRequestDTO solicitud,
            HttpServletRequest request) throws IOException {
        service.validar(solicitud, "UIAF_PRODUCTOS_EXPORT");
        byte[] contenido = excel.titulares(service.titulares(solicitud));
        String archivo = nombre(solicitud, "2");
        registrar("EXPORTAR PRODUCTOS UIAF ARCHIVO 2", solicitud,
                "Archivo=" + archivo, request);
        return archivo(contenido, archivo);
    }

    private void registrar(String accion, ProductosUiafRequestDTO solicitud,
                          String detalle, HttpServletRequest request) {
        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "OFICIAL DE CUMPLIMIENTO",
                accion,
                "Informe=Productos UIAF | Periodo=" + solicitud.anio()
                        + "-" + String.format("%02d", solicitud.mes())
                        + " | " + detalle,
                request);
    }

    private String nombre(ProductosUiafRequestDTO solicitud, String archivo) {
        java.time.LocalDate fecha = java.time.LocalDate.of(solicitud.anio(), solicitud.mes(), 1);
        fecha = fecha.withDayOfMonth(fecha.lengthOfMonth());
        return "PRODUCTOS_UIAF_" + fecha.format(java.time.format.DateTimeFormatter.BASIC_ISO_DATE)
                + "_00_" + archivo + "_V4.xlsx";
    }

    private ResponseEntity<byte[]> archivo(byte[] datos,String nombre) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=\""+nombre+"\"")
                .body(datos);
    }
}
