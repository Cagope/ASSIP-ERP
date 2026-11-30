package co.assip.erp.cartera.analisis.garantiascobertura;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;


import co.assip.erp.cartera.analisis.garantiascobertura.dto.*;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/cartera/analisis/garantias-cobertura")
@RequiredArgsConstructor
public class GarantiasCoberturaController {

 private static final String PERMISO_VIEW = "CARTERA_ANALISIS_VIEW";
    private final LogEventoService logEventoService;
    private final HttpServletRequest httpRequest;


 private final GarantiasCoberturaService service;
 private final UsuarioSesionService usuarioSesionService;
 private final AccessValidator accessValidator;

 // =========================================================
 // CONTROL
 // =========================================================

 @GetMapping("/control")
 public Map<String, Object> control() {

  validarAcceso();

  return Map.of(
          "proceso", "Garantías y Cobertura",
          "estado", "OK",
          "soloLectura", true
  );
 }

 // =========================================================
 // CORTES
 // =========================================================

 @GetMapping("/cortes")
 public List<LocalDate> cortes() {

  validarAcceso();

  return service.listarCortes();
 }

 // =========================================================
 // RESUMEN
 // =========================================================

 @GetMapping("/resumen")
 public GarantiasCoberturaResumenDTO resumen(
         @RequestParam
         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
         LocalDate fechaCorte
 ) {

  validarAcceso();

  return auditar("Consultó el informe Garantías y Cobertura.", service.obtenerResumen(fechaCorte));
 }

 // =========================================================
 // BIENES
 // =========================================================

 @GetMapping("/bienes")
 public List<GarantiasCoberturaBienDTO> bienes(
         @RequestParam
         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
         LocalDate fechaCorte
 ) {

  validarAcceso();

  return service.listarBienes(fechaCorte);
 }

 @GetMapping("/bienes/insuficientes")
 public List<GarantiasCoberturaBienDTO> bienesInsuficientes(
         @RequestParam
         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
         LocalDate fechaCorte
 ) {

  validarAcceso();

  return service.listarBienesInsuficientes(fechaCorte);
 }

 // =========================================================
 // CRÉDITOS
 // =========================================================

 @GetMapping("/creditos")
 public List<GarantiasCoberturaCreditoDTO> creditos(
         @RequestParam
         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
         LocalDate fechaCorte
 ) {

  validarAcceso();

  return service.listarCreditos(fechaCorte);
 }

 @GetMapping("/creditos/insuficientes")
 public List<GarantiasCoberturaCreditoDTO> creditosInsuficientes(
         @RequestParam
         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
         LocalDate fechaCorte
 ) {

  validarAcceso();

  return service.listarCreditosInsuficientes(fechaCorte);
 }

 // =========================================================
 // DETALLE
 // =========================================================

 @GetMapping("/detalle")
 public List<GarantiasCoberturaDetalleDTO> detalle(
         @RequestParam
         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
         LocalDate fechaCorte
 ) {

  validarAcceso();

  return service.listarDetalle(fechaCorte);
 }

 @GetMapping("/detalle/bien/{idBien}")
 public List<GarantiasCoberturaDetalleDTO> detalleBien(
         @RequestParam
         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
         LocalDate fechaCorte,

         @PathVariable
         Long idBien
 ) {

  validarAcceso();

  return auditar("Consultó el detalle de un bien en Garantías y Cobertura.", service.listarDetallePorBien(
          fechaCorte,
          idBien
  ));
 }

 @GetMapping("/detalle/credito/{idCarteraCredito}")
 public List<GarantiasCoberturaDetalleDTO> detalleCredito(
         @RequestParam
         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
         LocalDate fechaCorte,

         @PathVariable
         Long idCarteraCredito
 ) {

  validarAcceso();

  return auditar("Consultó el detalle de un crédito en Garantías y Cobertura.", service.listarDetallePorCredito(
          fechaCorte,
          idCarteraCredito
  ));
 }

 // =========================================================
 // SEGURIDAD
 // =========================================================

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

    // Auditoría funcional: solo registra consultas completadas correctamente.
    // La operación original se evalúa antes de llamar a este método.
    private <T> T auditar(String descripcion, T resultado) {
        StringBuilder detalle = new StringBuilder(descripcion);
        String[] filtros = {
                "fechaCorte", "fechaDesde", "fechaHasta", "cosechaDesde", "cosechaHasta",
                "hastaCorte", "cosecha", "idAgencia", "idLineaCredito", "indicador",
                "fechaInicial", "fechaFinal", "periodoDesde", "periodoHasta"
        };
        for (String filtro : filtros) {
            String valor = httpRequest.getParameter(filtro);
            if (valor != null && !valor.isBlank()) {
                detalle.append(" ").append("fechaCorte".equals(filtro) ? "Fecha de corte" : filtro).append(": ")
                        .append(valor.length() > 50 ? valor.substring(0, 50) : valor).append(";");
            }
        }
        String ruta = httpRequest.getRequestURI();
        if (ruta.contains("/persona/") || ruta.contains("/credito/")
                || ruta.contains("/bien/") || ruta.matches(".*/creditos/\\d+")) {
            detalle.append(" Recurso consultado: ").append(ruta).append(".");
        }
        logEventoService.registrarEvento(
                usuarioSesionService.idUsuario(),
                "CARTERA",
                "CONSULTAR GARANTIAS Y COBERTURA",
                detalle.toString(),
                httpRequest
        );
        return resultado;
    }
}