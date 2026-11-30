package co.assip.erp.contabilidad.informes.libro_registro_social.dto;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;
public record LibroRegistroSocialDetalleDTO(Integer idCuenta, String agencia, String codigo, String documento, String nombre, String domicilio, LocalDate fechaIngreso, LocalDate fechaRetiro, BigDecimal saldo) {}
