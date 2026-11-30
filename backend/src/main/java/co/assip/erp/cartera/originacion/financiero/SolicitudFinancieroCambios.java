package co.assip.erp.cartera.originacion.financiero;

import co.assip.erp.cartera.originacion.financiero.dto.SolicitudFinancieroDetalleDTO;
import co.assip.erp.cartera.originacion.financiero.dto.SolicitudFinancieroGuardarRequestDTO;

import java.beans.IntrospectionException;
import java.beans.Introspector;
import java.beans.PropertyDescriptor;
import java.lang.reflect.InvocationTargetException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Compara únicamente los campos editables, no fechas ni totales calculados. */
final class SolicitudFinancieroCambios {

    private SolicitudFinancieroCambios() {
    }

    private static final String[] CAMPOS = {
            "codigoOcupacion", "codigoSectorEconomico", "codigoActividadSes",
            "codigoActividadDian", "valorSalario", "valorPension",
            "ingresoIndependiente", "ingresosArriendo", "ingresosComisiones",
            "otrosIngresos", "comentarioOtrosIngresos", "egresosFamiliares",
            "egresosArriendo", "egresosCredito", "otrosEgresos",
            "comentarioOtrosEgresos", "declaraRenta", "anioDeclaracion",
            "fechaPresentacionDeclaracion", "ingresosOperacionales",
            "ingresosNoOperacionales", "costos", "gastosOperacionales",
            "gastosFinancieros", "otrosGastos", "activoCorriente",
            "pasivoCorriente", "utilidadOperacional", "utilidadNeta",
            "totalActivos", "totalPasivos", "origenFondos",
            "relacionFinanciera", "deudaRelacionFinanciera"
    };

    static boolean coincideConRequest(
            SolicitudFinancieroGuardarRequestDTO request,
            SolicitudFinancieroDetalleDTO actual
    ) {
        for (String campo : CAMPOS) {
            if (!iguales(leer(request, campo), leer(actual, campo))) {
                return false;
            }
        }
        return true;
    }

    static String describirCambios(
            SolicitudFinancieroDetalleDTO anterior,
            SolicitudFinancieroDetalleDTO actual
    ) {
        if (anterior == null || anterior.getIdSolicitudDeudorFinanciero() == null) {
            return "";
        }
        List<String> cambios = new ArrayList<>();
        for (String campo : CAMPOS) {
            Object previo = leer(anterior, campo);
            Object nuevo = leer(actual, campo);
            if (!iguales(previo, nuevo)) {
                cambios.add(campo + " [" + mostrar(previo) + " -> " + mostrar(nuevo) + "]");
            }
        }
        // Evitar superar límites de longitud de la columna de auditoría.
        String resumen = String.join("; ", cambios);
        return resumen.length() > 1800 ? resumen.substring(0, 1797) + "..." : resumen;
    }

    private static Object leer(Object bean, String nombre) {
        try {
            for (PropertyDescriptor descriptor : Introspector.getBeanInfo(bean.getClass()).getPropertyDescriptors()) {
                if (descriptor.getName().equals(nombre) && descriptor.getReadMethod() != null) {
                    return descriptor.getReadMethod().invoke(bean);
                }
            }
            throw new IllegalStateException("Campo financiero no encontrado: " + nombre);
        } catch (IntrospectionException | IllegalAccessException | InvocationTargetException ex) {
            throw new IllegalStateException("No fue posible comparar el campo " + nombre, ex);
        }
    }

    private static boolean iguales(Object a, Object b) {
        if (a instanceof BigDecimal x && b instanceof BigDecimal y) {
            return x.compareTo(y) == 0;
        }
        if (a instanceof String || b instanceof String) {
            return Objects.equals(normalizar(a), normalizar(b));
        }
        return Objects.equals(a, b);
    }

    private static String normalizar(Object valor) {
        if (valor == null) return "";
        return valor.toString().trim();
    }

    private static String mostrar(Object valor) {
        if (valor == null || (valor instanceof String && normalizar(valor).isEmpty())) {
            return "(vacío)";
        }
        return valor.toString().replace(';', ',').replace('\n', ' ').replace('\r', ' ');
    }
}
