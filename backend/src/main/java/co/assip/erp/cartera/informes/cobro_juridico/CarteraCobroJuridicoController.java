package co.assip.erp.cartera.informes.cobro_juridico;

import co.assip.erp.cartera.informes.cobro_juridico.dto.CarteraCobroJuridicoResponseDTO;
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
@RequestMapping("/cartera/informes/cobro-juridico")
public class CarteraCobroJuridicoController {

    private final CarteraCobroJuridicoRepository repository;
    private final CarteraCobroJuridicoService service;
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

    @GetMapping("/cortes")
    public List<Map<String, Object>> cortes() {
        validar();
        return repository.cortes();
    }

    @GetMapping("/filtros")
    public Map<String,List<Map<String,Object>>> filtros() {
        validar();
        return repository.filtros();
    }

    @GetMapping
    public CarteraCobroJuridicoResponseDTO consultar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate corte,
            @RequestParam Integer idAgencia,
            @RequestParam String modalidad,
            @RequestParam(defaultValue="") String clasificacion,
            @RequestParam(defaultValue="") String linea,
            @RequestParam(defaultValue="") String garantia,
            @RequestParam(defaultValue="") String zona,
            @RequestParam(defaultValue="") String subzona,
            @RequestParam(defaultValue="") String municipio,
            @RequestParam(defaultValue="") String estado,
            @RequestParam(defaultValue="") String juridico,
            @RequestParam(defaultValue="") String edad,
            @RequestParam(defaultValue="") String documento,
            HttpServletRequest request) {

        long inicio = System.nanoTime();
        log.info("Cartera Cobro Jurídico: inicio consulta, agencia={}, corte={}", idAgencia, corte);
        validar();
        var agencia = repository.agencias().stream()
                .filter(a -> idAgencia.equals(a.get("id_agencia")))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Seleccione una agencia autorizada."));
        boolean consolidado = "00".equals(agencia.get("codigo_agencia"));
        if (consolidado) {
            accessValidator.validarAcceso(usuarioActual(), PERMISO_CONSOLIDADO);
        } else {
            sesion.validarAgencia(idAgencia);
        }
        log.info("Cartera Cobro Jurídico: autorizacion y agencia={} ms", transcurrido(inicio));

        long inicioDatos = System.nanoTime();
        var resultado = service.consultar(modalidad, corte, idAgencia, consolidado, clasificacion, linea, garantia, zona, subzona, municipio, estado, juridico, edad, documento);
        log.info("Cartera Cobro Jurídico: servicio={} ms, creditos={}",
                transcurrido(inicioDatos), resultado.detalle().size());

        long inicioAuditoria = System.nanoTime();
        auditoria.registrarEvento(sesion.idUsuario(), "CARTERA", ("ACTUAL".equals(modalidad) ? "CONSULTAR COBRO JURIDICO ACTUAL" : "CONSULTAR COBRO JURIDICO POR CORTE"),
                "Agencia=" + agencia.get("codigo_agencia") + " - " + agencia.get("nombre_agencia")
                        + " | Modalidad=" + modalidad + " | Fecha=" + resultado.fecha() + " | Créditos=" + resultado.detalle().size() + " | Estado=" + (estado.isBlank()?"TODOS":estado) + " | Estado jurídico=" + (juridico.isBlank()?"TODOS":juridico) + " | Edad=" + (edad.isBlank()?"TODAS":edad) + " | Documento=" + (documento.isBlank()?"TODOS":documento) + " | Clasificación=" + (clasificacion.isBlank()?"TODAS":clasificacion) + " | Línea=" + (linea.isBlank()?"TODAS":linea) + " | Tipo garantía=" + (garantia.isBlank()?"TODOS":garantia) + " | Zona=" + (zona.isBlank()?"TODAS":zona) + " | Subzona=" + (subzona.isBlank()?"TODAS":subzona) + " | Municipio=" + (municipio.isBlank()?"TODOS":municipio), request);
        log.info("Cartera Cobro Jurídico: auditoria={} ms, total controller={} ms",
                transcurrido(inicioAuditoria), transcurrido(inicio));
        return resultado;
    }

    private long transcurrido(long inicio) {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - inicio);
    }
}
