package co.assip.erp.tesoreria.analisis.dashboard.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record DashboardTesoreriaResponseDTO(
        LocalDate fechaCorte,
        LocalDate fechaConsultaOperativa,
        String estado,
        BigDecimal saldoCajaConocido,
        BigDecimal saldoBancosConocido,
        BigDecimal recursosConocidos,
        List<Map<String, Object>> agencias,
        List<Map<String, Object>> cuentas,
        List<Map<String, Object>> evolucion,
        List<Map<String, Object>> movimientos,
        List<Map<String, Object>> pendientesActuales,
        List<Map<String, Object>> chequesActuales,
        List<Map<String, Object>> regularizacionesActuales,
        List<Map<String, Object>> cajasActuales,
        List<Map<String, Object>> alertas,
        LocalDate fechaInicioHistorico,
        LocalDate fechaFinHistorico,
        List<Map<String, Object>> historico,
        DashboardTesoreriaResumenDTO resumenEjecutivo
) {}
