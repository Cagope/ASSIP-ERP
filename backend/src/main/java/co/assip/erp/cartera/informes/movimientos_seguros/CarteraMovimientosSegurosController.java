package co.assip.erp.cartera.informes.movimientos_seguros;

import co.assip.erp.cartera.informes.movimientos_seguros.dto.CarteraMovimientosSegurosResponseDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@Slf4j
@RequestMapping("/cartera/informes/movimientos-seguros")
public class CarteraMovimientosSegurosController {

    private final CarteraMovimientosSegurosRepository repository;
    private final CarteraMovimientosSegurosService service;
    private final UsuarioSesionService sesion;
    private final AccessValidator accessValidator;
    private final LogEventoService auditoria;

    private static final String PERMISO_CONSOLIDADO = "CARTERA_INFORMES_GENERALES_CONSOLIDADO_VIEW";

    private Usuario usuarioActual() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(sesion.idUsuario());
        return usuario;
    }

    private void validar() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(sesion.idUsuario());
        accessValidator.validarAcceso(usuario, "CARTERA_INFORMES_GENERALES_VIEW");
    }

    @GetMapping("/agencias")
    public List<Map<String, Object>> agencias() {
        validar();
        boolean consolidado = accessValidator.tienePermiso(usuarioActual(), PERMISO_CONSOLIDADO);
        boolean accesoTotal = sesion.tieneAccesoTotal();
        List<Integer> autorizadas = sesion.agencias();
        return repository.agencias().stream()
                .filter(a -> "00".equals(a.get("codigo_agencia"))
                        ? consolidado : accesoTotal || autorizadas.contains(a.get("id_agencia")))
                .toList();
    }

    @GetMapping("/filtros")
    public Map<String,List<Map<String,Object>>> filtros() {
        validar();
        return repository.filtros();
    }

    @GetMapping
    public CarteraMovimientosSegurosResponseDTO consultar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam Integer idAgencia,
            @RequestParam(defaultValue="") String tipo,
            @RequestParam(defaultValue="") String estado,
            @RequestParam(defaultValue="") String seguro,
            @RequestParam(defaultValue="") String clasificacion,
            @RequestParam(defaultValue="") String linea,
            @RequestParam(defaultValue="") String garantia,
            @RequestParam(defaultValue="") String zona,
            @RequestParam(defaultValue="") String subzona,
            @RequestParam(defaultValue="") String municipio,
            HttpServletRequest request) {
        validar();
        var agencia = repository.agencias().stream().filter(a -> idAgencia.equals(a.get("id_agencia")))
            .findFirst().orElseThrow(() -> new IllegalArgumentException("Seleccione una agencia autorizada."));
        boolean consolidado = "00".equals(agencia.get("codigo_agencia"));
        if (consolidado) accessValidator.validarAcceso(usuarioActual(), PERMISO_CONSOLIDADO);
        else sesion.validarAgencia(idAgencia);
        var resultado = service.consultar(desde, hasta, idAgencia, consolidado, tipo, estado, seguro, clasificacion, linea, garantia, zona, subzona, municipio);
        var filtros = repository.filtros();
        auditoria.registrarEvento(sesion.idUsuario(), "CARTERA", "CONSULTAR MOVIMIENTOS DE SEGUROS",
            "Agencia=" + agencia.get("codigo_agencia") + " - " + agencia.get("nombre_agencia")
            + " | Desde=" + desde + " | Hasta=" + hasta + " | Movimientos=" + resultado.detalle().size()
            + " | Estado=" + (estado.isBlank()?"TODOS":"A".equals(estado)?"VIGENTE":"ANULADO")
            + " | Tipo=" + (tipo.isBlank()?"TODOS":tipo)
            + " | Seguro=" + nombre(filtros.get("tipos"),seguro)
            + " | Clasificación=" + nombre(filtros.get("clasificaciones"),clasificacion)
            + " | Línea=" + nombre(filtros.get("lineas"),linea)
            + " | Garantía=" + (garantia.isBlank()?"TODAS":"P".equals(garantia)?"PERSONAL":"R".equals(garantia)?"REAL":garantia)
            + " | Zona=" + nombre(filtros.get("zonas"),zona)
            + " | Subzona=" + nombre(filtros.get("subzonas").stream().filter(o -> zona.equals(o.get("zona"))).toList(),subzona)
            + " | Municipio=" + nombre(filtros.get("municipios"),municipio), request);
        return resultado;
    }
    private String nombre(List<Map<String,Object>> opciones, String codigo) {
        if (codigo.isBlank()) return "TODOS";
        return opciones.stream().filter(o -> codigo.equals(String.valueOf(o.get("codigo"))))
            .map(o -> String.valueOf(o.get("descripcion"))).findFirst().orElse("SIN CLASIFICAR");
    }
}
