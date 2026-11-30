package co.assip.erp.cartera.informes.cancelados.dto;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
public record CarteraCanceladosResponseDTO(LocalDate desde, LocalDate hasta, int anoReferencia,
        List<Map<String,Object>> detalle, List<Map<String,Object>> referencia) {}
