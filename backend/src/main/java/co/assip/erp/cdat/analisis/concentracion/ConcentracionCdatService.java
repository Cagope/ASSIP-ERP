package co.assip.erp.cdat.analisis.concentracion;

import co.assip.erp.cdat.analisis.concentracion.dto.ConcentracionCdatDepositanteDTO;
import co.assip.erp.cdat.analisis.concentracion.dto.ConcentracionCdatDetalleDTO;
import co.assip.erp.cdat.analisis.concentracion.dto.ConcentracionCdatResumenDTO;
import org.springframework.stereotype.Service;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ConcentracionCdatService {

    private final ConcentracionCdatRepository repository;

    public ConcentracionCdatService(
            ConcentracionCdatRepository repository
    ) {
        this.repository = repository;
    }

    // =========================================================
    // CORTES
    // =========================================================

    public List<LocalDate> listarCortes() {
        return repository.cortes(agenciasAutorizadas(null));
    }

    // =========================================================
    // RESUMEN
    // =========================================================

    public ConcentracionCdatResumenDTO consultarResumen(
            LocalDate fechaCorte,
            Integer idAgencia,
            boolean actual
    ) {
        List<Integer> agencias = agenciasAutorizadas(idAgencia);
        LocalDate corte = actual
                ? LocalDate.now(java.time.ZoneId.of("America/Bogota"))
                : resolverCorte(fechaCorte, agencias);

        return repository.resumen(
                corte,
                agencias,
                actual
        );
    }

    // =========================================================
    // RANKING
    // =========================================================

    public List<ConcentracionCdatDepositanteDTO> consultarRanking(
            LocalDate fechaCorte,
            Integer idAgencia,
            boolean actual
    ) {
        List<Integer> agencias = agenciasAutorizadas(idAgencia);
        LocalDate corte = actual
                ? LocalDate.now(java.time.ZoneId.of("America/Bogota"))
                : resolverCorte(fechaCorte, agencias);

        return repository.ranking(
                corte,
                agencias,
                actual
        );
    }

    // =========================================================
    // DETALLE DEL DEPOSITANTE
    // =========================================================

    public List<ConcentracionCdatDetalleDTO> consultarDetalle(
            LocalDate fechaCorte,
            Long idDatosPersonal,
            Integer idAgencia,
            boolean actual
    ) {
        if (idDatosPersonal == null || idDatosPersonal <= 0) {
            throw new IllegalArgumentException(
                    "El id del depositante es obligatorio."
            );
        }

        List<Integer> agencias = agenciasAutorizadas(idAgencia);
        LocalDate corte = actual
                ? LocalDate.now(java.time.ZoneId.of("America/Bogota"))
                : resolverCorte(fechaCorte, agencias);

        return repository.detalle(
                corte,
                idDatosPersonal,
                agencias,
                actual
        );
    }

    // =========================================================
    // RESOLUCIÓN Y VALIDACIÓN DEL CORTE
    // =========================================================

    private List<Integer> agenciasAutorizadas(Integer idAgencia) {
        List<Integer> autorizadas = SecurityUtils.getAgencias().stream().distinct().toList();
        if (autorizadas.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "El usuario no tiene agencias autorizadas.");
        }
        if (idAgencia == null) {
            return autorizadas;
        }
        if (!autorizadas.contains(idAgencia)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Agencia no autorizada.");
        }
        return List.of(idAgencia);
    }

    private LocalDate resolverCorte(LocalDate fechaCorte, List<Integer> agencias) {
        LocalDate corte = fechaCorte;
        if (corte == null) {
            corte = repository.cortes(agencias).stream()
                    .filter(fecha -> repository.agenciasConCierre(fecha, agencias)
                            .containsAll(agencias))
                    .findFirst().orElse(null);
        }
        if (corte == null || !repository.agenciasConCierre(corte, agencias)
                .containsAll(agencias)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No existe un cierre completo de CDAT para todas las agencias seleccionadas.");
        }
        return corte;
    }
}
