
package co.assip.erp.contabilidad.analisis.dashboard_contable;

import co.assip.erp.contabilidad.analisis.dashboard_contable.dto.DashboardContableAgenciaDTO;
import co.assip.erp.contabilidad.analisis.dashboard_contable.dto.DashboardContableComposicionDTO;
import co.assip.erp.contabilidad.analisis.dashboard_contable.dto.DashboardContableControlDTO;
import co.assip.erp.contabilidad.analisis.dashboard_contable.dto.DashboardContableEvolucionDTO;
import co.assip.erp.contabilidad.analisis.dashboard_contable.dto.DashboardContableRequestDTO;
import co.assip.erp.contabilidad.analisis.dashboard_contable.dto.DashboardContableResponseDTO;
import co.assip.erp.contabilidad.analisis.dashboard_contable.dto.DashboardContableResumenDTO;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Servicio central de Dashboards Contables.
 *
 * Los seis dashboards comparten:
 * - Autorización de agencias.
 * - Selección de períodos.
 * - Saldos definitivos y provisionales.
 * - Consolidación por código contable.
 * - Indicadores financieros.
 *
 * No modifica información contable.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardContableService {

    private static final Set<String> TIPOS_PERMITIDOS = Set.of(
            "GERENCIAL",
            "BALANCE",
            "RESULTADOS",
            "EVOLUCION",
            "CONTROL",
            "AGENCIAS"
    );

    private static final Map<String, String> NOMBRES = Map.of(
            "GERENCIAL", "Gerencial Contable",
            "BALANCE", "Balance General",
            "RESULTADOS", "Estado de Resultados",
            "EVOLUCION", "Evolución Financiera",
            "CONTROL", "Control Contable",
            "AGENCIAS", "Análisis por Agencia"
    );

    private static final BigDecimal CIEN =
            BigDecimal.valueOf(100);

    private final DashboardContableRepository repository;

    private final UsuarioSesionService usuarioSesionService;

    // =========================================================
    // CONSULTA PRINCIPAL
    // =========================================================

    public DashboardContableResponseDTO consultar(
            DashboardContableRequestDTO request
    ) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Debe suministrar los filtros del dashboard."
            );
        }

        String tipo = validarTipo(request.getTipoDashboard());

        int anio = validarAnio(request.getAnio());
        int mes = validarMes(request.getMes());

        YearMonth periodo = YearMonth.of(anio, mes);

        if (periodo.isAfter(YearMonth.now())) {
            throw new IllegalArgumentException(
                    "No se pueden consultar períodos futuros."
            );
        }

        List<DashboardContableRepository.Agencia> agencias =
                resolverAgencias(request.getIdAgencia());

        DashboardContableResponseDTO response =
                prepararRespuesta(
                        request,
                        tipo,
                        periodo,
                        agencias
                );

        if ("CONTROL".equals(tipo)) {
            consultarControl(
                    response,
                    agencias,
                    periodo
            );
            return response;
        }

        List<DashboardContableRepository.SaldosPeriodo> saldos =
                repository.consultarSaldosAgencias(
                        agencias.stream()
                                .map(
                                        DashboardContableRepository
                                                .Agencia::idAgencia
                                )
                                .toList(),
                        anio,
                        mes
                );

        actualizarEstado(response, saldos);

        List<DashboardContableRepository.CuentaContable> cuentas =
                consolidarCuentas(saldos);

        DashboardContableResumenDTO resumen =
                calcularResumen(cuentas);

        response.setResumen(resumen);

        switch (tipo) {

            case "GERENCIAL" -> {
                response.setComposicion(
                        construirComposicion(cuentas, 0)
                );
            }

            case "BALANCE" -> {
                response.setComposicion(
                        construirComposicion(cuentas, 0)
                );
            }

            case "RESULTADOS" -> {
                response.setComposicion(
                        construirComposicion(cuentas, 0)
                                .stream()
                                .filter(c ->
                                        Set.of("4", "5", "6")
                                                .contains(
                                                        c.getClaseContable()
                                                )
                                )
                                .toList()
                );
            }

            case "EVOLUCION" -> {
                response.setEvolucion(
                        consultarEvolucion(
                                agencias,
                                periodo
                        )
                );
            }

            case "AGENCIAS" -> {
                response.setAgencias(
                        construirComparativoAgencias(
                                agencias,
                                saldos
                        )
                );
            }

            default -> throw new IllegalArgumentException(
                    "Tipo de dashboard no soportado."
            );
        }

        return response;
    }

    // =========================================================
    // SEGURIDAD Y AGENCIAS
    // =========================================================

    private List<DashboardContableRepository.Agencia> resolverAgencias(
            Integer idAgencia
    ) {

        List<DashboardContableRepository.Agencia> disponibles =
                repository.listarAgenciasOperativas();

        if (idAgencia != null) {

            usuarioSesionService.validarAgencia(idAgencia);

            return disponibles.stream()
                    .filter(a ->
                            a.idAgencia().equals(idAgencia)
                    )
                    .findFirst()
                    .map(List::of)
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "La agencia solicitada no existe "
                                            + "o no está habilitada."
                            )
                    );
        }

        List<DashboardContableRepository.Agencia> resultado = disponibles.stream()
                .sorted(Comparator.comparing(DashboardContableRepository.Agencia::codigoAgencia,
                        Comparator.nullsLast(String::compareTo)))
                .toList();

        if (resultado.isEmpty()) {
            throw new IllegalStateException(
                    "El usuario no tiene agencias autorizadas "
                            + "para consultar información contable."
            );
        }

        return resultado;
    }

    // =========================================================
    // PREPARACIÓN DE RESPUESTA
    // =========================================================

    private DashboardContableResponseDTO prepararRespuesta(
            DashboardContableRequestDTO request,
            String tipo,
            YearMonth periodo,
            List<DashboardContableRepository.Agencia> agencias
    ) {

        DashboardContableResponseDTO response =
                new DashboardContableResponseDTO();

        response.setTipoDashboard(tipo);
        response.setNombreDashboard(NOMBRES.get(tipo));

        response.setAnio(periodo.getYear());
        response.setMes(periodo.getMonthValue());
        response.setFechaCorte(
                periodo.atEndOfMonth().toString()
        );

        response.setConsolidado(
                request.getIdAgencia() == null
        );

        response.setCantidadAgencias(agencias.size());

        if (request.getIdAgencia() != null) {

            DashboardContableRepository.Agencia agencia =
                    agencias.get(0);

            response.setIdAgencia(
                    request.getIdAgencia()
            );

            response.setCodigoAgencia(
                    agencia.codigoAgencia()
            );

            response.setNombreAgencia(
                    agencia.nombreAgencia()
            );

        } else {

            response.setCodigoAgencia("00");
            response.setNombreAgencia("CONSOLIDADO INSTITUCIONAL");
        }

        return response;
    }

    private void actualizarEstado(
            DashboardContableResponseDTO response,
            List<DashboardContableRepository.SaldosPeriodo> saldos
    ) {

        long definitivos = saldos.stream()
                .filter(
                        DashboardContableRepository
                                .SaldosPeriodo::definitivo
                )
                .count();

        if (definitivos == saldos.size()
                && !saldos.isEmpty()) {

            response.setEstadoPeriodo("CERRADO");
            response.setDefinitivo(true);

        } else if (definitivos == 0) {

            response.setEstadoPeriodo("PROVISIONAL");
            response.setDefinitivo(false);

        } else {

            response.setEstadoPeriodo("MIXTO");
            response.setDefinitivo(false);

            response.getObservaciones().add(
                    "El consolidado incluye agencias con "
                            + "períodos cerrados y abiertos."
            );
        }
    }

    // =========================================================
    // CONSOLIDACIÓN POR CÓDIGO CONTABLE
    // =========================================================

    private List<DashboardContableRepository.CuentaContable>
    consolidarCuentas(
            List<DashboardContableRepository.SaldosPeriodo> saldos
    ) {

        Map<String, DashboardContableRepository.CuentaContable> mapa =
                new LinkedHashMap<>();

        for (DashboardContableRepository.SaldosPeriodo periodo
                : saldos) {

            for (DashboardContableRepository.CuentaContable cuenta
                    : periodo.cuentas()) {

                String codigo = cuenta.codigoCuenta();

                if (codigo == null || codigo.isBlank()) {
                    continue;
                }

                mapa.merge(
                        codigo,
                        cuenta,
                        (anterior, actual) ->
                                new DashboardContableRepository.CuentaContable(
                                        null,
                                        codigo,
                                        anterior.nombreCuenta(),
                                        anterior.nivelCuenta(),
                                        anterior.naturalezaCuenta(),
                                        anterior.cuentaOperable(),
                                        sumar(
                                                anterior.debitoAnterior(),
                                                actual.debitoAnterior()
                                        ),
                                        sumar(
                                                anterior.creditoAnterior(),
                                                actual.creditoAnterior()
                                        ),
                                        sumar(
                                                anterior.debitoMes(),
                                                actual.debitoMes()
                                        ),
                                        sumar(
                                                anterior.creditoMes(),
                                                actual.creditoMes()
                                        ),
                                        sumar(
                                                anterior.debitoAcumulado(),
                                                actual.debitoAcumulado()
                                        ),
                                        sumar(
                                                anterior.creditoAcumulado(),
                                                actual.creditoAcumulado()
                                        )
                                )
                );
            }
        }

        return mapa.values().stream()
                .sorted(
                        Comparator.comparing(
                                DashboardContableRepository
                                        .CuentaContable::codigoCuenta
                        )
                )
                .toList();
    }

    // =========================================================
    // INDICADORES PRINCIPALES
    // =========================================================

    private DashboardContableResumenDTO calcularResumen(
            List<DashboardContableRepository.CuentaContable> cuentas
    ) {

        Map<String, BigDecimal> clases = new HashMap<>();

        for (DashboardContableRepository.CuentaContable cuenta
                : cuentas) {

            String codigo = cuenta.codigoCuenta();

            // Solo cuentas de clase: evita duplicar agrupadoras.
            if (codigo == null || !codigo.matches("[1-6]")) {
                continue;
            }

            clases.put(
                    codigo,
                    saldoPresentacion(cuenta)
            );
        }

        BigDecimal activo = valor(clases, "1");
        BigDecimal pasivo = valor(clases, "2");
        BigDecimal patrimonio = valor(clases, "3");

        BigDecimal ingresos = valor(clases, "4");
        BigDecimal gastos = valor(clases, "5");
        BigDecimal costos = valor(clases, "6");

        BigDecimal resultado = ingresos
                .subtract(gastos)
                .subtract(costos);

        DashboardContableResumenDTO resumen =
                new DashboardContableResumenDTO();

        resumen.setTotalActivo(activo);
        resumen.setTotalPasivo(pasivo);
        resumen.setTotalPatrimonio(patrimonio);

        resumen.setTotalIngresos(ingresos);
        resumen.setTotalGastos(gastos);
        resumen.setTotalCostos(costos);

        resumen.setResultadoEjercicio(resultado);

        resumen.setActivoMenosPasivo(
                activo.subtract(pasivo)
        );

        // Incluye el resultado cuando aún no se ha
        // incorporado al patrimonio por cierre anual.
        resumen.setDiferenciaPatrimonial(
                activo.subtract(pasivo)
                        .subtract(patrimonio)
                        .subtract(resultado)
        );

        resumen.setPorcentajeEndeudamiento(
                porcentaje(pasivo, activo)
        );

        resumen.setPorcentajePatrimonio(
                porcentaje(patrimonio, activo)
        );

        resumen.setMargenExcedente(
                porcentaje(resultado, ingresos)
        );

        return resumen;
    }

    // =========================================================
    // COMPOSICIÓN CONTABLE
    // =========================================================

    private List<DashboardContableComposicionDTO>
    construirComposicion(
            List<DashboardContableRepository.CuentaContable> cuentas,
            int longitudCodigo
    ) {

        Map<String, BigDecimal> totalesClase = new HashMap<>();

        for (DashboardContableRepository.CuentaContable cuenta
                : cuentas) {

            String codigo = cuenta.codigoCuenta();

            if (codigo != null
                    && codigo.matches("[1-6]")) {

                totalesClase.put(
                        codigo,
                        saldoPresentacion(cuenta)
                );
            }
        }

        List<DashboardContableComposicionDTO> resultado =
                new ArrayList<>();

        int orden = 1;

        for (DashboardContableRepository.CuentaContable cuenta
                : cuentas) {

            String codigo = cuenta.codigoCuenta();

            if (codigo == null
                    || (longitudCodigo > 0 && codigo.length() != longitudCodigo)
                    || !codigo.matches("[1-6][0-9]*")) {
                continue;
            }

            String clase = codigo.substring(0, 1);

            BigDecimal saldo = saldoPresentacion(cuenta);

            DashboardContableComposicionDTO dto =
                    new DashboardContableComposicionDTO();

            dto.setCodigoCuenta(codigo);
            dto.setNombreCuenta(cuenta.nombreCuenta());
            dto.setClaseContable(clase);
            dto.setNivelCuenta(cuenta.nivelCuenta());

            // Padre inmediato existente en la jerarquía, no siempre la clase.
            String padre = cuentas.stream()
                    .map(DashboardContableRepository.CuentaContable::codigoCuenta)
                    .filter(c -> c != null && !c.equals(codigo) && codigo.startsWith(c))
                    .max(Comparator.comparingInt(String::length))
                    .orElse(null);
            dto.setCodigoCuentaPadre(padre);

            dto.setSaldoContable(
                    saldoOriginal(cuenta)
            );

            dto.setSaldoPresentacion(saldo);

            BigDecimal total = padre == null
                    ? totalesClase.get(clase)
                    : cuentas.stream()
                            .filter(c -> padre.equals(c.codigoCuenta()))
                            .map(this::saldoPresentacion)
                            .findFirst()
                            .orElse(null);

            dto.setTotalReferencia(
                    cero(total)
            );

            dto.setPorcentajeParticipacion(
                    porcentaje(saldo, total)
            );

            dto.setAgrupadora(
                    !cuenta.cuentaOperable()
            );

            dto.setTieneHijos(
                    cuentas.stream().anyMatch(
                            otra ->
                                    otra.codigoCuenta() != null
                                            && otra.codigoCuenta()
                                            .startsWith(codigo)
                                            && otra.codigoCuenta()
                                            .length()
                                            > codigo.length()
                    )
            );

            dto.setOrden(orden++);

            resultado.add(dto);
        }

        return resultado;
    }

    // =========================================================
    // COMPARATIVO POR AGENCIAS
    // =========================================================

    private List<DashboardContableAgenciaDTO>
    construirComparativoAgencias(
            List<DashboardContableRepository.Agencia> agencias,
            List<DashboardContableRepository.SaldosPeriodo> saldos
    ) {

        Map<Integer, DashboardContableRepository.Agencia> catalogo =
                new HashMap<>();

        for (DashboardContableRepository.Agencia agencia
                : agencias) {

            catalogo.put(
                    agencia.idAgencia(),
                    agencia
            );
        }

        List<DashboardContableAgenciaDTO> resultado =
                new ArrayList<>();

        for (DashboardContableRepository.SaldosPeriodo periodo
                : saldos) {

            DashboardContableRepository.Agencia agencia =
                    catalogo.get(periodo.idAgencia());

            if (agencia == null) {
                continue;
            }

            DashboardContableResumenDTO resumen =
                    calcularResumen(periodo.cuentas());

            DashboardContableAgenciaDTO dto =
                    new DashboardContableAgenciaDTO();

            dto.setIdAgencia(agencia.idAgencia());
            dto.setCodigoAgencia(agencia.codigoAgencia());
            dto.setNombreAgencia(agencia.nombreAgencia());

            dto.setAnio(periodo.anio());
            dto.setMes(periodo.mes());

            dto.setFechaCorte(
                    YearMonth.of(
                            periodo.anio(),
                            periodo.mes()
                    ).atEndOfMonth().toString()
            );

            dto.setEstadoPeriodo(
                    periodo.estadoPeriodo()
            );

            dto.setDefinitivo(
                    periodo.definitivo()
            );

            dto.setInformacionCompleta(
                    !periodo.cuentas().isEmpty()
            );

            dto.setTotalActivo(resumen.getTotalActivo());
            dto.setTotalPasivo(resumen.getTotalPasivo());
            dto.setTotalPatrimonio(
                    resumen.getTotalPatrimonio()
            );

            dto.setTotalIngresos(
                    resumen.getTotalIngresos()
            );

            dto.setTotalGastos(resumen.getTotalGastos());
            dto.setTotalCostos(resumen.getTotalCostos());

            dto.setResultadoEjercicio(
                    resumen.getResultadoEjercicio()
            );

            dto.setPorcentajeEndeudamiento(
                    resumen.getPorcentajeEndeudamiento()
            );

            dto.setPorcentajePatrimonio(
                    resumen.getPorcentajePatrimonio()
            );

            dto.setMargenExcedente(
                    resumen.getMargenExcedente()
            );

            dto.setDiferenciaContable(
                    resumen.getDiferenciaPatrimonial()
            );

            resultado.add(dto);
        }

        BigDecimal totalActivo = resultado.stream()
                .map(DashboardContableAgenciaDTO::getTotalActivo)
                .map(this::cero)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalIngresos = resultado.stream()
                .map(DashboardContableAgenciaDTO::getTotalIngresos)
                .map(this::cero)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalResultado = resultado.stream()
                .map(
                        DashboardContableAgenciaDTO
                                ::getResultadoEjercicio
                )
                .map(this::cero)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        for (DashboardContableAgenciaDTO dto : resultado) {

            dto.setParticipacionActivo(
                    porcentaje(
                            dto.getTotalActivo(),
                            totalActivo
                    )
            );

            dto.setParticipacionIngresos(
                    porcentaje(
                            dto.getTotalIngresos(),
                            totalIngresos
                    )
            );

            dto.setParticipacionResultado(
                    porcentaje(
                            dto.getResultadoEjercicio(),
                            totalResultado
                    )
            );
        }

        return resultado;
    }

    // =========================================================
    // EVOLUCIÓN MENSUAL
    // =========================================================

    private List<DashboardContableEvolucionDTO>
    consultarEvolucion(
            List<DashboardContableRepository.Agencia> agencias,
            YearMonth corte
    ) {

        List<Integer> ids = agencias.stream()
                .map(
                        DashboardContableRepository
                                .Agencia::idAgencia
                )
                .toList();

        List<DashboardContableEvolucionDTO> resultado =
                new ArrayList<>();

        for (int mes = 1; mes <= corte.getMonthValue(); mes++) {

            YearMonth periodo = YearMonth.of(
                    corte.getYear(),
                    mes
            );

            List<DashboardContableRepository.SaldosPeriodo> saldos =
                    repository.consultarSaldosAgencias(
                            ids,
                            periodo.getYear(),
                            periodo.getMonthValue()
                    );

            DashboardContableResumenDTO resumen =
                    calcularResumen(
                            consolidarCuentas(saldos)
                    );

            DashboardContableEvolucionDTO dto =
                    new DashboardContableEvolucionDTO();

            dto.setAnio(periodo.getYear());
            dto.setMes(periodo.getMonthValue());

            dto.setPeriodo(
                    periodo.getMonth().name().substring(0, 3)
                            + " " + periodo.getYear()
            );

            long cerrados = saldos.stream()
                    .filter(
                            DashboardContableRepository
                                    .SaldosPeriodo::definitivo
                    )
                    .count();

            boolean definitivo =
                    !saldos.isEmpty()
                            && cerrados == saldos.size();

            dto.setDefinitivo(definitivo);

            dto.setEstadoPeriodo(
                    definitivo
                            ? "CERRADO"
                            : cerrados == 0
                            ? "PROVISIONAL"
                            : "MIXTO"
            );

            dto.setCantidadAgencias(saldos.size());

            dto.setInformacionCompleta(
                    saldos.size() == ids.size()
                            && saldos.stream().allMatch(
                            s -> !s.cuentas().isEmpty()
                    )
            );

            dto.setTotalActivo(resumen.getTotalActivo());
            dto.setTotalPasivo(resumen.getTotalPasivo());

            dto.setTotalPatrimonio(
                    resumen.getTotalPatrimonio()
            );

            dto.setTotalIngresos(resumen.getTotalIngresos());
            dto.setTotalGastos(resumen.getTotalGastos());
            dto.setTotalCostos(resumen.getTotalCostos());

            dto.setResultadoEjercicio(
                    resumen.getResultadoEjercicio()
            );

            dto.setPorcentajeEndeudamiento(
                    resumen.getPorcentajeEndeudamiento()
            );

            dto.setPorcentajePatrimonio(
                    resumen.getPorcentajePatrimonio()
            );

            dto.setMargenExcedente(
                    resumen.getMargenExcedente()
            );

            // El repositorio conserva el movimiento
            // específico del mes por cada cuenta.
            List<DashboardContableRepository.CuentaContable>
                    cuentasMes = consolidarCuentas(saldos);

            BigDecimal ingresosMes = saldoMesClase(
                    cuentasMes, "4"
            );

            BigDecimal gastosMes = saldoMesClase(
                    cuentasMes, "5"
            );

            BigDecimal costosMes = saldoMesClase(
                    cuentasMes, "6"
            );

            dto.setIngresosMes(ingresosMes);
            dto.setGastosMes(gastosMes);
            dto.setCostosMes(costosMes);

            dto.setResultadoMes(
                    ingresosMes.subtract(gastosMes)
                            .subtract(costosMes)
            );

            resultado.add(dto);
        }

        return resultado;
    }

    // =========================================================
    // CONTROL CONTABLE
    // =========================================================

    private void consultarControl(
            DashboardContableResponseDTO response,
            List<DashboardContableRepository.Agencia> agencias,
            YearMonth periodo
    ) {

        List<DashboardContableControlDTO> controles =
                new ArrayList<>();

        List<Integer> ids = agencias.stream()
                .map(
                        DashboardContableRepository
                                .Agencia::idAgencia
                )
                .toList();

        Map<Integer, DashboardContableRepository.EstadoPeriodo> estados =
                new HashMap<>();

        for (DashboardContableRepository.EstadoPeriodo estado
                : repository.consultarEstadosPeriodo(
                ids,
                periodo.getYear(),
                periodo.getMonthValue()
        )) {

            estados.put(
                    estado.idAgencia(),
                    estado
            );
        }

        long cerrados = 0;

        for (DashboardContableRepository.Agencia agencia
                : agencias) {

            DashboardContableRepository.EstadoPeriodo estado =
                    estados.get(agencia.idAgencia());

            boolean cerrado = estado != null
                    && "C".equalsIgnoreCase(estado.estado());

            if (cerrado) {
                cerrados++;
            }

            DashboardContableControlDTO mensual =
                    new DashboardContableControlDTO();

            mensual.setIdAgencia(agencia.idAgencia());
            mensual.setCodigoAgencia(agencia.codigoAgencia());
            mensual.setNombreAgencia(agencia.nombreAgencia());

            mensual.setAnio(periodo.getYear());
            mensual.setMes(periodo.getMonthValue());

            mensual.setTipoControl("MENSUAL");

            mensual.setEstado(
                    estado == null ? "SIN_REGISTRO" : estado.estado()
            );

            mensual.setCerrado(cerrado);

            mensual.setTieneSaldos(
                    estado != null
                            && estado.cantidadSaldos() > 0
            );

            mensual.setInformacionCompleta(
                    cerrado
                            && estado.cantidadSaldos() > 0
            );

            if (cerrado && estado.cantidadSaldos() == 0) {
                mensual.setObservacion(
                        "El período está cerrado, pero no "
                                + "se encontraron saldos persistidos."
                );
            }

            controles.add(mensual);

            // Detalle diario del período.
            repository.consultarDiasMes(
                    agencia.idAgencia(),
                    periodo.getYear(),
                    periodo.getMonthValue()
            ).forEach(dia -> {

                DashboardContableControlDTO diario =
                        new DashboardContableControlDTO();

                diario.setIdAgencia(agencia.idAgencia());
                diario.setCodigoAgencia(
                        agencia.codigoAgencia()
                );

                diario.setNombreAgencia(
                        agencia.nombreAgencia()
                );

                diario.setAnio(periodo.getYear());
                diario.setMes(periodo.getMonthValue());

                diario.setFecha(dia.fecha());
                diario.setTipoControl("DIARIO");

                diario.setEstado(dia.estado());
                diario.setCerrado(
                        "C".equalsIgnoreCase(dia.estado())
                );

                diario.setCantidadComprobantes(
                        dia.cantidadComprobantes()
                );

                diario.setCantidadMovimientos(
                        dia.cantidadMovimientos()
                );

                diario.setTotalDebitos(
                        cero(dia.totalDebitos())
                );

                diario.setTotalCreditos(
                        cero(dia.totalCreditos())
                );

                diario.setDiferencia(
                        cero(dia.diferencia())
                );

                diario.setTieneDiferencias(
                        dia.diferencia() == null
                                ? null
                                : dia.diferencia()
                                .compareTo(BigDecimal.ZERO) != 0
                );

                diario.setInformacionCompleta(
                        dia.cuadrado()
                );

                diario.setObservacion(
                        dia.advertencia()
                );

                controles.add(diario);
            });
        }

        response.setControles(controles);

        boolean definitivo =
                !agencias.isEmpty()
                        && cerrados == agencias.size();

        response.setDefinitivo(definitivo);

        response.setEstadoPeriodo(
                definitivo
                        ? "CERRADO"
                        : cerrados == 0
                        ? "PROVISIONAL"
                        : "MIXTO"
        );
    }

    // =========================================================
    // FUNCIONES CONTABLES
    // =========================================================

    private BigDecimal saldoOriginal(
            DashboardContableRepository.CuentaContable cuenta
    ) {

        return cero(cuenta.debitoAcumulado())
                .subtract(
                        cero(cuenta.creditoAcumulado())
                );
    }

    private BigDecimal saldoPresentacion(
            DashboardContableRepository.CuentaContable cuenta
    ) {

        BigDecimal saldo = saldoOriginal(cuenta);

        String naturaleza = cuenta.naturalezaCuenta();

        if ("C".equalsIgnoreCase(naturaleza)) {
            return saldo.negate();
        }

        return saldo;
    }

    private BigDecimal saldoMesClase(
            List<DashboardContableRepository.CuentaContable> cuentas,
            String clase
    ) {

        return cuentas.stream()
                .filter(c ->
                        clase.equals(c.codigoCuenta())
                )
                .map(c -> {
                    BigDecimal saldo =
                            cero(c.debitoMes())
                                    .subtract(
                                            cero(c.creditoMes())
                                    );

                    return "C".equalsIgnoreCase(
                            c.naturalezaCuenta()
                    ) ? saldo.negate() : saldo;
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal porcentaje(
            BigDecimal numerador,
            BigDecimal denominador
    ) {

        if (denominador == null
                || denominador.compareTo(BigDecimal.ZERO) == 0) {
            return null;
        }

        return cero(numerador)
                .multiply(CIEN)
                .divide(
                        denominador,
                        4,
                        RoundingMode.HALF_UP
                );
    }

    private BigDecimal sumar(
            BigDecimal primero,
            BigDecimal segundo
    ) {

        return cero(primero).add(cero(segundo));
    }

    private BigDecimal cero(BigDecimal valor) {

        return valor == null
                ? BigDecimal.ZERO
                : valor;
    }

    private BigDecimal valor(
            Map<String, BigDecimal> valores,
            String codigo
    ) {

        return cero(valores.get(codigo));
    }

    // =========================================================
    // VALIDACIÓN DE FILTROS
    // =========================================================

    private String validarTipo(String tipo) {

        if (tipo == null || tipo.isBlank()) {
            throw new IllegalArgumentException(
                    "Debe seleccionar un dashboard."
            );
        }

        String normalizado = tipo.trim().toUpperCase();

        if (!TIPOS_PERMITIDOS.contains(normalizado)) {
            throw new IllegalArgumentException(
                    "El tipo de dashboard no es válido."
            );
        }

        return normalizado;
    }

    private int validarAnio(Integer anio) {

        if (anio == null || anio < 2000 || anio > 2100) {
            throw new IllegalArgumentException(
                    "El año contable no es válido."
            );
        }

        return anio;
    }

    private int validarMes(Integer mes) {

        if (mes == null || mes < 1 || mes > 12) {
            throw new IllegalArgumentException(
                    "El mes contable debe estar entre 1 y 12."
            );
        }

        return mes;
    }
}
