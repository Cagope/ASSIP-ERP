package co.assip.erp.depositos.informes.tac.estadisticas.dto;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;
public record EstadisticasTacRequestDTO(Integer agencia, LocalDate fechaCorte) {}
