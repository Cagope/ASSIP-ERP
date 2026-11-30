package co.assip.erp.contabilidad.informes.libro_registro_social.dto;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;
public record LibroRegistroSocialResumenDTO(long registros, long conSaldo, long sinSaldo, BigDecimal saldoTotal) {}
