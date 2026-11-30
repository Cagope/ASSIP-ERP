package co.assip.erp.depositos.informes.tac.verificacion.dto;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;
public record VerificacionTacRequestDTO(Integer agencia, LocalDate fechaCorte) {}
