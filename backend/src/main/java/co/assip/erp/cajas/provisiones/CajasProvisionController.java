package co.assip.erp.cajas.provisiones;

import co.assip.erp.cajas.provisiones.dto.CajaAperturaDTO;
import co.assip.erp.cajas.provisiones.dto.CajaDisponibleDTO;
import co.assip.erp.cajas.provisiones.dto.CajaEstadoDTO;
import co.assip.erp.cajas.provisiones.dto.CajaProvisionActivaDTO;
import co.assip.erp.cajas.provisiones.dto.CajasProvisionCerrarDTO;
import co.assip.erp.cajas.provisiones.dto.CajasProvisionListDTO;
import co.assip.erp.cajas.provisiones.dto.CajasProvisionSaveDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/cajas/provisiones")
@RequiredArgsConstructor
public class CajasProvisionController {

    private static final String PERMISO_VINCULAR_CAJA =
            "CAJAS_VINCULAR_CAJA";

    private final CajasProvisionService service;
    private final LogEventoService logEventoService;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;

    @GetMapping("/preparar-apertura")
    public CajaAperturaDTO prepararAperturaUsuario(HttpServletRequest request) {
        validarVincularCaja();
        CajaAperturaDTO resultado = service.prepararAperturaUsuario();
        registrar("PREPARAR APERTURA CAJA", "PREPARAR APERTURA CAJA: caja="
                + caja(resultado.getCodigoCaja(), resultado.getDescripcionCaja())
                + "; fecha jornada=" + resultado.getFechaJornada()
                + "; tipo=" + resultado.getTipoCaja()
                + "; estado=" + resultado.getEstado() + ".", request);
        return resultado;
    }

    @PostMapping("/abrir")
    public Long abrirCaja(@RequestBody CajasProvisionSaveDTO dto, HttpServletRequest request) {
        validarVincularCaja();
        CajaAperturaDTO anterior = service.prepararAperturaUsuario();
        Long resultado = service.abrirCaja(dto);
        registrar("ABRIR CAJA", "ABRIR CAJA: caja="
                + caja(anterior.getCodigoCaja(), anterior.getDescripcionCaja())
                + "; fecha jornada=" + anterior.getFechaJornada()
                + "; tipo=" + anterior.getTipoCaja()
                + "; efectivo inicial=" + dto.getEfectivoInicio()
                + "; cheques iniciales=" + dto.getChequesInicio()
                + "; valor inicial ventanilla=" + dto.getValorInicialVentanilla()
                + "; ya estaba abierta=" + Boolean.TRUE.equals(anterior.getTieneProvision()) + ".", request);
        return resultado;
    }

    @GetMapping("/activa-usuario")
    public CajaProvisionActivaDTO obtenerProvisionActivaUsuario(HttpServletRequest request) {
        CajaProvisionActivaDTO resultado = service.obtenerProvisionActivaUsuario();
        registrar("CONSULTAR PROVISION ACTIVA CAJA", "CONSULTAR PROVISION ACTIVA CAJA: caja="
                + (resultado == null ? "NINGUNA" : caja(resultado.getCodigoCaja(), resultado.getDescripcionCaja()))
                + "; fecha=" + (resultado == null ? "SIN JORNADA" : resultado.getFechaContable())
                + "; estado=" + (resultado == null ? "SIN PROVISION" : resultado.getEstado()) + ".", request);
        return resultado;
    }

    /*
     * Endpoints existentes de administración/mantenimiento.
     */

    @PostMapping
    public Long guardar(@RequestBody CajasProvisionSaveDTO dto, HttpServletRequest request) {
        boolean edicion = dto.getIdProvision() != null;
        Long resultado = service.guardar(dto);
        registrar(edicion ? "ACTUALIZAR PROVISION CAJA" : "CREAR PROVISION CAJA",
                (edicion ? "ACTUALIZAR" : "CREAR") + " PROVISION CAJA: fecha="
                + dto.getFechaContable() + "; efectivo inicial=" + dto.getEfectivoInicio()
                + "; cheques iniciales=" + dto.getChequesInicio()
                + "; valor inicial ventanilla=" + dto.getValorInicialVentanilla() + ".", request);
        return resultado;
    }

    @PostMapping("/cerrar")
    public void cerrar(@RequestBody CajasProvisionCerrarDTO dto, HttpServletRequest request) {
        service.cerrar(dto);
        registrar("CERRAR PROVISION CAJA", "CERRAR PROVISION CAJA: efectivo final="
                + dto.getEfectivoFin() + "; cheques finales=" + dto.getChequesFin()
                + "; observacion=" + valor(dto.getObservacion()) + ".", request);
    }

    @GetMapping("/abiertas")
    public List<CajasProvisionListDTO> listarCajasAbiertas(
            @RequestParam Integer idAgencia, @RequestParam String fecha, HttpServletRequest request) {
        List<CajasProvisionListDTO> resultado = service.listarCajasAbiertas(
                idAgencia, java.time.LocalDate.parse(fecha));
        registrar("CONSULTAR CAJAS ABIERTAS", "CONSULTAR CAJAS ABIERTAS: fecha="
                + fecha + "; cajas=" + resultado.size() + ".", request);
        return resultado;
    }

    @GetMapping("/disponibles")
    public List<CajaDisponibleDTO> listarCajasDisponibles(
            @RequestParam Integer idAgencia, HttpServletRequest request) {
        List<CajaDisponibleDTO> resultado = service.listarCajasDisponibles(idAgencia);
        registrar("CONSULTAR CAJAS DISPONIBLES", "CONSULTAR CAJAS DISPONIBLES: cajas="
                + resultado.size() + ".", request);
        return resultado;
    }

    @GetMapping("/estado-cajas")
    public List<CajaEstadoDTO> listarEstadoCajas(
            @RequestParam Integer idAgencia, @RequestParam String fechaContable,
            HttpServletRequest request) {
        validarVincularCaja();
        List<CajaEstadoDTO> resultado = service.listarEstadoCajas(
                idAgencia, java.time.LocalDate.parse(fechaContable));
        registrar("CONSULTAR ESTADO CAJAS", "CONSULTAR ESTADO CAJAS: fecha="
                + fechaContable + "; cajas=" + resultado.size() + ".", request);
        return resultado;
    }

    private void registrar(String accion, String descripcion, HttpServletRequest request) {
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(),
                "CAJAS", accion, descripcion, request);
    }

    private String caja(String codigo, String descripcion) {
        return valor(codigo) + " - " + valor(descripcion);
    }

    private String valor(String texto) {
        return texto == null || texto.isBlank() ? "NO INFORMADO" : texto.trim();
    }

    private void validarVincularCaja() {

        accessValidator.validarAcceso(
                usuarioActual(),
                PERMISO_VINCULAR_CAJA
        );
    }

    private Usuario usuarioActual() {

        Usuario usuarioActual =
                new Usuario();

        usuarioActual.setIdUsuario(
                usuarioSesionService.idUsuario()
        );

        return usuarioActual;
    }
}