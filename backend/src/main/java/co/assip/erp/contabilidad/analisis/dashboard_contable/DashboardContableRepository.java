
package co.assip.erp.contabilidad.analisis.dashboard_contable;

import co.assip.erp.contabilidad.cierres.diario.CierreDiarioRepository;
import co.assip.erp.contabilidad.cierres.diario.dto.CierreDiarioDiaDTO;
import co.assip.erp.contabilidad.cierres.mensualcontable.CierreMensualContableRepository;
import co.assip.erp.contabilidad.cierres.mensualcontable.dto.CierreMensualContableDetalleCuentaDTO;
import co.assip.erp.contabilidad.informes.balances.balance_comprobacion.BalanceComprobacionRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Repository;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Repositorio de consulta para los Dashboards Contables.
 *
 * Reutiliza las consultas oficiales de Contabilidad:
 * - Balance de Comprobación.
 * - Cierre Mensual Contable.
 * - Cierre Diario.
 *
 * No modifica saldos, auxiliares ni estados de cierre.
 *
 * La validación de agencias autorizadas corresponde
 * obligatoriamente a DashboardContableService.
 */
@Repository
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardContableRepository {

    private final BalanceComprobacionRepository balanceRepository;

    private final NamedParameterJdbcTemplate jdbc;

    private final CierreMensualContableRepository cierreMensualRepository;

    private final CierreDiarioRepository cierreDiarioRepository;

    // =========================================================
    // ESTRUCTURAS INTERNAS DE CONSULTA
    // =========================================================

    /**
     * Identificación de una agencia.
     */
    public record Agencia(
            Integer idAgencia,
            String codigoAgencia,
            String nombreAgencia
    ) {
    }

    /**
     * Estado mensual y disponibilidad de saldos.
     */
    public record EstadoPeriodo(
            Integer idAgencia,
            String codigoAgencia,
            String nombreAgencia,
            String estado,
            long cantidadSaldos
    ) {

        public boolean cerradoConSaldos() {
            return "C".equalsIgnoreCase(estado)
                    && cantidadSaldos > 0;
        }
    }

    /**
     * Saldo de una cuenta contable.
     *
     * Los débitos y créditos se conservan sin alterar
     * su signo ni aplicar valores absolutos.
     */
    public record CuentaContable(
            Integer idAgencia,
            String codigoCuenta,
            String nombreCuenta,
            Integer nivelCuenta,
            String naturalezaCuenta,
            boolean cuentaOperable,
            BigDecimal debitoAnterior,
            BigDecimal creditoAnterior,
            BigDecimal debitoMes,
            BigDecimal creditoMes,
            BigDecimal debitoAcumulado,
            BigDecimal creditoAcumulado
    ) {
    }

    /**
     * Resultado de la consulta para una agencia.
     */
    public record SaldosPeriodo(
            Integer idAgencia,
            int anio,
            int mes,
            String estadoPeriodo,
            boolean definitivo,
            List<CuentaContable> cuentas
    ) {
    }

    // =========================================================
    // AGENCIAS
    // =========================================================

    /**
     * Consulta las agencias operativas existentes.
     *
     * IMPORTANTE:
     * Esta lista no representa una autorización.
     * El servicio debe cruzarla con las agencias
     * permitidas al usuario autenticado.
     */
    public List<Agencia> listarAgenciasOperativas() {

        return balanceRepository.listarAgenciasOperativas()
                .stream()
                .map(agencia -> new Agencia(
                        agencia.idAgencia(),
                        agencia.codigo(),
                        agencia.nombre()
                ))
                .toList();
    }

    // =========================================================
    // ESTADOS DE PERÍODOS CONTABLES
    // =========================================================

    /**
     * Consulta el estado mensual de las agencias
     * previamente autorizadas por el servicio.
     */
    public List<EstadoPeriodo> consultarEstadosPeriodo(
            List<Integer> agenciasAutorizadas,
            int anio,
            int mes
    ) {

        validarPeriodo(anio, mes);

        if (agenciasAutorizadas == null
                || agenciasAutorizadas.isEmpty()) {
            return List.of();
        }

        return balanceRepository.consultarEstados(
                        agenciasAutorizadas,
                        anio,
                        mes
                )
                .stream()
                .map(estado -> new EstadoPeriodo(
                        estado.idAgencia(),
                        estado.codigoAgencia(),
                        estado.nombreAgencia(),
                        estado.estado(),
                        estado.cantidadSaldos()
                ))
                .toList();
    }

    // =========================================================
    // SALDOS DEFINITIVOS
    // =========================================================

    /**
     * Consulta saldos del cierre mensual.
     *
     * Solo permite presentar cifras definitivas
     * cuando la agencia tiene período cerrado
     * y existen saldos persistidos.
     *
     * No suma cuentas agrupadoras con sus hijas.
     */
    public SaldosPeriodo consultarSaldosDefinitivos(
            Integer idAgencia,
            int anio,
            int mes
    ) {

        validarAgencia(idAgencia);
        validarPeriodo(anio, mes);

        EstadoPeriodo estado = obtenerEstado(
                idAgencia,
                anio,
                mes
        );

        if (!estado.cerradoConSaldos()) {
            throw new IllegalStateException(
                    "La agencia no tiene un cierre mensual "
                            + "definitivo con saldos para "
                            + anio + "-" + mes + "."
            );
        }

        // Leer todos los niveles del cierre persistido, no solo cuentas operables.
        // El saldo de cada agrupadora se utiliza para mostrarla, nunca para
        // sumarlo nuevamente con el saldo de sus cuentas subordinadas.
        String sql = """
                SELECT TRIM(c.codigo_cuenta) AS codigo_cuenta,
                       TRIM(c.nombre_cuenta) AS nombre_cuenta,
                       c.nivel_cuenta,
                       TRIM(c.naturaleza_cuenta) AS naturaleza_cuenta,
                       COALESCE(c.cuenta_operable, FALSE) AS cuenta_operable,
                       COALESCE(a.valor_debito, 0) AS debito_anterior,
                       COALESCE(a.valor_credito, 0) AS credito_anterior,
                       COALESCE(s.valor_debito, 0) AS debito_acumulado,
                       COALESCE(s.valor_credito, 0) AS credito_acumulado
                FROM contabilidad.periodos_contables_saldos s
                JOIN contabilidad.catalogo_cuentas c
                  ON c.id_catalogo_cuenta = s.id_catalogo_cuenta
                 AND c.id_agencia = s.id_agencia
                LEFT JOIN contabilidad.periodos_contables_saldos a
                  ON a.id_agencia = s.id_agencia
                 AND a.id_catalogo_cuenta = s.id_catalogo_cuenta
                 AND a.ano = :anio
                 AND a.mes = :mesAnterior
                 AND :mes > 1
                WHERE s.id_agencia = :idAgencia
                  AND s.ano = :anio
                  AND s.mes = :mes
                ORDER BY TRIM(c.codigo_cuenta)
                """;

        var parametros = new MapSqlParameterSource()
                .addValue("idAgencia", idAgencia)
                .addValue("anio", anio)
                .addValue("mes", mes)
                .addValue("mesAnterior", mes - 1);

        List<CuentaContable> cuentas = jdbc.query(sql, parametros, (rs, fila) -> {
            BigDecimal debitoAnterior = nuloACero(rs.getBigDecimal("debito_anterior"));
            BigDecimal creditoAnterior = nuloACero(rs.getBigDecimal("credito_anterior"));
            BigDecimal debitoAcumulado = nuloACero(rs.getBigDecimal("debito_acumulado"));
            BigDecimal creditoAcumulado = nuloACero(rs.getBigDecimal("credito_acumulado"));

            return new CuentaContable(
                    idAgencia,
                    rs.getString("codigo_cuenta"),
                    rs.getString("nombre_cuenta"),
                    rs.getInt("nivel_cuenta"),
                    rs.getString("naturaleza_cuenta"),
                    rs.getBoolean("cuenta_operable"),
                    debitoAnterior,
                    creditoAnterior,
                    debitoAcumulado.subtract(debitoAnterior),
                    creditoAcumulado.subtract(creditoAnterior),
                    debitoAcumulado,
                    creditoAcumulado
            );
        });

        return new SaldosPeriodo(
                idAgencia,
                anio,
                mes,
                "CERRADO",
                true,
                cuentas
        );
    }

    // =========================================================
    // SALDOS PROVISIONALES
    // =========================================================

    /**
     * Calcula los saldos del período abierto.
     *
     * Reutiliza exactamente la consolidación
     * utilizada por el cierre mensual.
     *
     * La consulta:
     * - Recupera los saldos anteriores.
     * - Consulta auxiliares activos o cerrados.
     * - Acumula movimientos por jerarquía contable.
     * - No persiste resultados.
     *
     * Solo se utiliza para períodos no cerrados.
     */
    public SaldosPeriodo consultarSaldosProvisionales(
            Integer idAgencia,
            int anio,
            int mes
    ) {

        validarAgencia(idAgencia);
        validarPeriodo(anio, mes);

        EstadoPeriodo estado = obtenerEstado(
                idAgencia,
                anio,
                mes
        );

        if ("C".equalsIgnoreCase(estado.estado())) {
            throw new IllegalStateException(
                    "El período está cerrado. "
                            + "Debe consultarse mediante los "
                            + "saldos definitivos."
            );
        }

        List<CierreMensualContableDetalleCuentaDTO> resultado =
                cierreMensualRepository.consultarConsolidacion(
                        idAgencia,
                        anio,
                        mes
                );

        List<CuentaContable> cuentas = resultado.stream()
                .map(cuenta -> new CuentaContable(
                        idAgencia,
                        cuenta.codigoCuenta(),
                        cuenta.nombreCuenta(),
                        cuenta.nivelCuenta(),
                        cuenta.naturalezaCuenta(),
                        Boolean.TRUE.equals(
                                cuenta.cuentaOperable()
                        ),
                        nuloACero(cuenta.debitoAnterior()),
                        nuloACero(cuenta.creditoAnterior()),
                        nuloACero(cuenta.debitoMes()),
                        nuloACero(cuenta.creditoMes()),
                        nuloACero(cuenta.debitoAcumulado()),
                        nuloACero(cuenta.creditoAcumulado())
                ))
                .toList();

        return new SaldosPeriodo(
                idAgencia,
                anio,
                mes,
                "PROVISIONAL",
                false,
                cuentas
        );
    }

    // =========================================================
    // CONSULTA AUTOMÁTICA SEGÚN ESTADO
    // =========================================================

    /**
     * Selecciona la fuente de información correcta.
     *
     * C: consulta saldos persistidos del cierre.
     * A u otro estado: consulta provisional.
     *
     * La autorización de la agencia debe haberse
     * validado antes de invocar este método.
     */
    public SaldosPeriodo consultarSaldosPeriodo(
            Integer idAgencia,
            int anio,
            int mes
    ) {

        EstadoPeriodo estado = obtenerEstado(
                idAgencia,
                anio,
                mes
        );

        if ("C".equalsIgnoreCase(estado.estado())) {

            return consultarSaldosDefinitivos(
                    idAgencia,
                    anio,
                    mes
            );
        }

        return consultarSaldosProvisionales(
                idAgencia,
                anio,
                mes
        );
    }

    // =========================================================
    // CONSOLIDACIÓN DE AGENCIAS
    // =========================================================

    /**
     * Obtiene los saldos de las agencias autorizadas.
     *
     * Conserva cada agencia separada.
     * La consolidación por código contable
     * corresponde al servicio.
     *
     * No consolida identificadores internos
     * de cuentas de distintas agencias.
     */
    public List<SaldosPeriodo> consultarSaldosAgencias(
            List<Integer> agenciasAutorizadas,
            int anio,
            int mes
    ) {

        validarPeriodo(anio, mes);

        if (agenciasAutorizadas == null
                || agenciasAutorizadas.isEmpty()) {
            return List.of();
        }

        List<SaldosPeriodo> resultado = new ArrayList<>();

        for (Integer idAgencia : agenciasAutorizadas
                .stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList()) {

            resultado.add(
                    consultarSaldosPeriodo(
                            idAgencia,
                            anio,
                            mes
                    )
            );
        }

        return List.copyOf(resultado);
    }

    // =========================================================
    // CONTROL DE CIERRES DIARIOS
    // =========================================================

    /**
     * Consulta el estado de cada día del mes,
     * reutilizando el repositorio oficial
     * de Cierre Diario.
     *
     * No realiza cierres ni reaperturas.
     */
    public List<CierreDiarioDiaDTO> consultarDiasMes(
            Integer idAgencia,
            int anio,
            int mes
    ) {

        validarAgencia(idAgencia);
        validarPeriodo(anio, mes);

        return cierreDiarioRepository.consultarDiasMes(
                idAgencia,
                anio,
                mes
        );
    }

    // =========================================================
    // VALIDACIONES INTERNAS
    // =========================================================

    private EstadoPeriodo obtenerEstado(
            Integer idAgencia,
            int anio,
            int mes
    ) {

        validarAgencia(idAgencia);
        validarPeriodo(anio, mes);

        return consultarEstadosPeriodo(
                List.of(idAgencia),
                anio,
                mes
        )
                .stream()
                .findFirst()
                .orElseThrow(() ->
                        new IllegalStateException(
                                "No se encontró la agencia "
                                        + "en el catálogo contable."
                        )
                );
    }

    private void validarAgencia(Integer idAgencia) {

        if (idAgencia == null || idAgencia <= 0) {
            throw new IllegalArgumentException(
                    "La agencia consultada no es válida."
            );
        }
    }

    private void validarPeriodo(int anio, int mes) {

        if (anio < 2000 || anio > 2100) {
            throw new IllegalArgumentException(
                    "El año contable no es válido."
            );
        }

        if (mes < 1 || mes > 12) {
            throw new IllegalArgumentException(
                    "El mes contable debe estar entre 1 y 12."
            );
        }
    }

    private BigDecimal nuloACero(BigDecimal valor) {

        return valor == null
                ? BigDecimal.ZERO
                : valor;
    }
}
