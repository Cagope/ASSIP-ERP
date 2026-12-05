package co.assip.erp.nomina.informes.planta_personal;

import co.assip.erp.nomina.informes.planta_personal.dto.*;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.UsuarioRepository;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/nomina/informes/planta-personal")
@RequiredArgsConstructor
public class PlantaPersonalController {
    private final PlantaPersonalService service;
    private final UsuarioSesionService usuarioSesionService;
    private final UsuarioRepository usuarioRepository;
    private final AccessValidator accessValidator;
    private final LogEventoService logEventoService;

    @GetMapping("/filtros")
    public Map<String, Object> filtros() {
        validarAcceso();
        return service.filtros();
    }

    @GetMapping("/agencias")
    public List<Map<String, Object>> agencias() {
        validarAcceso();
        return service.agencias();
    }

    @GetMapping
    public PlantaPersonalInformeDTO consultar(@ModelAttribute PlantaPersonalFiltrosDTO filtros,
            HttpServletRequest http) {
        validarAcceso();
        var datos = service.consultar(filtros);
        auditar("CONSULTAR PLANTA DE PERSONAL", datos, filtros, http, "");
        return datos;
    }

    @GetMapping("/excel")
    public ResponseEntity<byte[]> exportar(@ModelAttribute PlantaPersonalFiltrosDTO filtros,
            HttpServletRequest http) throws IOException {
        validarAcceso();
        var datos = service.consultar(filtros);
        byte[] archivo = PlantaPersonalExportador.generar(datos);
        auditar("EXPORTAR PLANTA DE PERSONAL", datos, filtros, http, " | Formato=Excel");
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=planta_personal.xlsx")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(archivo);
    }

    private void validarAcceso() {
        var usuario = usuarioRepository.findById(usuarioSesionService.idUsuario())
                .filter(u -> Boolean.TRUE.equals(u.getActivo()))
                .orElseThrow(() -> new SecurityException("Usuario no activo."));
        accessValidator.validarAcceso(usuario, "NOMINA_INFORMES_VIEW");
    }

    private void auditar(String accion, PlantaPersonalInformeDTO datos,
            PlantaPersonalFiltrosDTO filtros, HttpServletRequest http, String adicional) {
        String agencias = datos.agencias().stream().map(a -> a.get("codigo_agencia").toString())
                .collect(Collectors.joining(", "));
        String descripcion = "Agencias=" + agencias + " | Estado=" + datos.estado()
                + " | Sección=" + filtro(filtros.idSeccion(), datos.filas().stream().map(PlantaPersonalFilaDTO::seccion).toList())
                + " | Cargo=" + filtro(filtros.idCargo(), datos.filas().stream().map(PlantaPersonalFilaDTO::cargo).toList())
                + " | Tipo contrato=" + filtro(filtros.idTipoContrato(), datos.filas().stream().map(PlantaPersonalFilaDTO::tipoContrato).toList())
                + " | Registros=" + datos.filas().size() + " | Empleados activos=" + datos.empleados()
                + " | Salarios activos=" + datos.totalSalarios() + adicional;
        logEventoService.registrarEvento(usuarioSesionService.idUsuario(), "NOMINA", accion, descripcion, http);
    }

    private String filtro(Integer id, List<String> nombres) {
        if (id == null || id == 0) return "TODOS";
        return nombres.stream().filter(java.util.Objects::nonNull).distinct().findFirst().orElse("Sin coincidencias");
    }
}
