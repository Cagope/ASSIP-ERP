package co.assip.erp.tesoreria.informes.operaciones_pendientes.dto;

public record OperacionesPendientesFiltrosDTO(
    Integer agencia, String modulo, String proceso, String naturaleza,
    String estado, String antiguedad, String tercero, String funcionario
) {}
