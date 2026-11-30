package co.assip.erp.sarlaft.informes.asociados_desactualizados_cartera;

import co.assip.erp.sarlaft.informes.asociados_desactualizados_cartera.dto.InformeAsociadosDesactualizadosCarteraDTO;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class AsociadosDesactualizadosCarteraService {
    private final AsociadosDesactualizadosCarteraRepository repository;

    public AsociadosDesactualizadosCarteraService(AsociadosDesactualizadosCarteraRepository repository) {
        this.repository = repository;
    }

    public List<InformeAsociadosDesactualizadosCarteraDTO> consultar(Map<String, Object> filtros) {
        LocalDate corte = LocalDate.now();
        if (filtros != null && filtros.get("fechaCorte") != null
                && !filtros.get("fechaCorte").toString().isBlank()) {
            corte = LocalDate.parse(filtros.get("fechaCorte").toString());
        }
        if (!corte.equals(LocalDate.now())) {
            throw new IllegalArgumentException("Este informe solo admite la fecha actual.");
        }
        List<InformeAsociadosDesactualizadosCarteraDTO> registros = repository.consultar(corte, co.assip.erp.seguridad.sesion.SecurityUtils.getAgencias());
        String estado = filtros == null ? "" : String.valueOf(filtros.getOrDefault("estado", ""));
        if (List.of("ACTUALIZADO", "DESACTUALIZADO", "SIN_FECHA", "SIN_HISTORIAL").contains(estado)) {
            String seleccionado = estado;
            return registros.stream().filter(r -> seleccionado.equals(r.estado)).toList();
        }
        return registros;
    }
}
