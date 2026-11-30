package co.assip.erp.cajas.informes.movimientos_recaudos_convenios;

import co.assip.erp.cajas.informes.movimientos_recaudos_convenios.dto.*;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MovimientosRecaudosConveniosService {
    private final MovimientosRecaudosConveniosRepository repository;
    private final UsuarioSesionService sesion;

    @Transactional(readOnly = true)
    public List<Map<String, Object>> agencias() {
        sesion.idUsuario();
        return repository.agencias().stream()
            .filter(a -> sesion.perteneceA(((Number) a.get("idAgencia")).intValue()))
            .toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> convenios(Integer idAgencia) {
        if (idAgencia == null) throw new IllegalArgumentException("Seleccione una agencia.");
        sesion.validarAgencia(idAgencia);
        return repository.convenios(idAgencia);
    }

    @Transactional(readOnly = true)
    public MovimientosRecaudosConveniosResultadoDTO consultar(MovimientosRecaudosConveniosRequestDTO request) {
        if (request == null || request.getIdAgencia() == null || request.getFechaDesde() == null
                || request.getFechaHasta() == null) {
            throw new IllegalArgumentException("Agencia y rango de fechas son obligatorios.");
        }
        if (request.getFechaDesde().isAfter(request.getFechaHasta())) {
            throw new IllegalArgumentException("La fecha inicial no puede superar la fecha final.");
        }
        sesion.validarAgencia(request.getIdAgencia());
        if (request.getIdConvenio() != null &&
                !repository.convenioPertenece(request.getIdAgencia(), request.getIdConvenio())) {
            throw new IllegalArgumentException("El convenio no pertenece a la agencia seleccionada.");
        }
        List<MovimientosRecaudosConveniosItemDTO> items = repository.listar(
            request.getIdAgencia(), request.getFechaDesde(), request.getFechaHasta(), request.getIdConvenio());
        BigDecimal total = BigDecimal.ZERO, procesado = BigDecimal.ZERO, recibido = BigDecimal.ZERO;
        int cantidadProcesados = 0, cantidadRecibidos = 0;
        for (MovimientosRecaudosConveniosItemDTO item : items) {
            BigDecimal valor = item.getValorRecaudo() == null ? BigDecimal.ZERO : item.getValorRecaudo();
            total = total.add(valor);
            if ("PROCESADO".equalsIgnoreCase(item.getEstadoRecaudo())) {
                procesado = procesado.add(valor);
                cantidadProcesados++;
            } else if ("RECIBIDO".equalsIgnoreCase(item.getEstadoRecaudo())) {
                recibido = recibido.add(valor);
                cantidadRecibidos++;
            }
        }
        return MovimientosRecaudosConveniosResultadoDTO.builder()
            .items(items).cantidadRecaudos(items.size())
            .cantidadProcesados(cantidadProcesados).cantidadRecibidos(cantidadRecibidos)
            .valorTotal(total).valorProcesado(procesado).valorRecibido(recibido).build();
    }
}
