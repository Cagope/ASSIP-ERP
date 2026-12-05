package co.assip.erp.contabilidad.dian.exogena.formato1010v9.dto;

import java.math.BigDecimal;

public record Formato1010V9FilaDTO(
    String tipoDocumento,
    String documento,
    String dv,
    String primerApellido,
    String segundoApellido,
    String primerNombre,
    String segundoNombre,
    String razonSocial,
    String direccion,
    String departamento,
    String ciudad,
    String pais,
    BigDecimal valorAportes,
    BigDecimal primaColocacion,
    BigDecimal participacion,
    int porcentajeParticipacion,
    String posicionesDecimales
) {}
