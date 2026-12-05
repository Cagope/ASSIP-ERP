package co.assip.erp.consultas.composicion_saldos;

public enum TipoComposicion {
    GENERO("nombre_genero"), ESTRATO("estrato_social"),
    ESCOLARIDAD("nombre_escolaridad"), ESTADO_CIVIL("nombre_estado_civil"),
    OCUPACION("nombre_ocupacion"), SECTOR_ECONOMICO("nombre_sector_economico"),
    MUNICIPIO("ciudad_residencia"), ZONA("nombre_zona"),
    SUBZONA("nombre_sub_zona"), VIVIENDA("nombre_tipo_vivienda"),
    CABEZA_FAMILIA("cabeza_familia"), HIJOS("numero_hijos");

    private final String campo;

    TipoComposicion(String campo) {
        this.campo = campo;
    }

    public String campo() {
        return campo;
    }
}
