package co.assip.erp.contabilidad.dian.herramientas.auxiliarresumido.dto;

import java.time.LocalDate;

public record AuxiliarResumidoRequestDTO(
        Integer idAgencia,
        LocalDate desde,
        LocalDate hasta,
        String cuentaDesde,
        String cuentaHasta,
        String documento,
        String modalidad
 ) {
    public boolean detallado() {
        return "DETALLADO".equals(modalidad);
    }
}
