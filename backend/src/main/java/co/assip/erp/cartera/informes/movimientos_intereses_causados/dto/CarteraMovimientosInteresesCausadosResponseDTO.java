package co.assip.erp.cartera.informes.movimientos_intereses_causados.dto;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
public record CarteraMovimientosInteresesCausadosResponseDTO(LocalDate desde, LocalDate hasta, List<Map<String,Object>> detalle) {}
