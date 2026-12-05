package co.assip.erp.cdat.informes.consulta_cdats;

import co.assip.erp.seguridad.sesion.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.Collections;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class ConsultaCdatsRepository {

    private static final int LIMITE_RESULTADOS = 2000;

    private final JdbcTemplate jdbc;

    /**
     * Consulta principal de CDAT.
     *
     * Mantiene como fuente:
     * cdat.vw_cdat_cuentas_total_extendida
     */
    public List<Map<String, Object>> consultarCdats(
            String documento,
            String nombres,
            String primerApellido,
            String segundoApellido,
            String codigoCdat
    ) {

        StringBuilder sql = new StringBuilder("""
                SELECT *
                FROM cdat.vw_cdat_cuentas_total_extendida
                WHERE 1 = 1
                """);

        List<Object> parametros = new ArrayList<>();
        List<Integer> agencias = SecurityUtils.getAgencias();
        if (agencias.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Sin agencias autorizadas");
        }
        sql.append(" AND id_agencia IN (")
                .append(String.join(",", Collections.nCopies(agencias.size(), "?")))
                .append(")");
        parametros.addAll(agencias);

        if (tieneValor(documento)) {
            sql.append("""
                    
                    AND CAST(documento AS TEXT) ILIKE ?
                    """);
            parametros.add("%" + documento.trim() + "%");
        }

        if (tieneValor(nombres)) {
            sql.append("""
                    
                    AND LOWER(nombres) ILIKE LOWER(?)
                    """);
            parametros.add("%" + nombres.trim() + "%");
        }

        if (tieneValor(primerApellido)) {
            sql.append("""
                    
                    AND LOWER(primer_apellido) ILIKE LOWER(?)
                    """);
            parametros.add("%" + primerApellido.trim() + "%");
        }

        if (tieneValor(segundoApellido)) {
            sql.append("""
                    
                    AND LOWER(segundo_apellido) ILIKE LOWER(?)
                    """);
            parametros.add("%" + segundoApellido.trim() + "%");
        }

        if (tieneValor(codigoCdat)) {
            sql.append("""
                    
                    AND CAST(codigo_cdat AS TEXT) ILIKE ?
                    """);
            parametros.add("%" + codigoCdat.trim() + "%");
        }

        sql.append("""
                
                ORDER BY 1 DESC
                LIMIT ?
                """);

        parametros.add(LIMITE_RESULTADOS);

        return jdbc.queryForList(
                sql.toString(),
                parametros.toArray()
        );
    }

    /**
     * Consulta de movimientos/extracto de un CDAT.
     *
     * Mantiene como fuente:
     * cdat.vw_cdat_extractos_total
     */
    public List<Map<String, Object>> consultarExtracto(
            long idCuentaCdat,
            LocalDate fechaInicial,
            LocalDate fechaFinal
    ) {
        return movimientosParaPdf(idCuentaCdat, fechaInicial, fechaFinal);
    }

    public List<Map<String, Object>> buscarParaPdf(long id) {
        return jdbc.queryForList("SELECT * FROM cdat.vw_cdat_cuentas_total_extendida WHERE id_cuenta_cdat = ?", id);
    }

    public List<Map<String, Object>> movimientosParaPdf(long id, LocalDate inicio, LocalDate fin) {
        return jdbc.queryForList("""
                SELECT * FROM cdat.vw_cdat_extractos_total
                WHERE id_cuenta_cdat = ? AND fecha_movimiento BETWEEN ? AND ?
                ORDER BY fecha_movimiento, hora_movimiento
                """, id, inicio, fin);
    }

    private boolean tieneValor(String valor) {
        return valor != null && !valor.isBlank();
    }
}