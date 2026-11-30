package co.assip.erp.cartera.informes.vencimientos.dto;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
public record CarteraVencimientosResponseDTO(LocalDate desde, LocalDate hasta, int anoReferencia,
        List<Map<String,Object>> detalle, List<Map<String,Object>> referencia) {}
