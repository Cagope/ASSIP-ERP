package co.assip.erp.nomina.empleados.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmpleadoDTO {

    private Integer idEmpleado;
    private Integer idAgencia;
    private Integer idDatosPersonal;
    private Boolean activo;

    // Datos de consulta; no se requieren al crear o editar.
    private String documento;
    private String nombres;
    private String primerApellido;
    private String segundoApellido;
}
