package co.assip.erp.depositos.informes.tac.saldos.dto;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;
public record SaldosTacRequestDTO(Integer agencia, LocalDate fechaCorte) {}
