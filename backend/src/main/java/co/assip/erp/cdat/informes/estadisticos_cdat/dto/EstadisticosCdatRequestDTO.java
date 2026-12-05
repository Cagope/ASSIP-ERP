package co.assip.erp.cdat.informes.estadisticos_cdat.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class EstadisticosCdatRequestDTO {

    private boolean actual;

    private String fechaCorteActual;

    private String fechaCorteAnterior;
}