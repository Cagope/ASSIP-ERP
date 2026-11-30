package co.assip.erp.depositos.informes.tac.saldos.dto;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;
public record SaldosTacDetalleDTO(String agencia, String cuenta, String documento, String titular, String estado, Integer plazo, BigDecimal corto, BigDecimal largo) {}
