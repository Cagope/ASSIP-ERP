package co.assip.erp.contabilidad.dian.exogena.formato1020v7.dto;

public record Formato1020V7RequestDTO(
    Integer idAgencia, Integer anio, Integer mes,
    String version
) {}
