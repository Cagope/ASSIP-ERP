package co.assip.erp.oficial_cumplimiento.uiaf.productos.dto;

public record ProductoTitularUiafDTO(
        long csc,
        String producto,
        String tipoProducto,
        String rol,
        String tipoId,
        String documento,
        String dv,
        String nombres,
        String apellidos,
        String razonSocial
) {}
