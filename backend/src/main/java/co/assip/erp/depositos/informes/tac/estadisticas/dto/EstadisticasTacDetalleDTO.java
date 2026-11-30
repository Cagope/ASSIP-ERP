package co.assip.erp.depositos.informes.tac.estadisticas.dto;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;
public record EstadisticasTacDetalleDTO(String agencia, String cuenta, String documento, String titular, String estado, Integer plazo, BigDecimal corto, BigDecimal largo, String direccion, String telefono, String correo, java.time.LocalDate fechaInicial, java.time.LocalDate fechaFinal, BigDecimal cuota, Long cuotasPagadas, Long cuotasEsperadas, Long cuotasVencidas, BigDecimal valorFaltante, LocalDate ultimoMovimiento) {}
