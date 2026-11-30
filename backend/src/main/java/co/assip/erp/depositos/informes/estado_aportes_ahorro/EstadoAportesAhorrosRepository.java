package co.assip.erp.depositos.informes.estado_aportes_ahorros;

import co.assip.erp.depositos.informes.estado_aportes_ahorros.dto.*;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import lombok.RequiredArgsConstructor;
import java.util.*;

@Repository
@RequiredArgsConstructor
public class EstadoAportesAhorrosRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public Map<String,Object> filtros(List<Integer> agencias) {
        return Map.of(
            "agencias", jdbc.queryForList("SELECT id_agencia AS id, TRIM(codigo_agencia) || ' - ' || nombre_agencia AS nombre FROM general.datos_agencias WHERE id_agencia IN (:ids) ORDER BY codigo_agencia", Map.of("ids", agencias)),
            "estados", jdbc.queryForList("SELECT TRIM(codigo_estado_ahorro) AS id, descripcion_estado_ahorro AS nombre FROM depositos.estados_ahorros ORDER BY codigo_estado_ahorro", Map.of()),
            "zonas", jdbc.queryForList("SELECT id_zona AS id, TRIM(codigo_zona) || ' - ' || nombre_zona AS nombre FROM general.zonas ORDER BY codigo_zona", Map.of()),
            "subzonas", jdbc.queryForList("SELECT id_sub_zona AS id, id_zona AS zona, TRIM(codigo_sub_zona) || ' - ' || nombre_sub_zona AS nombre FROM general.sub_zonas ORDER BY codigo_sub_zona", Map.of()));
    }

    public List<EstadoAportesAhorrosDetalleDTO> consultar(EstadoAportesAhorrosRequestDTO f, List<Integer> agencias) {
        String sql = """
            WITH ahorros AS (
                SELECT c.id_agencia, TRIM(d.documento) documento, SUM(c.saldo_actual_cuenta) saldo
                FROM depositos.cuentas_ahorro c
                JOIN depositos.formas_ahorro f ON f.id_forma_ahorro = c.id_forma_ahorro
                JOIN hoja_vida.datos_personales d ON d.id_datos_personal = c.id_datos_personal
                WHERE TRIM(f.codigo_forma) <> '01' AND c.id_agencia IN (:agencias)
                GROUP BY c.id_agencia, TRIM(d.documento)
            )
            SELECT TRIM(a.codigo_agencia), a.nombre_agencia, TRIM(c.codigo_cuenta),
                   TRIM(d.documento), TRIM(CONCAT_WS(' ', d.primer_apellido, d.segundo_apellido, d.nombres)),
                   c.fecha_apertura_cuenta::text, e.descripcion_estado_ahorro,
                   COALESCE(TRIM(z.codigo_zona) || ' - ' || z.nombre_zona, 'SIN ZONA'),
                   COALESCE(TRIM(s.codigo_sub_zona) || ' - ' || s.nombre_sub_zona, 'SIN SUBZONA'),
                   u.direccion, u.celular_uno, u.telefono, u.correo, c.saldo_actual_cuenta,
                   CASE WHEN ROW_NUMBER() OVER (PARTITION BY c.id_agencia, TRIM(d.documento) ORDER BY c.id_cuenta_ahorro) = 1 THEN COALESCE(ah.saldo, 0) ELSE 0 END
            FROM depositos.cuentas_ahorro c
            JOIN depositos.formas_ahorro fa ON fa.id_forma_ahorro = c.id_forma_ahorro
            JOIN general.datos_agencias a ON a.id_agencia = c.id_agencia
            JOIN depositos.estados_ahorros e ON e.codigo_estado_ahorro = c.estado_cuenta_cuenta
            JOIN hoja_vida.datos_personales d ON d.id_datos_personal = c.id_datos_personal
            LEFT JOIN ahorros ah ON ah.id_agencia = c.id_agencia AND ah.documento = TRIM(d.documento)
            LEFT JOIN LATERAL (
                SELECT * FROM hoja_vida.ubicaciones u
                WHERE u.id_datos_personal = d.id_datos_personal
                ORDER BY u.fecha_edicion DESC NULLS LAST, u.id_ubicacion DESC LIMIT 1
            ) u ON TRUE
            LEFT JOIN general.zonas z ON z.id_zona = u.id_zona
            LEFT JOIN general.sub_zonas s ON s.id_sub_zona = u.id_sub_zona AND s.id_zona = z.id_zona
            WHERE TRIM(fa.codigo_forma) = '01'
              AND c.saldo_actual_cuenta <> 0
              AND c.id_agencia IN (:agencias)
              AND TRIM(c.estado_cuenta_cuenta) = :estado
              AND (:zona = 0 OR z.id_zona = :zona)
              AND (:subzona = 0 OR s.id_sub_zona = :subzona)
            ORDER BY a.codigo_agencia, z.codigo_zona NULLS LAST, s.codigo_sub_zona NULLS LAST, 5, c.codigo_cuenta
            """;
        return jdbc.query(sql, Map.of("agencias", agencias, "estado", f.estado(), "zona", f.zona() == null ? 0 : f.zona(), "subzona", f.subzona() == null ? 0 : f.subzona()),
            (rs, n) -> new EstadoAportesAhorrosDetalleDTO(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5), rs.getString(6), rs.getString(7), rs.getString(8), rs.getString(9), rs.getString(10), rs.getString(11), rs.getString(12), rs.getString(13), rs.getBigDecimal(14), rs.getBigDecimal(15)));
    }
}
