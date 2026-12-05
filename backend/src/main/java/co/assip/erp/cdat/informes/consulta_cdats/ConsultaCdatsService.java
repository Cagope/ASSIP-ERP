package co.assip.erp.cdat.informes.consulta_cdats;

import co.assip.erp.seguridad.sesion.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ConsultaCdatsService {

    private final ConsultaCdatsRepository repository;

    public List<Map<String, Object>> consultarCdats(
            String documento,
            String nombres,
            String primerApellido,
            String segundoApellido,
            String codigoCdat
    ) {

        return repository.consultarCdats(
                documento,
                nombres,
                primerApellido,
                segundoApellido,
                codigoCdat
        );
    }

    public List<Map<String, Object>> consultarExtracto(
            long idCuentaCdat,
            LocalDate fechaInicial,
            LocalDate fechaFinal
    ) {
        if (fechaInicial.isAfter(fechaFinal)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rango de fechas inválido");
        }
        var cuentas = repository.buscarParaPdf(idCuentaCdat);
        if (cuentas.size() != 1) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "CDAT no encontrado");
        }
        var cuenta = cuentas.get(0);
        int agencia = ((Number) cuenta.get("id_agencia")).intValue();
        if (!SecurityUtils.perteneceA(agencia)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Agencia no autorizada");
        }
        return repository.consultarExtracto(idCuentaCdat, fechaInicial, fechaFinal);
    }

    public String codigoCdat(long idCuentaCdat) {
        return String.valueOf(repository.buscarParaPdf(idCuentaCdat).get(0).get("codigo_cdat"));
    }
}
