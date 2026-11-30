package co.assip.erp.consultas.saldos_consolidados_edad.dto;

import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;

public record SaldosConsolidadosEdadRequestDTO(int anio, int mes, Integer idAgencia) {}
