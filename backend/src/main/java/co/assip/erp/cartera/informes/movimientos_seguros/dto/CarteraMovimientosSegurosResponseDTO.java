package co.assip.erp.cartera.informes.movimientos_seguros.dto;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
public record CarteraMovimientosSegurosResponseDTO(LocalDate desde, LocalDate hasta, List<Map<String,Object>> detalle) {}
