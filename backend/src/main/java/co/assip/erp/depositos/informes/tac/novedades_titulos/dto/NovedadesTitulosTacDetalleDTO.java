package co.assip.erp.depositos.informes.tac.novedades_titulos.dto;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;
public record NovedadesTitulosTacDetalleDTO(String agencia, String cuenta, String documento, String titular, String estado, Integer plazo, BigDecimal corto, BigDecimal largo, LocalDate fechaInicial, LocalDate fechaFinal, LocalDate fechaRetiro) {}
