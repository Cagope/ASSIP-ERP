package co.assip.erp.depositos.informes.extracto_cuenta;

import co.assip.erp.depositos.informes.extracto_cuenta.dto.*;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/depositos/informes/extracto_cuenta")
@RequiredArgsConstructor
public class ExtractoCuentaController {

    private static final String PERMISO_VIEW =
            "DEPOSITOS_INFORMES_VIEW";

    private final ExtractoCuentaService service;
    private final ExtractoCuentaPdfService pdfService;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final JdbcTemplate jdbc;

    @GetMapping("/buscar-cuentas")
    public List<ExtractoCuentaBusquedaDTO> buscarCuentas(
            @RequestParam(required = false) String documento,
            @RequestParam(required = false) String nombres,
            @RequestParam(required = false) String primerApellido,
            @RequestParam(required = false) String segundoApellido,
            @RequestParam(required = false) String codigoCuenta
    ) {

        validarAcceso();

        return service.buscarCuentas(
                documento,
                nombres,
                primerApellido,
                segundoApellido,
                codigoCuenta
        );
    }

    @PostMapping
    public ExtractoCuentaResponseDTO consultar(
            @RequestBody ExtractoCuentaRequestDTO request,
            HttpServletRequest httpRequest
    ) {

        validarAcceso();

        ExtractoCuentaResponseDTO resultado = service.consultar(request);
        registrarConsulta("CONSULTAR EXTRACTO CUENTA INFORME", request, resultado, httpRequest);
        return resultado;
    }

    @PostMapping("/pdf")
    public ResponseEntity<byte[]> pdf(
            @RequestBody ExtractoCuentaRequestDTO request,
            HttpServletRequest httpRequest
    ) {

        validarAcceso();

        return generarPdfAutorizado(request, httpRequest, "GENERAR PDF EXTRACTO CUENTA INFORME");
    }

    @PostMapping("/pdf-consulta")
    public ResponseEntity<byte[]> pdfConsulta(
            @RequestBody PdfConsultaRequest datos, HttpServletRequest httpRequest) {
        validarAcceso();
        if (!co.assip.erp.seguridad.sesion.SecurityUtils.perteneceA(datos.idAgencia())) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN, "Agencia no autorizada");
        }
        var ids = jdbc.queryForList("""
                SELECT id_cuenta_ahorro FROM depositos.cuentas_ahorro
                WHERE id_agencia = ? AND id_forma_ahorro = ? AND TRIM(codigo_cuenta) = ?
                """, Integer.class, datos.idAgencia(), datos.formaAhorro(), datos.codigoCuenta());
        if (ids.size() != 1) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "Cuenta no encontrada o ambigua");
        var request = new ExtractoCuentaRequestDTO();
        request.setIdCuentaAhorro(ids.get(0));
        request.setFechaInicial(datos.fechaInicial());
        request.setFechaFinal(datos.fechaFinal());
        return generarPdfAutorizado(request, httpRequest, "GENERAR EXTRACTO DEPOSITOS PDF");
    }

    public record PdfConsultaRequest(int idAgencia, int formaAhorro, String codigoCuenta,
                                     String fechaInicial, String fechaFinal) {}

    private ResponseEntity<byte[]> generarPdfAutorizado(ExtractoCuentaRequestDTO request,
            HttpServletRequest httpRequest, String accion) {
        try {
            if (java.time.LocalDate.parse(request.getFechaInicial()).isAfter(java.time.LocalDate.parse(request.getFechaFinal()))) throw new IllegalArgumentException();
        } catch (RuntimeException e) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "Rango de fechas inválido");
        }
        var agencias = jdbc.queryForList("SELECT id_agencia FROM depositos.cuentas_ahorro WHERE id_cuenta_ahorro = ?", Integer.class, request.getIdCuentaAhorro());
        if (agencias.size() != 1 || !co.assip.erp.seguridad.sesion.SecurityUtils.perteneceA(agencias.get(0))) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN, "Cuenta no autorizada");
        }
        var resultado = service.consultar(request);
        var respuesta = pdfService.generarPdfResponse(resultado, request.getFechaInicial(), request.getFechaFinal());
        registrarConsulta(accion, request, resultado, httpRequest);
        return respuesta;
    }

    private void registrarConsulta(
            String accion,
            ExtractoCuentaRequestDTO request,
            ExtractoCuentaResponseDTO resultado,
            HttpServletRequest httpRequest
    ) {
        ExtractoCuentaResumenDTO resumen = resultado.getResumen();

        // El código institucional se consulta en la base de datos, no se toma del frontend.
        String codigoAgencia = jdbc.queryForObject(
                """
                SELECT TRIM(CAST(a.codigo_agencia AS TEXT))
                FROM depositos.cuentas_ahorro c
                INNER JOIN general.datos_agencias a ON a.id_agencia = c.id_agencia
                WHERE c.id_cuenta_ahorro = ?
                """,
                String.class,
                request.getIdCuentaAhorro()
        );

        String descripcion = "Consultó el extracto de la cuenta de ahorro "
                + limpiar(resumen.getCodigoCuenta())
                + ", forma " + limpiar(resumen.getCodigoForma())
                + " - " + limpiar(resumen.getNombreForma())
                + ", agencia " + limpiar(codigoAgencia)
                + " - " + limpiar(resumen.getNombreAgencia())
                + ", titular con documento " + limpiar(resumen.getDocumento())
                + ", período " + request.getFechaInicial()
                + " a " + request.getFechaFinal()
                + "; movimientos devueltos: " + resultado.getMovimientos().size() + ".";

        if ("GENERAR EXTRACTO DEPOSITOS PDF".equals(accion)) {
            descripcion = "Cuenta=" + limpiar(resumen.getCodigoCuenta()) + " | Forma=" + limpiar(resumen.getCodigoForma()) + " | Agencia=" + limpiar(codigoAgencia) + " | Documento=" + limpiar(resumen.getDocumento()) + " | Titular=" + limpiar(resumen.getNombreCompleto()) + " | Fecha inicial=" + request.getFechaInicial() + " | Fecha final=" + request.getFechaFinal() + " | Movimientos=" + resultado.getMovimientos().size();
        } else if ("GENERAR PDF EXTRACTO CUENTA INFORME".equals(accion)) {
            descripcion = descripcion.replaceFirst(
                    "^Consultó el extracto", "Generó el PDF del extracto"
            );
        }

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "DEPOSITOS",
                accion,
                descripcion,
                httpRequest
        );
    }

    private String limpiar(String valor) {
        return valor == null ? "" : valor.trim();
    }

    private void validarAcceso() {

        Usuario usuarioActual = new Usuario();
        usuarioActual.setIdUsuario(
                usuarioSesionService.idUsuario()
        );

        accessValidator.validarAcceso(
                usuarioActual,
                PERMISO_VIEW
        );
    }
}