package co.assip.erp.cartera.gestion_cobro.informes.por_funcionario.dto;

import java.util.List;
import java.util.Map;

public record GestionesPorFuncionarioResumenDTO(
        Map<String, Object> indicadores,
        List<Map<String, Object>> porFuncionario,
        List<Map<String, Object>> porAgenciaGestion,
        List<Map<String, Object>> detalle) {
}
