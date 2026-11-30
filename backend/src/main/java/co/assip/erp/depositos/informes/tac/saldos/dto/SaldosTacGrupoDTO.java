package co.assip.erp.depositos.informes.tac.saldos.dto;

import java.util.List;

public record SaldosTacGrupoDTO(SaldosTacAgenciaDTO agencia,
    SaldosTacResumenDTO resumen, List<SaldosTacDetalleDTO> detalle) {}
