package co.assip.erp.tesoreria.analisis.dashboard;

import co.assip.erp.tesoreria.analisis.dashboard.dto.*;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.usuarios.Usuario;
import co.assip.erp.tesoreria.informes.disponibilidad.DisponibilidadRecursosService;
import co.assip.erp.tesoreria.informes.disponibilidad.dto.DisponibilidadRecursosRequestDTO;
import co.assip.erp.tesoreria.informes.disponibilidad.dto.DisponibilidadRecursosResponseDTO;
import co.assip.erp.tesoreria.informes.fondoliquidez.FondoLiquidezService;
import co.assip.erp.tesoreria.informes.fondoliquidez.dto.FondoLiquidezRequestDTO;
import co.assip.erp.tesoreria.informes.cheques_caja.ChequesCajaService;
import co.assip.erp.tesoreria.informes.cheques_caja.dto.ChequesCajaResumenDTO;
import co.assip.erp.tesoreria.informes.limites_efectivo.LimitesEfectivoService;
import co.assip.erp.tesoreria.informes.limites_efectivo.dto.LimitesEfectivoFiltrosDTO;
import co.assip.erp.tesoreria.informes.operaciones_pendientes.OperacionesPendientesInformeService;
import co.assip.erp.tesoreria.informes.operaciones_pendientes.dto.OperacionesPendientesFiltrosDTO;
import co.assip.erp.tesoreria.informes.operaciones_pendientes.dto.OperacionesPendientesResumenDTO;
import co.assip.erp.tesoreria.informes.sobrantes_faltantes.SobrantesFaltantesInformeService;
import co.assip.erp.tesoreria.informes.sobrantes_faltantes.dto.FiltrosDTO;
import co.assip.erp.tesoreria.informes.fondoliquidez.dto.FondoLiquidezResponseDTO;
import co.assip.erp.tesoreria.informes.concentracionbancaria.ConcentracionBancariaService;
import co.assip.erp.tesoreria.informes.concentracionbancaria.dto.ConcentracionBancariaRequestDTO;
import co.assip.erp.tesoreria.informes.concentracionbancaria.dto.ConcentracionBancariaResponseDTO;
import co.assip.erp.tesoreria.informes.saldospromedios.SaldosPromediosService;
import co.assip.erp.tesoreria.informes.saldospromedios.dto.SaldosPromediosRequestDTO;
import co.assip.erp.tesoreria.informes.saldospromedios.dto.SaldosPromediosResponseDTO;
import co.assip.erp.tesoreria.informes.operaciones_pendientes.dto.OperacionesPendientesInformeDTO;
import co.assip.erp.tesoreria.informes.cheques_caja.dto.ChequesCajaResponseDTO;
import co.assip.erp.tesoreria.informes.limites_efectivo.dto.LimitesEfectivoInformeDTO;
import co.assip.erp.tesoreria.informes.sobrantes_faltantes.dto.InformeDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class DashboardTesoreriaService {
    private final DashboardTesoreriaRepository repository;
    private final ConcentracionBancariaService concentracionService;
    private final SaldosPromediosService promediosService;
    private final AccessValidator accessValidator;
    private final DisponibilidadRecursosService disponibilidadService;
    private final FondoLiquidezService fondoService;
    private final ChequesCajaService chequesService;
    private final LimitesEfectivoService limitesService;
    private final OperacionesPendientesInformeService pendientesService;
    private final SobrantesFaltantesInformeService novedadesService;

    private List<Integer> autorizadas(Integer agencia) {
        List<Integer> ids = SecurityUtils.getAgencias().stream().distinct().toList();
        if (ids.isEmpty() || (agencia != null && !ids.contains(agencia))) {
            throw new SecurityException("AGENCIA_NO_PERMITIDA");
        }
        return agencia == null ? ids : List.of(agencia);
    }

    public List<Map<String, Object>> agencias() {
        return repository.agencias(autorizadas(null));
    }

    public DashboardTesoreriaResponseDTO consultar(DashboardTesoreriaRequestDTO request, Usuario usuario) {
        LocalDate hoy = LocalDate.now();
        LocalDate corte = request.getFechaCorte();
        if (corte == null || corte.isAfter(hoy)) {
            throw new IllegalArgumentException("Seleccione una fecha de corte válida.");
        }
        LocalDate inicio = corte.withDayOfMonth(1).minusMonths(12);
        LocalDate fin = corte.withDayOfMonth(1).minusDays(1);
        List<Integer> ids = autorizadas(request.getIdAgencia());
        var agencias = repository.agencias(ids);
        var cuentas = repository.cuentas(ids,corte);
        BigDecimal caja = total(cuentas,"CAJA");
        BigDecimal bancos = total(cuentas,"BANCOS");
        boolean incompleto = ids.stream().anyMatch(id -> cuentas.stream()
                .noneMatch(c -> id.equals(c.get("id_agencia"))))
                || cuentas.stream().anyMatch(c -> c.get("saldo") == null);
        String estado = incompleto ? "SIN_BASE" : cuentas.stream()
                .allMatch(c -> "CERRADO".equals(c.get("estado"))) ? "CERRADO" : "PROVISIONAL";
        var historico = repository.historico(ids, inicio, fin);
        return new DashboardTesoreriaResponseDTO(
                corte, hoy, estado, caja, bancos, caja.add(bancos).add(total(cuentas, "EQUIVALENTES"))
                        .add(total(cuentas, "RESTRINGIDO")).add(total(cuentas, "OTROS")),
                agencias, cuentas, repository.evolucion(ids, inicio, corte),
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                inicio, fin, historico, resumen(request, usuario, ids, hoy)
        );
    }

    /** Reutiliza servicios de informes sin invocar sus controladores ni sus logs. */
    private DashboardTesoreriaResumenDTO resumen(
            DashboardTesoreriaRequestDTO request, Usuario usuario,
            List<Integer> ids, LocalDate hoy) {
        LocalDate corte = request.getFechaCorte();
        LocalDate inicioNovedades = request.getFechaInicial() == null
                ? corte.withDayOfMonth(1) : request.getFechaInicial();
        if (inicioNovedades.isAfter(corte)) {
            throw new IllegalArgumentException("Fecha inicial posterior al corte.");
        }

        FondoLiquidezResponseDTO detalleFondo = null;
        ConcentracionBancariaResponseDTO concentracion = null;
        SaldosPromediosResponseDTO promedios = null;
        OperacionesPendientesInformeDTO detallePendientes = null;
        ChequesCajaResponseDTO detalleCheques = null;
        LimitesEfectivoInformeDTO detalleLimites = null;
        InformeDTO detalleNovedades = null;
        String avisoPromedios = null;
        BigDecimal disponible = null;
        String estadoDisponible = null;
        DisponibilidadRecursosResponseDTO detalleDisponibilidad = null;
        BigDecimal fondo = null;
        String estadoFondo = null;
        OperacionesPendientesResumenDTO pendientes = null;
        Long antiguos = null;
        ChequesCajaResumenDTO cheques = null;
        Map<String, Object> limites = null;
        BigDecimal sobrantes = null;
        BigDecimal faltantes = null;
        Long novedades = null;

        if (accessValidator.tienePermiso(usuario, "TESORERIA_INFORMES_DISPONIBILIDAD_VIEW")) {
            var filtros = new DisponibilidadRecursosRequestDTO();
            filtros.setIdAgencia(request.getIdAgencia());
            filtros.setFechaCorte(corte);
            filtros.setGrupo("11");
            filtros.setModalidad("RESUMIDO");
            var informe = disponibilidadService.consultar(filtros);
            // Conservar el detalle y comparativo de la misma consulta autorizada.
            detalleDisponibilidad = informe;
            estadoDisponible = informe.estado();
            disponible = "SIN_BASE".equals(estadoDisponible) ? null : informe.total();
        }

        if (accessValidator.tienePermiso(usuario, "TESORERIA_INFORMES_FONDO_LIQUIDEZ_VIEW")) {
            var filtros = new FondoLiquidezRequestDTO();
            filtros.setIdAgencia(request.getIdAgencia());
            filtros.setFechaCorte(corte);
            filtros.setModalidad("RESUMIDO");
            var informe = fondoService.consultar(filtros);
            detalleFondo = informe;
            fondo = "SIN_BASE".equals(informe.estado()) ? null : informe.total();
            estadoFondo = informe.estado();
        }

        if (accessValidator.tienePermiso(usuario, "TESORERIA_OPERACIONES_PENDIENTES_VIEW")) {
            var filtros = new OperacionesPendientesFiltrosDTO(
                    request.getIdAgencia(), "TODOS", "TODOS", "TODAS",
                    "TODOS", "TODOS", "TODOS", "TODOS");
            var informe = pendientesService.consultar(filtros, ids);
            detallePendientes = informe;
            pendientes = informe.resumen();
            antiguos = informe.filas().stream()
                    .filter(f -> f.diasAntiguedad() > 7).count();
        }

        if (accessValidator.tienePermiso(usuario, "TESORERIA_MOVIMIENTOS_FONDOS_VIEW")) {
            detalleCheques = chequesService.consultar(0, 0L, 0, "TODOS", ids);
            cheques = detalleCheques.resumen();
            var filtrosLimites = new LimitesEfectivoFiltrosDTO(
                    request.getIdAgencia(), "FECHA", hoy, "TODAS", "TODOS");
            detalleLimites = limitesService.consultar(filtrosLimites, ids);
            limites = detalleLimites.resumen();

            var filtrosNovedades = new FiltrosDTO(
                    request.getIdAgencia(), 0L, null, "TODOS", inicioNovedades, corte);
            var informe = novedadesService.consultar(filtrosNovedades, ids);
            detalleNovedades = informe;
            sobrantes = informe.sobrantes();
            faltantes = informe.faltantes();
            novedades = informe.cantidadSobrantes() + informe.cantidadFaltantes();
        }

        if (accessValidator.tienePermiso(usuario, "TESORERIA_INFORMES_CONCENTRACION_BANCARIA_VIEW")) {
            var filtros = new ConcentracionBancariaRequestDTO();
            filtros.setIdAgencia(request.getIdAgencia());
            filtros.setFechaCorte(corte);
            filtros.setModalidad("RESUMIDO");
            concentracion = concentracionService.consultar(filtros);
        }

        if (accessValidator.tienePermiso(usuario, "TESORERIA_INFORMES_SALDOS_PROMEDIOS_VIEW")) {
            try {
                promedios = promediosService.consultar(new SaldosPromediosRequestDTO(
                        request.getIdAgencia(), corte.withDayOfMonth(1), corte, "1110", "RESUMIDO"));
            } catch (org.springframework.web.server.ResponseStatusException ex) {
                if (ex.getStatusCode().value() != 422) {
                    throw ex;
                }
                avisoPromedios = ex.getReason();
            }
        }

        return new DashboardTesoreriaResumenDTO(
                disponible, estadoDisponible, fondo, estadoFondo,
                pendientes, antiguos, cheques, limites, hoy,
                inicioNovedades, corte, sobrantes, faltantes, novedades,
                detalleDisponibilidad, detalleFondo, concentracion, promedios,
                detallePendientes, detalleCheques, detalleLimites, detalleNovedades, avisoPromedios);
    }

    private BigDecimal total(List<Map<String,Object>> cuentas, String grupo) {
        return cuentas.stream().filter(c -> grupo.equals(c.get("grupo")))
                .map(c -> (BigDecimal)c.get("saldo")).filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO,BigDecimal::add);
    }

}
