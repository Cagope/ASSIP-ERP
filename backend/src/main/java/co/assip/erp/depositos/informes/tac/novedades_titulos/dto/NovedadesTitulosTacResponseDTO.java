package co.assip.erp.depositos.informes.tac.novedades_titulos.dto;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;
public record NovedadesTitulosTacResponseDTO(LocalDate fechaInicial, LocalDate fechaFinal, String tipo, List<NovedadesTitulosTacAgenciaDTO> agencias, NovedadesTitulosTacResumenDTO resumen, List<NovedadesTitulosTacDetalleDTO> detalle, List<NovedadesTitulosTacGrupoDTO> grupos) {}
