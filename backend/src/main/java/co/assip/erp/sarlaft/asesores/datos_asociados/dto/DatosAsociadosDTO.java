package co.assip.erp.sarlaft.asesores.datos_asociados.dto;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

public class DatosAsociadosDTO {
    private final Object[] columnas;
    private final String generoResumen;

    public String generoResumen() {
        return generoResumen;
    }

    public DatosAsociadosDTO(ResultSet r) throws SQLException {
            String tipo = r.getString("tipo_persona");
            boolean juridica = "2".equals(tipo);
            String nombres = r.getString("nombres");
            String codigo = r.getString("codigo_genero");
            String nombre = r.getString("nombre_genero");
            String normalizado = (nombre == null ? "" : nombre.trim()).toUpperCase(java.util.Locale.ROOT);
            String codigoNormalizado = (codigo == null ? "" : codigo.trim()).toUpperCase(java.util.Locale.ROOT);
            if ("M".equals(codigoNormalizado) || "MASCULINO".equals(normalizado) || "HOMBRE".equals(normalizado)) {
                generoResumen = "M";
            } else if ("F".equals(codigoNormalizado) || "FEMENINO".equals(normalizado) || "MUJER".equals(normalizado)) {
                generoResumen = "F";
            } else {
                generoResumen = "SIN_CLASIFICAR";
            }
            columnas = new Object[] {
                r.getString("documento"), r.getString("primer_apellido"),
                r.getString("segundo_apellido"), juridica ? "" : nombres,
                juridica ? nombres : "", juridica ? "JURIDICA" : "NATURAL",
                r.getString("nombre_agencia"), r.getObject("edad"),
                Boolean.TRUE.equals(r.getObject("asociado_peps")) ? "SI" : "NO",
                r.getString("nombre_ocupacion"), r.getBigDecimal("valor_salario"),
                r.getBigDecimal("otros_ingresos_total"), r.getBigDecimal("egresos_total"),
                r.getBigDecimal("total_activos"), r.getBigDecimal("total_pasivos"),
                r.getString("nombre_tipo_vivienda"), r.getString("nombre_zona"),
                r.getString("direccion_residencia"), r.getString("ciudad_residencia"),
                r.getObject("estrato_social"), r.getString("nombre_escolaridad"),
                r.getString("nombre_estado_civil"), r.getString("nombre_actividad_dian"),
                r.getString("cabeza_familia"), r.getObject("fecha_apertura", LocalDate.class),
                r.getObject("fecha_actualizacion", LocalDate.class)
            };
        }
        public Object[] columnas() { return columnas; }
    }
