package co.assip.erp.tesoreria.informes.limites_efectivo.dto;

import java.time.LocalDate;

public record LimitesEfectivoFiltrosDTO(
        Integer agencia,
        String modalidad,
        LocalDate fecha,
        String tipoCaja,
        String estado
) {}
