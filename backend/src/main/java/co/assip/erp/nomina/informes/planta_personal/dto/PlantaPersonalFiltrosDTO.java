package co.assip.erp.nomina.informes.planta_personal.dto;

public record PlantaPersonalFiltrosDTO(
        Integer idAgencia, Integer idSeccion, Integer idCargo,
        Integer idTipoContrato, String estado) {
}
