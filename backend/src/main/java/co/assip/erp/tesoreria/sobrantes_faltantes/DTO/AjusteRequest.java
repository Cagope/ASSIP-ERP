package co.assip.erp.tesoreria.sobrantes_faltantes.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AjusteRequest(Integer idAgencia, Long idCaja, Long idProvision,
        LocalDate fechaContable, Tipo tipo, Integer idCuentaContrapartida,
        Integer idDatosPersonal, BigDecimal valor, String concepto) {
    public enum Tipo { SOBRANTE, FALTANTE }
}
