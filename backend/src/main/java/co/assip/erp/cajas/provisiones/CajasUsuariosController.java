package co.assip.erp.cajas.provisiones;

import co.assip.erp.cajas.provisiones.dto.CajaDisponibleDTO;
import co.assip.erp.cajas.provisiones.dto.CajaUsuarioDTO;
import co.assip.erp.cajas.provisiones.dto.CajaUsuarioVincularDTO;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/cajas/vinculacion")
@RequiredArgsConstructor
public class CajasUsuariosController {

    private final CajasUsuariosService service;
    private final LogEventoService logEventoService;
    private final co.assip.erp.seguridad.sesion.UsuarioSesionService usuarioSesionService;

    // =========================================================
    // CAJAS DISPONIBLES
    // =========================================================

    /**
     * Lista las cajas disponibles para el usuario autenticado.
     *
     * Las agencias autorizadas se obtienen de la sesión.
     * No se recibe fecha: la jornada corresponde siempre
     * a la fecha del servidor.
     */
    @GetMapping("/disponibles")
    public ResponseEntity<List<CajaDisponibleDTO>> listarDisponibles(HttpServletRequest request) {
        List<CajaDisponibleDTO> resultado = service.listarDisponibles();
        registrar("CONSULTAR CAJAS PARA VINCULACION", "CONSULTAR CAJAS PARA VINCULACION: cajas="
                + resultado.size() + ".", request);
        return ResponseEntity.ok(resultado);
    }

    // =========================================================
    // CAJAS DISPONIBLES PARA CAMBIO
    // =========================================================

    /**
     * Lista las cajas que pueden utilizarse para corregir
     * la vinculación actual del usuario.
     */
    @GetMapping("/disponibles-cambio")
    public ResponseEntity<List<CajaDisponibleDTO>> listarDisponiblesCambio(HttpServletRequest request) {
        List<CajaDisponibleDTO> resultado = service.listarDisponiblesCambio();
        registrar("CONSULTAR CAJAS PARA CAMBIO", "CONSULTAR CAJAS PARA CAMBIO: cajas="
                + resultado.size() + ".", request);
        return ResponseEntity.ok(resultado);
    }

    // =========================================================
    // VINCULACIÓN ACTIVA DEL USUARIO
    // =========================================================

    /**
     * Consulta la caja activa del usuario autenticado.
     *
     * No tener una caja vinculada es un estado normal.
     * En ese caso se retorna 200 con cuerpo vacío.
     */
    @GetMapping("/activa")
    public ResponseEntity<CajaUsuarioDTO> obtenerActivaUsuario(HttpServletRequest request) {
        CajaUsuarioDTO resultado = service.obtenerActivaUsuarioSiExiste();
        registrar("CONSULTAR VINCULACION ACTIVA CAJA", "CONSULTAR VINCULACION ACTIVA CAJA: caja="
                + caja(resultado) + "; jornada="
                + (resultado == null ? "SIN JORNADA" : resultado.getFechaJornada()) + ".", request);
        return ResponseEntity.ok(resultado);
    }

    // =========================================================
    // CONSULTAR VINCULACIÓN DE UNA CAJA
    // =========================================================

    /**
     * Consulta quién está operando actualmente una caja.
     */
    @GetMapping("/caja/{idCaja}")
    public ResponseEntity<CajaUsuarioDTO> obtenerActivaPorCaja(
            @PathVariable Long idCaja, HttpServletRequest request) {
        CajaUsuarioDTO resultado = service.obtenerActivaPorCaja(idCaja);
        registrar("CONSULTAR OPERADOR CAJA", "CONSULTAR OPERADOR CAJA: caja="
                + caja(resultado) + "; operador="
                + (resultado == null ? "SIN VINCULACION" : valor(resultado.getNombreCompleto()))
                + "; jornada=" + (resultado == null ? "SIN JORNADA" : resultado.getFechaJornada())
                + ".", request);
        return ResponseEntity.ok(resultado);
    }

    // =========================================================
    // VINCULAR
    // =========================================================

    /**
     * Vincula el usuario autenticado a la caja seleccionada
     * para la jornada actual.
     *
     * El usuario, la fecha y la agencia no son recibidos
     * desde el frontend.
     */
    @PostMapping
    public ResponseEntity<CajaUsuarioDTO> vincular(
            @RequestBody CajaUsuarioVincularDTO dto, HttpServletRequest request) {
        CajaUsuarioDTO resultado = service.vincular(dto);
        registrar("VINCULAR CAJA", "VINCULAR CAJA: caja=" + caja(resultado)
                + "; usuario=" + valor(resultado.getNombreCompleto())
                + "; jornada=" + resultado.getFechaJornada()
                + "; estado=" + resultado.getEstado() + ".", request);
        return ResponseEntity.ok(resultado);
    }

    // =========================================================
    // CAMBIAR CAJA
    // =========================================================

    /**
     * Corrige la caja vinculada al usuario autenticado.
     *
     * El cambio solamente será permitido por el servicio
     * mientras la caja actual no tenga movimientos durante
     * la jornada.
     *
     * Se conserva la misma vinculación y la misma jornada.
     */
    @PutMapping("/cambiar")
    public ResponseEntity<CajaUsuarioDTO> cambiarCaja(
            @RequestBody CajaUsuarioVincularDTO dto, HttpServletRequest request) {
        CajaUsuarioDTO anterior = service.obtenerActivaUsuarioSiExiste();
        CajaUsuarioDTO resultado = service.cambiarCaja(dto);
        registrar("CAMBIAR CAJA", "CAMBIAR CAJA: caja anterior=" + caja(anterior)
                + "; caja nueva=" + caja(resultado)
                + "; usuario=" + valor(resultado.getNombreCompleto())
                + "; jornada=" + resultado.getFechaJornada() + ".", request);
        return ResponseEntity.ok(resultado);
    }
    private void registrar(String accion, String descripcion, HttpServletRequest request) {
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(),
                "CAJAS", accion, descripcion, request);
    }

    private String caja(CajaUsuarioDTO dato) {
        return dato == null ? "NINGUNA" : valor(dato.getCodigoCaja())
                + " - " + valor(dato.getDescripcionCaja());
    }

    private String valor(String texto) {
        return texto == null || texto.isBlank() ? "NO INFORMADO" : texto.trim();
    }
}