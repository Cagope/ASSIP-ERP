package co.assip.erp.cdat.informes.estadisticos_cdat;

import co.assip.erp.cdat.informes.estadisticos_cdat.dto.EstadisticosCdatRequestDTO;
import co.assip.erp.cdat.informes.estadisticos_cdat.dto.EstadisticosCdatResponseDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;

import co.assip.erp.cdat.informes.estadisticos_cdat.dto.EstadisticosCdatDetalleDTO;
import co.assip.erp.cdat.informes.estadisticos_cdat.dto.EstadisticosCdatDetalleRequestDTO;

import java.util.List;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class EstadisticosCdatService {

    private final EstadisticosCdatRepository repository;

    public EstadisticosCdatResponseDTO consultar(
            EstadisticosCdatRequestDTO request
    ) {

        LocalDate fechaCorte = fecha(request.isActual(), request.getFechaCorteActual());
        List<Integer> agencias = validar(fechaCorte, request.isActual());

        return EstadisticosCdatResponseDTO.builder()
                .resumen(repository.obtenerResumen(fechaCorte, request.isActual(), agencias))
                .rangos(repository.obtenerRangos(fechaCorte, request.isActual(), agencias))
                .amortizacion(repository.obtenerAmortizacion(fechaCorte, request.isActual(), agencias))
                .plazos(repository.obtenerPlazos(fechaCorte, request.isActual(), agencias))
                .plazosDetalle(repository.obtenerPlazosDetalle(fechaCorte, request.isActual(), agencias))
                .tasas(repository.obtenerTasas(fechaCorte, request.isActual(), agencias))
                .tasasDetalle(repository.obtenerTasasDetalle(fechaCorte, request.isActual(), agencias))
                .build();
    }

    public List<EstadisticosCdatDetalleDTO> detalle(
            EstadisticosCdatDetalleRequestDTO request
    ) {

        LocalDate fechaCorte = fecha(request.isActual(), request.getFechaCorte());
        List<Integer> agencias = validar(fechaCorte, request.isActual());

        return repository.obtenerDetalle(
                fechaCorte, request.isActual(), agencias,
                request.getTipoBloque(),
                request.getConcepto()
        );
    }
    private LocalDate fecha(boolean actual, String valor) {
        if (actual) return LocalDate.now(java.time.ZoneId.of("America/Bogota"));
        try {
            LocalDate fecha = LocalDate.parse(valor);
            if (fecha.getDayOfMonth() == fecha.lengthOfMonth() && !fecha.isAfter(LocalDate.now())) return fecha;
        } catch (RuntimeException ignored) { }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Seleccione un corte mensual válido.");
    }

    private List<Integer> validar(LocalDate fecha, boolean actual) {
        List<Integer> agencias = SecurityUtils.getAgencias().stream().distinct().toList();
        if (agencias.isEmpty()) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Sin agencias autorizadas.");
        if (!actual && !repository.agenciasConCierre(fecha, agencias).containsAll(agencias)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No existe cierre completo para todas las agencias autorizadas.");
        }
        return agencias;
    }
}
