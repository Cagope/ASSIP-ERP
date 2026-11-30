package co.assip.erp.depositos.informes.tac.novedades_titulos.dto;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;
public record NovedadesTitulosTacRequestDTO(Integer agencia, LocalDate fechaInicial, LocalDate fechaFinal, String tipo) {}
