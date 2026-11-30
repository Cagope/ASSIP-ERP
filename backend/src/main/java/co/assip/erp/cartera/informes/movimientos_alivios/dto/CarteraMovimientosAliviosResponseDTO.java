package co.assip.erp.cartera.informes.movimientos_alivios.dto;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
public record CarteraMovimientosAliviosResponseDTO(LocalDate desde, LocalDate hasta, List<Map<String,Object>> detalle) {}
