package co.assip.erp.cartera.informes.movimientos_costas_judiciales.dto;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
public record CarteraMovimientosCostasJudicialesResponseDTO(LocalDate desde, LocalDate hasta, List<Map<String,Object>> detalle) {}
