package co.assip.erp.depositos.informes.entradas_salidas;

import co.assip.erp.depositos.informes.entradas_salidas.dto.EntradasSalidasRequestDTO;
import co.assip.erp.depositos.informes.entradas_salidas.dto.EntradasSalidasResponseDTO;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/depositos/informes/entradas-salidas")
@RequiredArgsConstructor
public class EntradasSalidasController {

    private static final String PERMISO_VIEW =
            "DEPOSITOS_INFORMES_VIEW";

    private final EntradasSalidasService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;
    private final JdbcTemplate jdbcTemplate;

    @PostMapping
    public EntradasSalidasResponseDTO consultar(
            @RequestBody EntradasSalidasRequestDTO request,
            HttpServletRequest httpRequest
    ) {

        validarAcceso();

        EntradasSalidasResponseDTO resultado = service.consultar(request);
        registrarConsulta("CONSULTAR ENTRADAS Y SALIDAS", request, resultado, httpRequest);

        return resultado;
    }

    @PostMapping("/resumen-forma")
    public EntradasSalidasResponseDTO resumenPorForma(
            @RequestBody EntradasSalidasRequestDTO request,
            HttpServletRequest httpRequest
    ) {

        validarAcceso();

        EntradasSalidasResponseDTO resultado = service.resumenPorForma(request);
        registrarConsulta("CONSULTAR RESUMEN ENTRADAS Y SALIDAS POR FORMA", request, resultado, httpRequest);

        return resultado;
    }

    @PostMapping("/detalle")
    public EntradasSalidasResponseDTO detalleMovimientos(
            @RequestBody EntradasSalidasRequestDTO request,
            HttpServletRequest httpRequest
    ) {

        validarAcceso();

        EntradasSalidasResponseDTO resultado = service.detalleMovimientos(request);
        registrarConsulta("CONSULTAR DETALLE ENTRADAS Y SALIDAS", request, resultado, httpRequest);

        return resultado;
    }

    // Solo auditoría funcional; la consulta y sus resultados permanecen intactos.
    private void registrarConsulta(
            String accion,
            EntradasSalidasRequestDTO request,
            EntradasSalidasResponseDTO resultado,
            HttpServletRequest httpRequest
    ) {
        String forma = request.getCodigoForma() == null
                || request.getCodigoForma().isBlank()
                ? "TODAS" : request.getCodigoForma().trim();

        String descripcion = accion
                + ": período=" + request.getFechaInicial()
                + " a " + request.getFechaFinal()
                + "; agencia=" + codigoAgencia(request.getIdAgencia())
                + "; forma de ahorro=" + forma
                + "; registros devueltos=" + (resultado.getItems() == null
                        ? 0 : resultado.getItems().size()) + ".";

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "DEPOSITOS",
                accion,
                descripcion,
                httpRequest
        );
    }

    private String codigoAgencia(Integer idAgencia) {
        if (idAgencia == null || idAgencia == 0) {
            return "TODAS";
        }

        return jdbcTemplate.query(
                """
                SELECT TRIM(CAST(codigo_agencia AS TEXT))
                FROM general.datos_agencias
                WHERE id_agencia = ?
                """,
                rs -> rs.next() ? rs.getString(1) : "NO ENCONTRADA",
                idAgencia
        );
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