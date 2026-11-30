package co.assip.erp.nomina.liquidacion.calculo;

import co.assip.erp.nomina.empleado_contratos.dto.EmpleadoContratoDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import co.assip.erp.shared.math.MathUtils;

import java.math.BigDecimal;

@Component
@RequiredArgsConstructor
public class IbcCalculator {

    private final NamedParameterJdbcTemplate jdbc;

    /**
     * Calcula el IBC de un contrato en un período.
     *
     * IBC =
     *  salario base proporcional por días
     *  + novedades DEVENGADO que afectan IBC
     */
    public BigDecimal calcular(
            Integer idPeriodoNomina,
            EmpleadoContratoDTO contrato
    ) {

        // =========================================
        // 1️⃣ BASICO DEL PERÍODO
        // =========================================
        BigDecimal basico = obtenerBasicoPeriodo(
                idPeriodoNomina,
                contrato.getIdContrato()
        );

        // =========================================
        // 2️⃣ NOVEDADES QUE AFECTAN IBC (SIN BASICO)
        // =========================================
        BigDecimal novedadesIbc = obtenerNovedadesQueAfectanIbc(
                idPeriodoNomina,
                contrato.getIdContrato()
        );

        // =========================================
        // 3️⃣ IBC FINAL
        // =========================================
        BigDecimal ibc = basico.add(novedadesIbc);

        if (ibc.compareTo(BigDecimal.ZERO) < 0) {
            ibc = BigDecimal.ZERO;
        }

        return MathUtils.pesos(ibc);
    }

    // =========================================================
    // 🔎 DÍAS LABORADOS (PERÍODO vs CONTRATO)
    // =========================================================


    // =========================================================
// 🔎 NOVEDADES DEVENGADO QUE AFECTAN IBC
// =========================================================
    private BigDecimal obtenerNovedadesQueAfectanIbc(
            Integer idPeriodoNomina,
            Integer idContrato
    ) {

        String sql = """
        SELECT COALESCE(
            SUM(n.valor),0
        )
        FROM nomina.novedades_nomina n
        JOIN nomina.conceptos_nomina c
          ON c.codigo_concepto = n.codigo_concepto
        WHERE n.id_periodo = :idPeriodo
          AND n.id_contrato = :idContrato
          AND n.estado = 'ABIERTO'
          AND c.tipo_concepto = 'DEVENGADO'
          AND c.afecta_ibc = TRUE
          AND c.codigo_concepto <> 'BASICO'   -- 🔒 CLAVE
    """;

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("idPeriodo", idPeriodoNomina)
                .addValue("idContrato", idContrato);

        BigDecimal v = jdbc.queryForObject(sql, params, BigDecimal.class);
        return MathUtils.pesos(v);
    }

    // =========================================================
// 🔎 BASICO DEL PERÍODO
// =========================================================
    private BigDecimal obtenerBasicoPeriodo(
            Integer idPeriodoNomina,
            Integer idContrato
    ) {

        String sql = """
    SELECT COALESCE(SUM(n.valor), 0)
    FROM nomina.novedades_nomina n
    WHERE n.id_periodo = :idPeriodo
      AND n.id_contrato = :idContrato
      AND n.estado = 'ABIERTO'
      AND n.codigo_concepto = 'BASICO'
    """;

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("idPeriodo", idPeriodoNomina)
                .addValue("idContrato", idContrato);

        BigDecimal v = jdbc.queryForObject(sql, params, BigDecimal.class);
        return MathUtils.pesos(v);
    }
}