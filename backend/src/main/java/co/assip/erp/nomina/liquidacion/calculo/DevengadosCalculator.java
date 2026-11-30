package co.assip.erp.nomina.liquidacion.calculo;

import co.assip.erp.nomina.empleado_contratos.dto.EmpleadoContratoDTO;
import co.assip.erp.nomina.liquidacion.calculo.engine.*;
import co.assip.erp.nomina.liquidacion.dto.LiquidacionDetalleDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import co.assip.erp.shared.math.MathUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Component
@RequiredArgsConstructor
public class DevengadosCalculator {

    private final NamedParameterJdbcTemplate jdbc;

    public List<LiquidacionDetalleDTO> calcular(
            Integer idPeriodoNomina,
            EmpleadoContratoDTO contrato,
            BigDecimal ibc
    ) {

        Map<String, LiquidacionDetalleDTO> devengadosPorNovedad =
                obtenerDevengadosPorNovedadesMap(
                        idPeriodoNomina,
                        contrato.getIdContrato()
                );

        return new ArrayList<>(devengadosPorNovedad.values());
    }

    // =========================================================
    // 🔹 DEVENGADOS AUTOMÁTICOS
    // =========================================================


    // =========================================================
    // 🔹 DEVENGADOS POR NOVEDADES
    // =========================================================
    private Map<String, LiquidacionDetalleDTO> obtenerDevengadosPorNovedadesMap(
            Integer idPeriodoNomina,
            Integer idContrato
    ) {

        String sql = """
            SELECT
              n.id_novedad,
              n.codigo_concepto,
              n.cantidad,
              n.valor
            FROM nomina.novedades_nomina n
            JOIN nomina.conceptos_nomina c
              ON c.codigo_concepto = n.codigo_concepto
            WHERE n.id_periodo = :idPeriodo
              AND n.id_contrato = :idContrato
              AND n.estado = 'ABIERTO'
              AND c.tipo_concepto = 'DEVENGADO'
        """;

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("idPeriodo", idPeriodoNomina)
                .addValue("idContrato", idContrato);

        Map<String, LiquidacionDetalleDTO> map = new HashMap<>();

        jdbc.query(sql, params, rs -> {

            BigDecimal cantidad = rs.getBigDecimal("cantidad");
            if (cantidad == null || cantidad.signum() <= 0) {
                cantidad = BigDecimal.ONE;
            }

            BigDecimal total = rs.getBigDecimal("valor");
            if (total == null) {
                total = BigDecimal.ZERO;
            }

            total = MathUtils.pesos(total);

            BigDecimal valorUnitario =
                    MathUtils.pesos(
                            total.divide(cantidad, 8, RoundingMode.HALF_UP)
                    );

            LiquidacionDetalleDTO dto =
                    LiquidacionDetalleDTO.devengadoNovedad(
                            rs.getString("codigo_concepto"),
                            cantidad,
                            valorUnitario,
                            total,
                            total,
                            rs.getInt("id_novedad")
                    );

            map.put(rs.getString("codigo_concepto"), dto);
        });

        return map;
    }
}