package co.assip.erp.cdat.informes.fechas_cdat;

import co.assip.erp.cdat.informes.fechas_cdat.dto.FechasCdatRequestDTO;
import co.assip.erp.cdat.informes.fechas_cdat.dto.FechasCdatResponseDTO;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/cdat/informes/fechas")
@RequiredArgsConstructor
public class FechasCdatController {

    private static final String PERMISO =
            "CDAT_INFORMES_VIEW";

    private final FechasCdatService service;
    private final org.springframework.jdbc.core.JdbcTemplate jdbc;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    @PostMapping("/consultar")
    public FechasCdatResponseDTO consultar(
            @RequestBody FechasCdatRequestDTO request,
            HttpServletRequest httpRequest
    ) {

        validarAcceso();

        FechasCdatResponseDTO respuesta = service.consultar(request);

        String descripcion = "CONSULTAR FECHAS CDAT: tipo informe="
                + valor(request.getTipoInforme())
                + "; agencia=" + codigoAgencia(request)
                + "; fecha inicial=" + request.getFechaInicial()
                + "; fecha final=" + request.getFechaFinal()
                + "; CDAT=" + (respuesta.getResumen() != null
                        ? respuesta.getResumen().getCantidad() : 0)
                + "; valor total=" + (respuesta.getResumen() != null
                        ? respuesta.getResumen().getValorTotal() : 0)
                + "; tasa promedio=" + (respuesta.getResumen() != null
                        ? respuesta.getResumen().getPromedioTasa() : 0)
                + "; plazo promedio=" + (respuesta.getResumen() != null
                        ? respuesta.getResumen().getPromedioPlazo() : 0)
                + "; resultados=" + (respuesta.getResultados() != null
                        ? respuesta.getResultados().size() : 0) + ".";

        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "CDAT",
                "CONSULTAR FECHAS CDAT",
                descripcion,
                httpRequest
        );

        return respuesta;
    }

    @GetMapping("/agencias")
    public java.util.List<java.util.Map<String, Object>> agencias() {
        validarAcceso();
        var ids = co.assip.erp.seguridad.sesion.SecurityUtils.getAgencias();
        if (ids.isEmpty()) return java.util.List.of();
        return jdbc.queryForList("SELECT id_agencia, codigo_agencia, nombre_agencia FROM general.datos_agencias WHERE id_agencia IN ("
                + String.join(",", java.util.Collections.nCopies(ids.size(), "?")) + ") ORDER BY codigo_agencia", ids.toArray());
    }

    @PostMapping("/auditoria/{tipo}")
    public org.springframework.http.ResponseEntity<Void> auditar(
            @PathVariable String tipo, @RequestBody FechasCdatRequestDTO request,
            HttpServletRequest httpRequest) {
        validarAcceso();
        if (!java.util.List.of("excel", "impresion").contains(tipo)) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST);
        }
        var respuesta = service.consultar(request);
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "CDAT",
                tipo.equals("excel") ? "EXPORTAR EXCEL FECHAS CDAT" : "SOLICITAR IMPRESION FECHAS CDAT",
                "Tipo=" + request.getTipoInforme() + "; Agencia=" + codigoAgencia(request)
                + "; Desde=" + request.getFechaInicial() + "; Hasta=" + request.getFechaFinal()
                + "; CDAT=" + respuesta.getResumen().getCantidad(), httpRequest);
        return org.springframework.http.ResponseEntity.noContent().build();
    }

    private String codigoAgencia(FechasCdatRequestDTO request) {
        if (request.getIdAgencia() == null) return "TODAS AUTORIZADAS";
        return jdbc.queryForObject("SELECT codigo_agencia FROM general.datos_agencias WHERE id_agencia = ?", String.class, request.getIdAgencia());
    }

    private String valor(String texto) {
        return texto == null || texto.isBlank() ? "TODOS" : texto.trim();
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