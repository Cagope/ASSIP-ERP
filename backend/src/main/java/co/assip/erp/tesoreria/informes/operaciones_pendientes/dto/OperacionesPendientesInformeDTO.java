package co.assip.erp.tesoreria.informes.operaciones_pendientes.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record OperacionesPendientesInformeDTO(
    LocalDate fechaConsulta,
    List<OperacionesPendientesDetalleDTO> filas,
    OperacionesPendientesResumenDTO resumen,
    Map<String, OperacionesPendientesResumenDTO> porAgencia,
    Map<String, OperacionesPendientesResumenDTO> porModulo,
    Map<String, OperacionesPendientesResumenDTO> porProceso,
    Map<String, OperacionesPendientesResumenDTO> porAntiguedad
) {}
