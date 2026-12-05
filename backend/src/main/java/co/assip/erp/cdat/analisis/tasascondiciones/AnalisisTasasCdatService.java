package co.assip.erp.cdat.analisis.tasascondiciones;

import co.assip.erp.cdat.analisis.tasascondiciones.dto.AnalisisTasasCdatCondicionDTO;
import co.assip.erp.cdat.analisis.tasascondiciones.dto.AnalisisTasasCdatCorteDTO;
import co.assip.erp.cdat.analisis.tasascondiciones.dto.AnalisisTasasCdatDetalleDTO;
import co.assip.erp.cdat.analisis.tasascondiciones.dto.AnalisisTasasCdatRangoSaldoDTO;
import co.assip.erp.cdat.analisis.tasascondiciones.dto.AnalisisTasasCdatResumenDTO;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class AnalisisTasasCdatService {

    private final AnalisisTasasCdatRepository repository;

    public AnalisisTasasCdatService(
            AnalisisTasasCdatRepository repository
    ) {
        this.repository = repository;
    }


    // =========================================================
    // CORTES DISPONIBLES
    // =========================================================

    public List<AnalisisTasasCdatCorteDTO> listarCortes() {

        return repository.listarCortes(agenciasAutorizadas(null));
    }


    // =========================================================
    // RESUMEN
    // =========================================================

    public AnalisisTasasCdatResumenDTO obtenerResumen(
            LocalDate fechaCorte,
            boolean actual,
            Integer idAgencia,
            Integer plazoMeses,
            String amortizacion,
            String rangoSaldo
    ) {

        List<Integer> agencias = agenciasAutorizadas(idAgencia);
        if (!actual) {
            validarFechaCorte(fechaCorte, agencias);
        }

        return repository.obtenerResumen(
                actual ? null : fechaCorte,
                agencias,
                normalizarId(plazoMeses),
                normalizarTexto(amortizacion),
                normalizarTexto(rangoSaldo)
        );
    }


    // =========================================================
    // CONDICIONES DE CAPTACIÓN
    // =========================================================

    public List<AnalisisTasasCdatCondicionDTO> obtenerCondiciones(
            LocalDate fechaCorte,
            boolean actual,
            Integer idAgencia,
            Integer plazoMeses,
            String amortizacion,
            String rangoSaldo
    ) {

        List<Integer> agencias = agenciasAutorizadas(idAgencia);
        if (!actual) {
            validarFechaCorte(fechaCorte, agencias);
        }

        return repository.obtenerCondiciones(
                actual ? null : fechaCorte,
                agencias,
                normalizarId(plazoMeses),
                normalizarTexto(amortizacion),
                normalizarTexto(rangoSaldo)
        );
    }


    // =========================================================
    // RANGOS DE SALDO
    // =========================================================

    public List<AnalisisTasasCdatRangoSaldoDTO> obtenerRangosSaldo(
            LocalDate fechaCorte,
            boolean actual,
            Integer idAgencia,
            Integer plazoMeses,
            String amortizacion,
            String rangoSaldo
    ) {

        List<Integer> agencias = agenciasAutorizadas(idAgencia);
        if (!actual) {
            validarFechaCorte(fechaCorte, agencias);
        }

        return repository.obtenerRangosSaldo(
                actual ? null : fechaCorte,
                agencias,
                normalizarId(plazoMeses),
                normalizarTexto(amortizacion),
                normalizarTexto(rangoSaldo)
        );
    }


    // =========================================================
    // DETALLE
    // =========================================================

    public List<AnalisisTasasCdatDetalleDTO> obtenerDetalle(
            LocalDate fechaCorte,
            boolean actual,
            Integer idAgencia,
            Integer plazoMeses,
            String amortizacion,
            String rangoSaldo
    ) {

        List<Integer> agencias = agenciasAutorizadas(idAgencia);
        if (!actual) {
            validarFechaCorte(fechaCorte, agencias);
        }

        return repository.obtenerDetalle(
                actual ? null : fechaCorte,
                agencias,
                normalizarId(plazoMeses),
                normalizarTexto(amortizacion),
                normalizarTexto(rangoSaldo)
        );
    }


    // =========================================================
    // VALIDACIÓN
    // =========================================================

    private List<Integer> agenciasAutorizadas(Integer idAgencia) {
        List<Integer> autorizadas = SecurityUtils.getAgencias().stream().distinct().toList();
        if (autorizadas.isEmpty() || (idAgencia != null && idAgencia != 0
                && !autorizadas.contains(idAgencia))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Agencia no autorizada.");
        }
        return idAgencia == null || idAgencia == 0 ? autorizadas : List.of(idAgencia);
    }

    private void validarFechaCorte(LocalDate fechaCorte, List<Integer> agencias) {
        if (fechaCorte == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Seleccione un corte mensual.");
        }
        if (!repository.agenciasConCierre(fechaCorte, agencias).containsAll(agencias)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No existe un cierre completo para todas las agencias seleccionadas.");
        }
    }

    // =========================================================
    // NORMALIZACIÓN DE FILTROS
    // =========================================================

    private Integer normalizarId(
            Integer valor
    ) {

        if (valor == null || valor <= 0) {
            return null;
        }

        return valor;
    }


    private String normalizarTexto(
            String valor
    ) {

        if (valor == null) {
            return null;
        }

        String texto = valor.trim();

        if (texto.isEmpty()) {
            return null;
        }

        return texto;
    }
}