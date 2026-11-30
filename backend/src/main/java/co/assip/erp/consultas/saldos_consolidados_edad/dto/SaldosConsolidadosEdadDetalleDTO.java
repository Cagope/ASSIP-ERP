package co.assip.erp.consultas.saldos_consolidados_edad.dto;

import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;

public record SaldosConsolidadosEdadDetalleDTO(String documento, String nombreCompleto, String tipoPersona, String genero, LocalDate fechaNacimiento, Integer edad, BigDecimal aportes, BigDecimal demasAhorros, BigDecimal cdats, BigDecimal cartera, Integer idAgencia, String codigoAgencia, String nombreAgencia, String municipio, String direccion, String telefono, String celular, String correo, java.util.Map<String, BigDecimal> saldosPorForma) {}
