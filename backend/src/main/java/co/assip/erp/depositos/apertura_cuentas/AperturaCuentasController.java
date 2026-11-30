package co.assip.erp.depositos.apertura_cuentas;

import co.assip.erp.depositos.apertura_cuentas.dto.AperturaCuentaItemDTO;
import co.assip.erp.depositos.apertura_cuentas.dto.AperturaCuentasEntradaDTO;
import co.assip.erp.depositos.apertura_cuentas.dto.AperturaCuentasRespuestaDTO;

import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/hoja-vida/apertura-cuentas")
public class AperturaCuentasController {

    private static final String PERMISO_APERTURA =
            "HOJAVIDA_APERTURA_CUENTAS";

    private final AperturaCuentasService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final JdbcTemplate jdbcTemplate;
    private final LogEventoService logEventoService;

    /** Agencia principal real del usuario autenticado, no la primera del JWT. */
    @GetMapping("/agencia-principal")
    public Map<String, Integer> agenciaPrincipal() {
        validarAcceso();
        Integer idUsuario = usuarioSesionService.idUsuario();
        Integer idAgencia = jdbcTemplate.queryForObject(
                "SELECT id_agencia_principal FROM seguridad.usuarios WHERE id_usuario = ?",
                Integer.class,
                idUsuario
        );
        if (idAgencia != null && !usuarioSesionService.perteneceA(idAgencia)) {
            throw new SecurityException("La agencia principal no está autorizada para el usuario.");
        }
        return java.util.Collections.singletonMap("idAgenciaPrincipal", idAgencia);
    }

    // ============================================================
    // 🔹 0. VALIDAR (usado por botón "Gestionar")
    // ============================================================
    @GetMapping("/validar/{idPersona}/{idAgencia}")
    public AperturaCuentasRespuestaDTO validar(
            @PathVariable Integer idPersona,
            @PathVariable Integer idAgencia
    ) {
        validarAcceso();
        usuarioSesionService.validarAgencia(idAgencia);

        return service.validarApertura(
                idPersona,
                idAgencia
        );
    }

    // ============================================================
    // 🔹 1. LISTAR FORMAS DISPONIBLES
    //    NO valida, solo retorna formas para el formulario
    // ============================================================
    @GetMapping("/formas/{idPersona}")
    public List<AperturaCuentaItemDTO> listarFormas(
            @PathVariable Integer idPersona,
            @RequestParam Integer idAgencia
    ) {
        validarAcceso();
        usuarioSesionService.validarAgencia(idAgencia);

        return service.listarFormas(idPersona, idAgencia);
    }

    // ============================================================
    // 🔹 2. CREAR LAS DOS CUENTAS
    // ============================================================
    @PostMapping
    public AperturaCuentasRespuestaDTO crear(
            @RequestBody AperturaCuentasEntradaDTO dto,
            HttpServletRequest request
    ) {
        validarAcceso();
        AperturaCuentasRespuestaDTO resultado = service.crear(dto);
        if (resultado.isOk()) {
            Map<String, Object> datos = jdbcTemplate.queryForMap("""
                    SELECT
                        TRIM(dp.documento) AS documento,
                        TRIM(CONCAT_WS(' ', dp.nombres, dp.primer_apellido,
                                NULLIF(TRIM(dp.segundo_apellido), ''))) AS asociado,
                        TRIM(da.codigo_agencia) AS codigo_agencia,
                        TRIM(da.nombre_agencia) AS nombre_agencia,
                        TRIM(fa.nombre_forma) AS nombre_forma_ahorro
                    FROM hoja_vida.datos_personales dp
                    JOIN general.datos_agencias da
                      ON da.id_agencia = ?
                    JOIN depositos.formas_ahorro fa
                      ON fa.id_forma_ahorro = ?
                     AND fa.id_agencia = da.id_agencia
                    WHERE dp.id_datos_personal = ?
                    """,
                    dto.getIdAgenciaUsuario(),
                    dto.getIdFormaAhorro(),
                    dto.getIdDatosPersonal()
            );

            String descripcion = "APERTURA DE CUENTAS | Asociado: " + datos.get("asociado")
                    + " | Documento: " + datos.get("documento")
                    + " | Agencia: " + datos.get("codigo_agencia")
                    + " - " + datos.get("nombre_agencia")
                    + " | Aportes Sociales: " + resultado.getCodigoCuentaAportes()
                    + " | " + datos.get("nombre_forma_ahorro")
                    + ": " + resultado.getCodigoCuenta() + ".";

            logEventoService.registrarEvento(
                    usuarioSesionService.idUsuario(),
                    "DEPOSITOS",
                    "APERTURA DE CUENTAS",
                    descripcion,
                    request
            );
        }
        return resultado;
    }

    // ============================================================
    // 🔐 SEGURIDAD
    // ============================================================
    private void validarAcceso() {

        Integer idUsuario =
                usuarioSesionService.idUsuario();

        Usuario usuarioActual =
                new Usuario();

        usuarioActual.setIdUsuario(idUsuario);

        accessValidator.validarAcceso(
                usuarioActual,
                PERMISO_APERTURA
        );
    }
}