package co.assip.erp.cartera.evaluacion.centralriesgos.resultados;

import co.assip.erp.cartera.evaluacion.centralriesgos.resultados.dto.CentralRiesgoResultadoDatoDTO;
import co.assip.erp.cartera.evaluacion.centralriesgos.resultados.dto.CentralRiesgoResultadoImportacionDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/cartera/centrales-riesgo/resultados")
public class CentralRiesgoResultadoController {

    private static final String PERMISO_VIEW =
            "CARTERA_EVALUACION_VIEW";

    private static final String PERMISO_EDIT =
            "CARTERA_EVALUACION_EDIT";

    // =========================================================
    // DEPENDENCIAS
    // =========================================================

    private final CentralRiesgoResultadoService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    // =========================================================
    // IMPORTAR RESULTADOS
    // =========================================================

    @PostMapping(
            value = "/importar",
            consumes = "multipart/form-data"
    )
    public CentralRiesgoResultadoImportacionDTO importar(
            @RequestParam Integer idCentralRiesgo,

            @RequestParam
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE
            )
            LocalDate fechaCorte,

            @RequestParam(
                    defaultValue = "false"
            )
            boolean reemplazar,

            @RequestPart("archivo")
            MultipartFile archivo,
            HttpServletRequest request
    ) {

        validarEdicion();

        CentralRiesgoResultadoImportacionDTO resultado = service.importar(
                idCentralRiesgo,
                fechaCorte,
                archivo,
                reemplazar
        );

        // Una solicitud de confirmación no representa una importación realizada.
        if (!Boolean.TRUE.equals(resultado.getRequiereConfirmacion())) {
            String accion = reemplazar
                    ? "REEMPLAZAR RESULTADOS CENTRAL DE RIESGOS"
                    : "IMPORTAR RESULTADOS CENTRAL DE RIESGOS";

            String descripcion = (reemplazar
                    ? "Reemplazó los resultados de la Central de Riesgos "
                    : "Importó los resultados de la Central de Riesgos ")
                    + resultado.getNombreCentral()
                    + ", correspondientes al corte " + resultado.getFechaCorte()
                    + ". Archivo: " + resultado.getNombreArchivo()
                    + ". Registros leídos: " + resultado.getCantidadRegistrosLeidos()
                    + "; importados: " + resultado.getCantidadRegistrosImportados()
                    + "; rechazados: " + resultado.getCantidadRegistrosRechazados()
                    + ". Importación No. " + resultado.getIdCentralArchivo() + ".";

            auditar(accion, descripcion, request);
        }

        return resultado;
    }

    // =========================================================
    // CONSULTAR CABECERA
    // =========================================================

    @GetMapping("/archivo/{idCentralArchivo}")
    public CentralRiesgoResultadoImportacionDTO buscarArchivoPorId(
            @PathVariable Integer idCentralArchivo,
            HttpServletRequest request
    ) {

        validarConsulta();

        CentralRiesgoResultadoImportacionDTO resultado = service.buscarArchivoPorId(
                idCentralArchivo
        );

        auditar(
                "CONSULTAR IMPORTACION CENTRAL DE RIESGOS",
                "Consultó la importación No. " + idCentralArchivo
                        + " de la Central de Riesgos " + resultado.getNombreCentral()
                        + ", correspondiente al corte " + resultado.getFechaCorte() + ".",
                request
        );

        return resultado;
    }

    // =========================================================
    // CONSULTAR DATOS IMPORTADOS
    // =========================================================

    @GetMapping("/archivo/{idCentralArchivo}/datos")
    public List<CentralRiesgoResultadoDatoDTO> listarDatos(
            @PathVariable Integer idCentralArchivo,
            HttpServletRequest request
    ) {

        validarConsulta();

        List<CentralRiesgoResultadoDatoDTO> datos = service.listarDatos(idCentralArchivo);
        CentralRiesgoResultadoImportacionDTO archivo = service.buscarArchivoPorId(idCentralArchivo);

        auditar(
                "CONSULTAR DATOS CENTRAL DE RIESGOS",
                "Consultó los datos de la importación No. " + idCentralArchivo
                        + " de la Central de Riesgos " + archivo.getNombreCentral()
                        + ", correspondiente al corte " + archivo.getFechaCorte()
                        + ". Registros consultados: " + datos.size() + ".",
                request
        );

        return datos;
    }

    // =========================================================
    // AUDITORÍA FUNCIONAL
    // =========================================================

    private void auditar(String accion, String descripcion, HttpServletRequest request) {
        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "CARTERA",
                accion,
                descripcion,
                request
        );
    }

    // =========================================================
    // SEGURIDAD
    // =========================================================

    private void validarConsulta() {

        accessValidator.validarAcceso(
                usuarioActual(),
                PERMISO_VIEW
        );
    }

    private void validarEdicion() {

        accessValidator.validarAcceso(
                usuarioActual(),
                PERMISO_EDIT
        );
    }

    private Usuario usuarioActual() {

        Usuario usuarioActual = new Usuario();

        usuarioActual.setIdUsuario(
                usuarioSesionService.idUsuario()
        );

        return usuarioActual;
    }
}