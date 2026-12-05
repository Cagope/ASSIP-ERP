package co.assip.erp.cartera.gestion_cobro.preventivo.dto;

public record CobroPreventivoRegistroDTO(
        int registrados,
        int duplicados,
        int sinCelular) {

    public int omitidos() {
        return duplicados + sinCelular;
    }
}
