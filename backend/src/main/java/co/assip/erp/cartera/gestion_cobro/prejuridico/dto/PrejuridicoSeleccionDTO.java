package co.assip.erp.cartera.gestion_cobro.prejuridico.dto;

import co.assip.erp.cartera.gestion_cobro.prejuridico.PrejuridicoService;

public record PrejuridicoSeleccionDTO(long credito, long persona, String pagare) {

    public PrejuridicoService.Seleccion aSeleccion() {
        return new PrejuridicoService.Seleccion(credito, persona, pagare);
    }
}
