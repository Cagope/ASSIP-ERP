package co.assip.erp.depositos.informes.datos_basicos_asociados;
import org.springframework.stereotype.Service;
import java.util.*;
import java.math.BigDecimal;
@Service
public class DatosBasicosAsociadosService {
    private final DatosBasicosAsociadosRepository repository;
    public DatosBasicosAsociadosService(DatosBasicosAsociadosRepository repository) { this.repository = repository; }
    public List<Map<String, Object>> listarFormasAhorro(List<Integer> agencias) {
        return repository.listarFormasAhorro(agencias);
    }

    public Map<String,Object> consultar(String fecha, String agencia, String forma, String tipoPersona, List<Integer> agencias) {
        var cuentas = repository.consultar(fecha, agencia, forma, tipoPersona, agencias);
        Map<Object,Map<String,Object>> personas = new LinkedHashMap<>();
        BigDecimal total = BigDecimal.ZERO;
        BigDecimal aportes = BigDecimal.ZERO;
        BigDecimal otros = BigDecimal.ZERO;
        for (var cuenta : cuentas) {
            BigDecimal saldo = (BigDecimal) cuenta.get("saldo_corte");
            total = total.add(saldo);
            boolean esAporte = "01".equals(cuenta.get("codigo_forma"));
            if (esAporte) {
                aportes = aportes.add(saldo);
            } else {
                otros = otros.add(saldo);
            }
            var persona = personas.computeIfAbsent(cuenta.get("id_datos_personal"), id -> {
                Map<String,Object> m = new LinkedHashMap<>();
                for (String campo : List.of("documento","tipo_persona","tipo_documento","nombres","primer_apellido","segundo_apellido","fecha_documento","fecha_nacimiento","fecha_apertura","fecha_actualizacion","cabeza_familia","estrato_social","numero_hijos","personas_a_cargo","codigo_actividad_ses","codigo_actividad_dian","barrio","telefono","celular_uno","celular_dos","correo_personal","valor_salario","valor_pension","ingresos_arriendo","ingresos_comisiones","otros_ingresos","egresos_familiares","egresos_arriendo","egresos_credito","otros_egresos","total_activos","total_pasivos","nombre_empresa","telefono_empresa","celular_empresa","correo_empresa","fecha_vinculacion","recibe_llamadas","recibe_msm","recibe_emails","recibe_cartas","recibe_redes_sociales")) m.put(campo, cuenta.get(campo));
                m.put("saldo_corte", BigDecimal.ZERO);
                m.put("saldo_aportes", BigDecimal.ZERO);
                m.put("saldo_otros_depositos", BigDecimal.ZERO);
                m.put("cantidad_cuentas", 0);
                return m;
            });
            persona.put("saldo_corte", ((BigDecimal) persona.get("saldo_corte")).add(saldo));
            String campoSaldo = esAporte ? "saldo_aportes" : "saldo_otros_depositos";
            persona.put(campoSaldo, ((BigDecimal) persona.get(campoSaldo)).add(saldo));
            persona.put("cantidad_cuentas", (Integer) persona.get("cantidad_cuentas") + 1);
        }
        return Map.of("items", personas.values(), "cuentas", cuentas, "resumen", Map.of("personas", personas.size(), "cuentas", cuentas.size(), "saldo", total, "saldo_aportes", aportes, "saldo_otros_depositos", otros));
    }
}
