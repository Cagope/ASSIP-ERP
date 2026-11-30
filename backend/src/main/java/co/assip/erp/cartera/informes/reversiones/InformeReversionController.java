package co.assip.erp.cartera.informes.reversiones;

import co.assip.erp.cartera.informes.reversiones.dto.InformeReversionDTO;
import co.assip.erp.cartera.informes.reversiones.dto.InformeReversionFiltroDTO;
import co.assip.erp.cartera.informes.reversiones.dto.InformeReversionAsociadoDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.time.LocalDate;
import java.util.List;

/** Expone el informe de reversiones con autorización funcional independiente. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/cartera/informes/reversiones-pagos")
public class InformeReversionController {
    private static final String PERMISO = "CARTERA_INFORMES_ESPECIALES_VIEW";
    private final InformeReversionService service;
    private final LogEventoService logEventoService;
    private final HttpServletRequest httpRequest;
    private final UsuarioSesionService sesion;
    private final AccessValidator accessValidator;

    /** Sugiere asociados con reversiones aplicando el permiso del informe. */
    @GetMapping("/asociados")
    public List<InformeReversionAsociadoDTO> buscarAsociados(@RequestParam String texto) {
        validarPermiso();
        return service.buscarAsociados(texto);
    }

    /** Consulta reversiones según filtros y agencias autorizadas al usuario. */
    @GetMapping
    public List<InformeReversionDTO> consultar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicial,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFinal,
            @RequestParam(required = false) Integer idAgencia,
            @RequestParam(required = false) String asociado,
            @RequestParam(required = false) String pagare,
            @RequestParam(required = false) String funcionario) {
        validarPermiso();
        List<InformeReversionDTO> resultado = service.consultar(new InformeReversionFiltroDTO(
                fechaInicial, fechaFinal, idAgencia, asociado, pagare, funcionario));

        StringBuilder descripcion = new StringBuilder("Consultó el informe Reversiones de Pagos.")
                .append(" Fecha inicial: ").append(fechaInicial)
                .append("; Fecha final: ").append(fechaFinal).append(";");
        if (idAgencia != null) {
            descripcion.append(" Agencia: ").append(idAgencia).append(";");
        }
        // No registrar documentos, nombres ni otros datos personales de búsqueda.
        if (asociado != null && !asociado.isBlank()) {
            descripcion.append(" Filtro asociado: SÍ;");
        }
        if (pagare != null && !pagare.isBlank()) {
            descripcion.append(" Filtro pagaré: SÍ;");
        }
        if (funcionario != null && !funcionario.isBlank()) {
            descripcion.append(" Filtro funcionario: SÍ;");
        }
        logEventoService.registrarEvento(
                sesion.idUsuario(), "CARTERA", "CONSULTAR REVERSIONES DE PAGOS",
                descripcion.toString(), httpRequest);
        return resultado;
    }
    /** Comprueba el permiso funcional para ambas consultas del informe. */
    private void validarPermiso() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(sesion.idUsuario());
        accessValidator.validarAcceso(usuario, PERMISO);
    }
}

