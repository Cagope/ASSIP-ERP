package co.assip.erp.tesoreria.analisis.dashboard.dto;

import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.Map;
import co.assip.erp.tesoreria.informes.disponibilidad.dto.DisponibilidadRecursosResponseDTO;
import co.assip.erp.tesoreria.informes.cheques_caja.dto.ChequesCajaResumenDTO;
import co.assip.erp.tesoreria.informes.operaciones_pendientes.dto.OperacionesPendientesResumenDTO;

import co.assip.erp.tesoreria.informes.fondoliquidez.dto.FondoLiquidezResponseDTO;
import co.assip.erp.tesoreria.informes.concentracionbancaria.dto.ConcentracionBancariaResponseDTO;
import co.assip.erp.tesoreria.informes.saldospromedios.dto.SaldosPromediosResponseDTO;
import co.assip.erp.tesoreria.informes.operaciones_pendientes.dto.OperacionesPendientesInformeDTO;
import co.assip.erp.tesoreria.informes.cheques_caja.dto.ChequesCajaResponseDTO;
import co.assip.erp.tesoreria.informes.limites_efectivo.dto.LimitesEfectivoInformeDTO;
import co.assip.erp.tesoreria.informes.sobrantes_faltantes.dto.InformeDTO;

/** Los bloques sin autorización se devuelven como null, nunca como cero. */
public record DashboardTesoreriaResumenDTO(
        BigDecimal recursosDisponibles,
        String estadoDisponibilidad,
        BigDecimal fondoLiquidez,
        String estadoFondoLiquidez,
        OperacionesPendientesResumenDTO operacionesPendientes,
        Long pendientesMayoresSieteDias,
        ChequesCajaResumenDTO cheques,
        Map<String, Object> limitesEfectivo,
        LocalDate fechaLimites,
        LocalDate fechaInicialNovedades,
        LocalDate fechaFinalNovedades,
        BigDecimal sobrantes,
        BigDecimal faltantes,
        Long cantidadNovedades,
        DisponibilidadRecursosResponseDTO disponibilidad,
        FondoLiquidezResponseDTO detalleFondo,
        ConcentracionBancariaResponseDTO concentracion,
        SaldosPromediosResponseDTO promedios,
        OperacionesPendientesInformeDTO detallePendientes,
        ChequesCajaResponseDTO detalleCheques,
        LimitesEfectivoInformeDTO detalleLimites,
        InformeDTO detalleNovedades,
        String avisoPromedios
) {}
