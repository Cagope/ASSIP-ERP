package co.assip.erp.cartera.informes.obligaciones_codeudor;

import co.assip.erp.cartera.informes.obligaciones_codeudor.dto.CarteraObligacionesCodeudorResponseDTO;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@Slf4j
@RequestMapping("/cartera/informes/obligaciones-codeudor")
public class CarteraObligacionesCodeudorController {

    private final CarteraObligacionesCodeudorRepository repository;
    private final CarteraObligacionesCodeudorService service;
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
    public CarteraObligacionesCodeudorResponseDTO consultar(
            @RequestParam Integer idAgencia,
            @RequestParam(defaultValue = "A") String estado,
            @RequestParam(defaultValue = "") String clasificacion,
            @RequestParam(defaultValue = "") String linea,
            @RequestParam(defaultValue = "") String garantia,
            @RequestParam(defaultValue = "") String zona,
            @RequestParam(defaultValue = "") String subzona,
            @RequestParam(defaultValue = "") String municipio,
            @RequestParam(defaultValue = "") String documento,
            @RequestParam(defaultValue = "") String propias,
            @RequestParam(defaultValue = "0") Integer cantidad,
            HttpServletRequest request) {
        validar();
        var agencia = repository.agencias().stream()
                .filter(a -> idAgencia.equals(a.get("id_agencia")))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Seleccione una agencia autorizada."));
        boolean consolidado = "00".equals(agencia.get("codigo_agencia"));
        if (consolidado) {
            accessValidator.validarAcceso(usuarioActual(), PERMISO_CONSOLIDADO);
        } else {
            sesion.validarAgencia(idAgencia);
        }
        var resultado = service.consultar(idAgencia, consolidado, sesion.agencias(),
                sesion.tieneAccesoTotal() || consolidado, estado, clasificacion, linea,
                garantia, zona, subzona, municipio, documento, propias, cantidad);
        var filtros = repository.filtros();
        auditoria.registrarEvento(sesion.idUsuario(), "CARTERA", "CONSULTAR OBLIGACIONES COMO CODEUDOR",
                "Agencia=" + agencia.get("codigo_agencia") + " - " + agencia.get("nombre_agencia")
                + " | Relaciones=" + resultado.detalle().size()
                + " | Estado=" + switch (estado) { case "A" -> "ACTIVO"; case "C" -> "CANCELADO"; case "K" -> "CASTIGADO"; default -> "TODOS"; }
                + " | Clasificación=" + nombre(filtros.get("clasificaciones"), clasificacion)
                + " | Línea=" + nombre(filtros.get("lineas"), linea)
                + " | Garantía=" + (garantia.isBlank() ? "TODAS" : "P".equals(garantia) ? "PERSONAL" : "REAL")
                + " | Zona=" + nombre(filtros.get("zonas"), zona)
                + " | Subzona=" + nombre(filtros.get("subzonas").stream().filter(o -> zona.equals(o.get("zona"))).toList(), subzona)
                + " | Municipio=" + nombre(filtros.get("municipios"), municipio)
                + " | Documento=" + (documento.isBlank() ? "TODOS" : documento)
                + " | Obligaciones propias=" + (propias.isBlank() ? "TODOS" : propias),
                request);
        return resultado;
    }

    private String nombre(List<Map<String, Object>> opciones, String codigo) {
        if (codigo.isBlank()) {
            return "TODOS";
        }
        return opciones.stream().filter(o -> codigo.equals(String.valueOf(o.get("codigo"))))
                .map(o -> String.valueOf(o.get("descripcion"))).findFirst().orElse("SIN CLASIFICAR");
    }
}
