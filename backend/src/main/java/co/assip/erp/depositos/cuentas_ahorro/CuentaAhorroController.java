package co.assip.erp.depositos.cuentas_ahorro;

import co.assip.erp.depositos.cuentas_ahorro.dto.*;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.usuarios.Usuario;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/depositos/cuentas-ahorro")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class CuentaAhorroController {

    private static final String PERMISO_VIEW = "DEPOSITOS_CUENTAS_VIEW";
    private static final String PERMISO_EDIT = "DEPOSITOS_CUENTAS_EDIT";

    private final CuentaAhorroService service;
    private final UsuarioSesionService usuarioSesionService;
    private final AccessValidator accessValidator;
    private final co.assip.erp.seguridad.auditoria.LogEventoService logEventoService;
    private final org.springframework.jdbc.core.JdbcTemplate auditoriaJdbc;

    // ============================================================
    // SEGURIDAD
    // ============================================================

    private void validarAcceso(String permiso) {

        Usuario usuarioActual = new Usuario();
        usuarioActual.setIdUsuario(usuarioSesionService.idUsuario());

        accessValidator.validarAcceso(usuarioActual, permiso);
    }

    // ============================================================
    /** Auditoría de la apertura efectiva del detalle desde Consulta de Cuentas. */
    @PostMapping(value = "/{id}/auditar-detalle", produces = "application/json")
    public java.util.Map<String, Boolean> auditarDetalle(
            @PathVariable Integer id,
            jakarta.servlet.http.HttpServletRequest request) {
        validarAcceso(PERMISO_VIEW);
        java.util.List<java.util.Map<String, Object>> filas = auditoriaJdbc.queryForList("""
                SELECT ca.codigo_cuenta AS cuenta,
                       fa.codigo_forma AS forma_codigo, fa.nombre_forma AS forma_nombre,
                       ag.codigo_agencia AS agencia_codigo, ag.nombre_agencia AS agencia_nombre,
                       dp.documento AS documento
                FROM depositos.cuentas_ahorro ca
                LEFT JOIN depositos.formas_ahorro fa ON fa.id_forma_ahorro = ca.id_forma_ahorro
                LEFT JOIN general.datos_agencias ag ON ag.id_agencia = ca.id_agencia
                LEFT JOIN hoja_vida.datos_personales dp ON dp.id_datos_personal = ca.id_datos_personal
                WHERE ca.id_cuenta_ahorro = ?
                """, id);
        if (filas.isEmpty()) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.NOT_FOUND, "Cuenta no encontrada");
        }
        java.util.Map<String, Object> f = filas.get(0);
        String descripcion = "Abrió el detalle de la cuenta de ahorro " + f.get("cuenta")
                + ", forma " + f.get("forma_codigo") + " - " + f.get("forma_nombre")
                + ", agencia " + f.get("agencia_codigo") + " - " + f.get("agencia_nombre")
                + ", titular con documento " + f.get("documento") + ".";
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "DEPOSITOS",
                "VER DETALLE CUENTA AHORRO", descripcion, request);
        return java.util.Map.of("registrado", true);
    }

    // 1. LISTAR CUENTAS SEGÚN LAS AGENCIAS DEL USUARIO
    // ============================================================

    // ============================================================
    // AUDITORÍA: SOLICITUD DE IMPRESIÓN DE EXTRACTO
    // ============================================================

    @PostMapping(
            value = "/auditar-impresion-extracto",
            consumes = "application/json",
            produces = "application/json"
    )
    public java.util.Map<String, Boolean> auditarImpresionExtracto(
            @RequestBody java.util.Map<String, Object> datos,
            jakarta.servlet.http.HttpServletRequest request
    ) {
        validarAcceso("DEPOSITOS_EXTRACTO_CUENTA_VIEW");

        try {
            Integer idAgencia = Integer.valueOf(String.valueOf(datos.get("idAgencia")));
            Integer idForma = Integer.valueOf(String.valueOf(datos.get("formaAhorro")));
            String codigoCuenta = String.valueOf(datos.get("codigoCuenta")).trim();
            java.time.LocalDate fechaInicial = java.time.LocalDate.parse(
                    String.valueOf(datos.get("fechaInicial")));
            java.time.LocalDate fechaFinal = java.time.LocalDate.parse(
                    String.valueOf(datos.get("fechaFinal")));

            if (codigoCuenta.isBlank() || fechaInicial.isAfter(fechaFinal)) {
                throw new IllegalArgumentException("Parámetros de impresión no válidos");
            }

            co.assip.erp.seguridad.sesion.SecurityUtils.validarAgencia(idAgencia);

            java.util.List<java.util.Map<String, Object>> filas = auditoriaJdbc.queryForList("""
                    SELECT TRIM(ca.codigo_cuenta) AS cuenta,
                           fa.codigo_forma AS forma_codigo,
                           fa.nombre_forma AS forma_nombre,
                           ag.codigo_agencia AS agencia_codigo,
                           ag.nombre_agencia AS agencia_nombre,
                           dp.documento AS documento
                    FROM depositos.cuentas_ahorro ca
                    LEFT JOIN depositos.formas_ahorro fa
                           ON fa.id_forma_ahorro = ca.id_forma_ahorro
                    LEFT JOIN general.datos_agencias ag
                           ON ag.id_agencia = ca.id_agencia
                    LEFT JOIN hoja_vida.datos_personales dp
                           ON dp.id_datos_personal = ca.id_datos_personal
                    WHERE TRIM(ca.codigo_cuenta) = ?
                      AND ca.id_agencia = ?
                      AND ca.id_forma_ahorro = ?
                    """, codigoCuenta, idAgencia, idForma);

            if (filas.size() != 1) {
                throw new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND,
                        "No se encontró una cuenta única para el extracto");
            }

            java.util.Map<String, Object> cuenta = filas.get(0);
            String descripcion = "Solicitó la impresión del extracto de la cuenta de ahorro "
                    + cuenta.get("cuenta")
                    + ", forma " + cuenta.get("forma_codigo") + " - " + cuenta.get("forma_nombre")
                    + ", agencia " + cuenta.get("agencia_codigo") + " - " + cuenta.get("agencia_nombre")
                    + ", titular con documento " + cuenta.get("documento")
                    + ", período " + fechaInicial + " a " + fechaFinal + ".";

            logEventoService.registrarEvento(
                    usuarioSesionService.idUsuario(),
                    "DEPOSITOS",
                    "SOLICITAR IMPRESION EXTRACTO",
                    descripcion,
                    request
            );

            return java.util.Map.of("registrado", true);
        } catch (NumberFormatException | java.time.format.DateTimeParseException ex) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST,
                    "Parámetros de impresión no válidos", ex);
        }
    }

    @GetMapping(value = "/listar", produces = "application/json")
    public List<CuentaAhorroDTO> listarCuentas() {

        validarAcceso(PERMISO_VIEW);

        return service.listarCuentas();
    }

    // ============================================================
    // 2. LISTAR POR AGENCIA ESPECÍFICA
    // ============================================================

    @GetMapping(value = "/agencia/{idAgencia}", produces = "application/json")
    public List<CuentaAhorroDTO> listarPorAgencia(
            @PathVariable Integer idAgencia
    ) {

        validarAcceso(PERMISO_VIEW);

        return service.listarPorAgencia(idAgencia);
    }

    // ============================================================
    // 3. DETALLE COMPLETO
    // ============================================================

    @GetMapping(value = "/{id}", produces = "application/json")
    public CuentaAhorroDetalleDTO obtenerPorId(
            @PathVariable Integer id
    ) {

        validarAcceso(PERMISO_VIEW);

        return service.obtenerPorId(id);
    }

    // ============================================================
    // 4. VALIDAR ANTES DE CREAR
    // ============================================================

    @PostMapping(
            value = "/validar",
            consumes = "application/json",
            produces = "application/json"
    )
    public CuentaAhorroGuardarRespuesta validar(
            @RequestBody CuentaAhorroGuardarDTO dto
    ) {

        validarAcceso(PERMISO_EDIT);

        return service.validarAntesDeGuardar(dto);
    }

    // ============================================================
    // 5. CREAR CUENTA
    // ============================================================

    @PostMapping(
            consumes = "application/json",
            produces = "application/json"
    )
    public CuentaAhorroGuardarRespuesta guardar(
            @RequestBody CuentaAhorroGuardarDTO dto
    ) {

        validarAcceso(PERMISO_EDIT);

        return service.guardar(dto);
    }

    // ============================================================
    // CUENTAS CONJUNTAS — LISTAR
    // ============================================================

    @GetMapping(value = "/{idCuenta}/cuentas-conjuntas", produces = "application/json")
    public List<CuentaConjuntaDTO> listarCuentasConjuntas(
            @PathVariable Integer idCuenta
    ) {

        validarAcceso(PERMISO_VIEW);

        return service.listarCuentasConjuntas(idCuenta);
    }

    // ============================================================
    // CUENTAS CONJUNTAS — AGREGAR
    // ============================================================

    @PostMapping(
            value = "/{idCuenta}/cuentas-conjuntas",
            consumes = "application/json",
            produces = "application/json"
    )
    public CuentaAhorroGuardarRespuesta agregarCuentaConjunta(
            @PathVariable Integer idCuenta,
            @RequestBody CuentaConjuntaDTO dto,
            jakarta.servlet.http.HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        java.util.Map<String, Object> cuentaAntes = datosCuentaParaAuditoria(idCuenta);

        CuentaAhorroGuardarRespuesta respuesta = service.agregarCuentaConjunta(idCuenta, dto);
        if (respuesta.isOk()) {
            registrarCambioCuenta("AGREGAR COTITULAR", cuentaAntes, request);
        }
        return respuesta;
    }

    // ============================================================
    // CUENTAS CONJUNTAS — ELIMINAR
    // ============================================================

    @DeleteMapping(
            value = "/{idCuenta}/cuentas-conjuntas/{idCuentaConjunta}",
            produces = "application/json"
    )
    public CuentaAhorroGuardarRespuesta eliminarCuentaConjunta(
            @PathVariable Integer idCuenta,
            @PathVariable Integer idCuentaConjunta,
            jakarta.servlet.http.HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        java.util.Map<String, Object> cuentaAntes = datosCuentaParaAuditoria(idCuenta);

        CuentaAhorroGuardarRespuesta respuesta = service.eliminarCuentaConjunta(idCuenta, idCuentaConjunta);
        if (respuesta.isOk()) {
            registrarCambioCuenta("ELIMINAR COTITULAR", cuentaAntes, request);
        }
        return respuesta;
    }

    // ============================================================
    // BENEFICIARIOS — LISTAR
    // ============================================================

    @GetMapping(value = "/{idCuenta}/beneficiarios", produces = "application/json")
    public List<BeneficiarioDTO> listarBeneficiarios(
            @PathVariable Integer idCuenta
    ) {

        validarAcceso(PERMISO_VIEW);

        return service.listarBeneficiarios(idCuenta);
    }

    // ============================================================
    // BENEFICIARIOS — AGREGAR
    // ============================================================

    @PostMapping(
            value = "/{idCuenta}/beneficiarios",
            consumes = "application/json",
            produces = "application/json"
    )
    public CuentaAhorroGuardarRespuesta agregarBeneficiario(
            @PathVariable Integer idCuenta,
            @RequestBody BeneficiarioDTO dto,
            jakarta.servlet.http.HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        java.util.Map<String, Object> cuentaAntes = datosCuentaParaAuditoria(idCuenta);

        CuentaAhorroGuardarRespuesta respuesta = service.agregarBeneficiario(idCuenta, dto);
        if (respuesta.isOk()) {
            registrarCambioCuenta("AGREGAR BENEFICIARIO", cuentaAntes, request);
        }
        return respuesta;
    }

    // ============================================================
    // BENEFICIARIOS — ACTUALIZAR
    // ============================================================

    @PutMapping(
            value = "/{idCuenta}/beneficiarios/{idBeneficiario}",
            consumes = "application/json",
            produces = "application/json"
    )
    public CuentaAhorroGuardarRespuesta actualizarBeneficiario(
            @PathVariable Integer idCuenta,
            @PathVariable Integer idBeneficiario,
            @RequestBody BeneficiarioDTO dto,
            jakarta.servlet.http.HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        java.util.Map<String, Object> cuentaAntes = datosCuentaParaAuditoria(idCuenta);

        CuentaAhorroGuardarRespuesta respuesta = service.actualizarBeneficiario(
                idCuenta,
                idBeneficiario,
                dto
        );
        if (respuesta.isOk()) {
            registrarCambioCuenta("MODIFICAR BENEFICIARIO", cuentaAntes, request);
        }
        return respuesta;
    }

    // ============================================================
    // BENEFICIARIOS — ELIMINAR
    // ============================================================

    @DeleteMapping(
            value = "/{idCuenta}/beneficiarios/{idBeneficiario}",
            produces = "application/json"
    )
    public CuentaAhorroGuardarRespuesta eliminarBeneficiario(
            @PathVariable Integer idCuenta,
            @PathVariable Integer idBeneficiario,
            jakarta.servlet.http.HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        java.util.Map<String, Object> cuentaAntes = datosCuentaParaAuditoria(idCuenta);

        CuentaAhorroGuardarRespuesta respuesta = service.eliminarBeneficiario(idCuenta, idBeneficiario);
        if (respuesta.isOk()) {
            registrarCambioCuenta("ELIMINAR BENEFICIARIO", cuentaAntes, request);
        }
        return respuesta;
    }

    // ============================================================
    // PODERES — LISTAR
    // ============================================================

    @GetMapping(value = "/{idCuenta}/poderes", produces = "application/json")
    public List<PoderDTO> listarPoderes(
            @PathVariable Integer idCuenta
    ) {

        validarAcceso(PERMISO_VIEW);

        return service.listarPoderes(idCuenta);
    }

    // ============================================================
    // PODERES — AGREGAR
    // ============================================================

    @PostMapping(
            value = "/{idCuenta}/poderes",
            consumes = "application/json",
            produces = "application/json"
    )
    public CuentaAhorroGuardarRespuesta agregarPoder(
            @PathVariable Integer idCuenta,
            @RequestBody PoderDTO dto,
            jakarta.servlet.http.HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        java.util.Map<String, Object> cuentaAntes = datosCuentaParaAuditoria(idCuenta);

        CuentaAhorroGuardarRespuesta respuesta = service.agregarPoder(idCuenta, dto);
        if (respuesta.isOk()) {
            registrarCambioCuenta("AGREGAR PODER", cuentaAntes, request);
        }
        return respuesta;
    }

    // ============================================================
    // PODERES — ACTUALIZAR
    // ============================================================

    @PutMapping(
            value = "/{idCuenta}/poderes/{idPoder}",
            consumes = "application/json",
            produces = "application/json"
    )
    public CuentaAhorroGuardarRespuesta actualizarPoder(
            @PathVariable Integer idCuenta,
            @PathVariable Integer idPoder,
            @RequestBody PoderDTO dto,
            jakarta.servlet.http.HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        java.util.Map<String, Object> cuentaAntes = datosCuentaParaAuditoria(idCuenta);

        CuentaAhorroGuardarRespuesta respuesta = service.actualizarPoder(
                idCuenta,
                idPoder,
                dto
        );
        if (respuesta.isOk()) {
            registrarCambioCuenta("MODIFICAR PODER", cuentaAntes, request);
        }
        return respuesta;
    }

    // ============================================================
    // PODERES — ELIMINAR
    // ============================================================

    @DeleteMapping(
            value = "/{idCuenta}/poderes/{idPoder}",
            produces = "application/json"
    )
    public CuentaAhorroGuardarRespuesta eliminarPoder(
            @PathVariable Integer idCuenta,
            @PathVariable Integer idPoder,
            jakarta.servlet.http.HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        java.util.Map<String, Object> cuentaAntes = datosCuentaParaAuditoria(idCuenta);

        CuentaAhorroGuardarRespuesta respuesta = service.eliminarPoder(idCuenta, idPoder);
        if (respuesta.isOk()) {
            registrarCambioCuenta("ELIMINAR PODER", cuentaAntes, request);
        }
        return respuesta;
    }

    // ============================================================
    // 6. ELIMINAR CUENTA
    // ============================================================

    @DeleteMapping(value = "/{idCuenta}", produces = "application/json")
    public CuentaAhorroGuardarRespuesta eliminar(
            @PathVariable Integer idCuenta,
            jakarta.servlet.http.HttpServletRequest request
    ) {

        validarAcceso(PERMISO_EDIT);

        java.util.Map<String, Object> cuentaAntes = datosCuentaParaAuditoria(idCuenta);

        CuentaAhorroGuardarRespuesta respuesta = service.eliminar(idCuenta);
        if (respuesta.isOk()) {
            registrarCambioCuenta("ELIMINAR CUENTA AHORRO", cuentaAntes, request);
        }
        return respuesta;
    }
    // Datos de negocio capturados antes de modificar o eliminar la cuenta.
    private java.util.Map<String, Object> datosCuentaParaAuditoria(Integer idCuenta) {
        java.util.List<java.util.Map<String, Object>> filas = auditoriaJdbc.queryForList("""
                SELECT TRIM(ca.codigo_cuenta) AS cuenta,
                       fa.codigo_forma AS forma_codigo,
                       fa.nombre_forma AS forma_nombre,
                       ag.codigo_agencia AS agencia_codigo,
                       ag.nombre_agencia AS agencia_nombre,
                       dp.documento AS documento
                FROM depositos.cuentas_ahorro ca
                LEFT JOIN depositos.formas_ahorro fa ON fa.id_forma_ahorro = ca.id_forma_ahorro
                LEFT JOIN general.datos_agencias ag ON ag.id_agencia = ca.id_agencia
                LEFT JOIN hoja_vida.datos_personales dp ON dp.id_datos_personal = ca.id_datos_personal
                WHERE ca.id_cuenta_ahorro = ?
                """, idCuenta);
        return filas.isEmpty() ? java.util.Map.of() : filas.get(0);
    }

    private void registrarCambioCuenta(String accion, java.util.Map<String, Object> cuenta,
            jakarta.servlet.http.HttpServletRequest request) {
        String descripcion = accion + " en cuenta de ahorro " + cuenta.get("cuenta")
                + ", forma " + cuenta.get("forma_codigo") + " - " + cuenta.get("forma_nombre")
                + ", agencia " + cuenta.get("agencia_codigo") + " - " + cuenta.get("agencia_nombre")
                + ", titular con documento " + cuenta.get("documento") + ".";
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "DEPOSITOS",
                accion, descripcion, request);
    }

}