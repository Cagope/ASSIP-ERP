
package co.assip.erp.contabilidad.informes.especiales.libro_diario_resumido;

import co.assip.erp.contabilidad.informes.especiales.libro_diario_resumido.dto.LibroDiarioResumidoFiltroDTO;
import co.assip.erp.contabilidad.informes.especiales.libro_diario_resumido.dto.LibroDiarioResumidoResponseDTO;

import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import co.assip.erp.seguridad.usuarios.UsuarioRepository;

import lombok.RequiredArgsConstructor;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import org.springframework.web.bind.annotation.PostMapping;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/**
 * Expone el informe especial Libro diario resumido.
 *
 * Verifica el permiso funcional y el acceso a la agencia
 * antes de ejecutar las consultas contables.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/contabilidad/informes/especiales/libro-diario-resumido")
public class LibroDiarioResumidoController {

    private static final String PERMISO_CONSULTAR =
            "CONTABILIDAD_INFORMES_ESPECIALES_VIEW";

    private final LibroDiarioResumidoService service;
    private final UsuarioSesionService usuarioSesionService;
    private final UsuarioRepository usuarioRepository;
    private final AccessValidator accessValidator;
    private final LibroDiarioResumidoRepository repository;
    private final LogEventoService logEventoService;

    /**
     * Consulta el libro diario resumido para una agencia y período.
     *
     * Permite agrupar por cuenta contable o tipo de comprobante.
     * Valida los permisos antes de consultar información financiera.
     */
    @GetMapping
    public LibroDiarioResumidoResponseDTO consultar(
            @RequestParam Integer idAgencia,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaInicial,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaFinal,

            @RequestParam String modalidad,
            HttpServletRequest request
    ) {

        validarAcceso(idAgencia);

        LibroDiarioResumidoFiltroDTO filtro =
                new LibroDiarioResumidoFiltroDTO(
                        idAgencia,
                        fechaInicial,
                        fechaFinal,
                        modalidad
                );

        var resultado = service.consultar(filtro);
        registrar(resultado, "CONSULTAR LIBRO DIARIO RESUMIDO", "", request);
        return resultado;
    }

    /**
     * Comprueba que el usuario esté activo y tenga el permiso requerido.
     * Restringe la consulta a las agencias autorizadas en su sesión.
     */
    private void validarAcceso(Integer idAgencia) {

        Integer idUsuario = usuarioSesionService.idUsuario();

        Usuario usuario = usuarioRepository.findById(idUsuario)
                .filter(u -> Boolean.TRUE.equals(u.getActivo()))
                .orElseThrow(() -> new SecurityException(
                        "El usuario autenticado no está activo."
                ));

        accessValidator.validarAcceso(
                usuario,
                PERMISO_CONSULTAR
        );

        if (idAgencia == 1) {
            accessValidator.validarAcceso(usuario, "CONTABILIDAD_BALANCE_DETALLADO_MENSUAL_CONSOLIDADO_VIEW");
        } else {
            usuarioSesionService.validarAgencia(idAgencia);
        }
    }
    @PostMapping("/auditoria-excel")
    public void auditoriaExcel(@RequestParam Integer idAgencia,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicial,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFinal,
            @RequestParam String modalidad, HttpServletRequest request) {
        validarAcceso(idAgencia);
        var resultado = service.consultar(new LibroDiarioResumidoFiltroDTO(
                idAgencia, fechaInicial, fechaFinal, modalidad));
        registrar(resultado, "EXPORTAR LIBRO DIARIO RESUMIDO", " | Formato=EXCEL", request);
    }

    private void registrar(LibroDiarioResumidoResponseDTO r, String accion,
                           String detalle, HttpServletRequest request) {
        var agencia = r.idAgencia() == 1
                ? new LibroDiarioResumidoRepository.Agencia("00", "CONSOLIDADO INSTITUCIONAL")
                : repository.agencia(r.idAgencia());
        String descripcion = "Agencia=" + agencia.codigo() + " - " + agencia.nombre()
                + " | Desde=" + r.fechaInicial() + " | Hasta=" + r.fechaFinal()
                + " | Modalidad=" + r.modalidad() + " | Registros=" + r.filas().size()
                + " | Dias=" + r.filas().stream().map(f -> f.fecha()).distinct().count()
                + " | Debitos=" + r.totalDebitos().toPlainString()
                + " | Creditos=" + r.totalCreditos().toPlainString()
                + " | Diferencia=" + r.diferencia().toPlainString();
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "CONTABILIDAD",
                accion, descripcion + detalle, request);
    }
}
