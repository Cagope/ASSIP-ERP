package co.assip.erp.tesoreria.informes.concentracionbancaria;

import co.assip.erp.tesoreria.informes.concentracionbancaria.dto.*;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.UsuarioRepository;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/tesoreria/informes/concentracion-bancaria")
@RequiredArgsConstructor
public class ConcentracionBancariaController {
    private static final String PERMISO_VIEW = "TESORERIA_INFORMES_CONCENTRACION_BANCARIA_VIEW";
    private final ConcentracionBancariaService service;
    private final UsuarioSesionService usuarioSesionService;
    private final UsuarioRepository usuarioRepository;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    @GetMapping("/agencias")
    public List<Map<String,Object>> agencias() {
        validarAcceso();
        return service.agencias();
    }

    @PostMapping("/consultar")
    public ConcentracionBancariaResponseDTO consultar(@RequestBody ConcentracionBancariaRequestDTO request,
                                                    HttpServletRequest httpRequest) {
        validarAcceso();
        var resultado = service.consultar(request);
        String agencias = resultado.agencias().stream()
                .map(a -> String.valueOf(a.get("codigo_agencia")))
                .collect(java.util.stream.Collectors.joining(", "));
        String descripcion = "Agencias=" + agencias + " | Corte=" + resultado.fechaCorte()
                + " | Grupo=" + resultado.grupo() + " | Modalidad=" + resultado.modalidad()
                + " | Estado=" + resultado.estado() + " | Registros=" + resultado.filas().size()
                + " | Total conocido=" + resultado.total();
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "TESORERIA",
                "CONSULTAR CONCENTRACIÓN BANCARIA", descripcion, httpRequest);
        return resultado;
    }

    private void validarAcceso() {
        var usuario = usuarioRepository.findById(usuarioSesionService.idUsuario())
                .filter(u -> Boolean.TRUE.equals(u.getActivo()))
                .orElseThrow(() -> new SecurityException("El usuario autenticado no está activo."));
        accessValidator.validarAcceso(usuario,PERMISO_VIEW);
    }

    @GetMapping("/auxiliar")
    public Map<String, Object> auxiliar(
            @RequestParam Integer idAgencia,
            @RequestParam Integer idCatalogoCuenta,
            @RequestParam @org.springframework.format.annotation.DateTimeFormat(
                    iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE)
                    java.time.LocalDate fechaCorte,
            HttpServletRequest httpRequest) {
        validarAcceso();
        var resultado = service.auxiliar(idAgencia, idCatalogoCuenta, fechaCorte);
        String descripcion = "Agencia=" + resultado.get("codigo_agencia")
                + " | Cuenta=" + resultado.get("codigo_cuenta")
                + " | Corte=" + fechaCorte
                + " | Saldo final=" + resultado.get("saldo_final")
                + " | Diferencia=" + resultado.get("diferencia");
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "TESORERIA",
                "CONSULTAR AUXILIAR CONCENTRACIÓN BANCARIA", descripcion, httpRequest);
        return resultado;
    }

    @PostMapping("/exportar/excel")
    public org.springframework.http.ResponseEntity<byte[]> exportarExcel(
            @RequestBody ConcentracionBancariaRequestDTO request,
            HttpServletRequest httpRequest) throws java.io.IOException {
        validarAcceso();
        var resultado = service.consultar(request);
        byte[] archivo = ConcentracionBancariaExcel.informe(resultado);
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "TESORERIA",
                "EXPORTAR CONCENTRACIÓN BANCARIA", "Formato=Excel | Corte=" + resultado.fechaCorte()
                + " | Agencias=" + resultado.agencias().stream().map(a -> String.valueOf(a.get("codigo_agencia"))).collect(java.util.stream.Collectors.joining(", "))
                + " | Grupo=" + resultado.grupo() + " | Modalidad=" + resultado.modalidad()
                + " | Total=" + resultado.total(), httpRequest);
        return excel(archivo, "concentracion_bancaria_" + resultado.modalidad() + "_" + resultado.fechaCorte());
    }

    @GetMapping("/auxiliar/exportar/excel")
    public org.springframework.http.ResponseEntity<byte[]> exportarAuxiliarExcel(
            @RequestParam Integer idAgencia,
            @RequestParam Integer idCatalogoCuenta,
            @RequestParam @org.springframework.format.annotation.DateTimeFormat(
                    iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE)
                    java.time.LocalDate fechaCorte,
            HttpServletRequest httpRequest) throws java.io.IOException {
        validarAcceso();
        var resultado = service.auxiliar(idAgencia, idCatalogoCuenta, fechaCorte);
        byte[] archivo = ConcentracionBancariaExcel.auxiliar(resultado);
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "TESORERIA",
                "EXPORTAR AUXILIAR CONCENTRACIÓN BANCARIA", "Formato=Excel | Agencia=" + resultado.get("codigo_agencia")
                + " | Cuenta=" + resultado.get("codigo_cuenta") + " | Corte=" + fechaCorte
                + " | Saldo final=" + resultado.get("saldo_final"), httpRequest);
        return excel(archivo, "auxiliar_concentracion_bancaria_" + fechaCorte);
    }

    @PostMapping("/auxiliares/exportar/excel")
    public org.springframework.http.ResponseEntity<byte[]> exportarAuxiliaresExcel(
            @RequestBody ConcentracionBancariaRequestDTO request,
            HttpServletRequest httpRequest) throws java.io.IOException {
        validarAcceso();
        var auxiliares = service.auxiliares(request);
        byte[] archivo = ConcentracionBancariaExcel.auxiliares(auxiliares);
        String agencias = auxiliares.stream()
                .map(a -> String.valueOf(a.get("codigo_agencia")))
                .distinct().collect(java.util.stream.Collectors.joining(", "));
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "TESORERIA",
                "EXPORTAR AUXILIARES CONCENTRACIÓN BANCARIA",
                "Formato=Excel | Corte=" + request.getFechaCorte()
                        + " | Agencias=" + agencias
                        + " | Grupo=" + "1110"
                        + " | Auxiliares=" + auxiliares.size(), httpRequest);
        return excel(archivo, "auxiliares_concentracion_bancaria_" + request.getFechaCorte());
    }

    private org.springframework.http.ResponseEntity<byte[]> excel(byte[] archivo, String nombre) {
        return org.springframework.http.ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=" + nombre + ".xlsx")
                .contentType(org.springframework.http.MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(archivo);
    }

}
