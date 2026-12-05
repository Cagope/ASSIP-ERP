package co.assip.erp.contabilidad.dian.herramientas.auxiliarresumido;

import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.stereotype.Repository;
import co.assip.erp.contabilidad.dian.herramientas.auxiliarresumido.dto.AuxiliarResumidoRequestDTO;

@Repository
@RequiredArgsConstructor
public class AuxiliarResumidoRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public List<Map<String, Object>> agencias(List<Integer> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        return jdbc.queryForList("""
            SELECT id_agencia, codigo_agencia, nombre_agencia
            FROM general.datos_agencias
            WHERE id_agencia IN (:ids)
                AND TRIM(codigo_agencia) <> '00'
            ORDER BY codigo_agencia
            """, Map.of("ids", ids));
    }

    // Consolidar antes de incorporar los datos del tercero.
    public List<Map<String, Object>> consultar(
            AuxiliarResumidoRequestDTO filtro, List<Integer> ids) {
        // Ambas modalidades conservan exactamente los mismos filtros y terceros.
        String proyeccion = filtro.detallado() ? """
                    cc.codigo_cuenta AS cuenta,
                    ac.id_datos_personal,
                    cc.nombre_cuenta AS nombre_cuenta,
                    cc.naturaleza_cuenta AS naturaleza,
                    COALESCE(ac.valor_debito, 0) AS debitos,
                    COALESCE(ac.valor_credito, 0) AS creditos,
                    1 AS movimientos,
                    ga.codigo_agencia AS agencia,
                    ac.fecha_auxiliar AS fecha,
                    ac.tipo_comprobante AS tipo_comprobante,
                    ac.numero_comprobante AS numero_comprobante,
                    ac.detalle_movimiento AS detalle_movimiento,
                    ac.id_auxiliar_contable AS orden_movimiento
                """ : """
                    cc.codigo_cuenta AS cuenta,
                    ac.id_datos_personal,
                    STRING_AGG(DISTINCT cc.nombre_cuenta, ' | '
                        ORDER BY cc.nombre_cuenta) AS nombre_cuenta,
                    STRING_AGG(DISTINCT cc.naturaleza_cuenta, ' | '
                        ORDER BY cc.naturaleza_cuenta) AS naturaleza,
                    SUM(COALESCE(ac.valor_debito, 0)) AS debitos,
                    SUM(COALESCE(ac.valor_credito, 0)) AS creditos,
                    COUNT(*) AS movimientos
                """;
        String agrupacion = filtro.detallado() ? ""
                : "GROUP BY cc.codigo_cuenta, ac.id_datos_personal";
        String orden = filtro.detallado()
                ? "r.fecha, r.cuenta, r.agencia, r.orden_movimiento"
                : "r.cuenta, dp.documento, r.id_datos_personal";
        String sql = """
            WITH resumido AS (
                SELECT %s
                FROM contabilidad.auxiliares_contables ac
                JOIN contabilidad.catalogo_cuentas cc
                    ON cc.id_catalogo_cuenta = ac.id_catalogo_cuenta
                    AND cc.id_agencia = ac.id_agencia
                JOIN general.datos_agencias ga
                    ON ga.id_agencia = ac.id_agencia
                WHERE ac.id_agencia IN (:ids)
                    AND TRIM(ga.codigo_agencia) <> '00'
                    AND ac.fecha_auxiliar >= :desde
                    AND ac.fecha_auxiliar < :hastaExclusiva
                    AND ac.estado_movimiento IN ('A', 'C')
                    AND (:cuentaDesde = '' OR cc.codigo_cuenta >= :cuentaDesde)
                    AND (:cuentaHasta = '' OR cc.codigo_cuenta <= :cuentaHasta)
                    AND (:documento = '' OR EXISTS (
                        SELECT 1 FROM hoja_vida.datos_personales dp
                        WHERE dp.id_datos_personal = ac.id_datos_personal
                            AND TRIM(dp.documento) = :documento
                    ))
                %s
            )
            SELECT r.*, dp.tipo_persona, dp.tipo_documento,
                dp.documento, dp.digito_verificacion AS dv,
                dp.nombres, dp.primer_apellido, dp.segundo_apellido,
                u.direccion, p.codigo_pais AS pais,
                d.codigo_departamento AS departamento,
                c.codigo_ciudad AS ciudad
            FROM resumido r
            LEFT JOIN hoja_vida.datos_personales dp
                ON dp.id_datos_personal = r.id_datos_personal
            LEFT JOIN LATERAL (
                SELECT u.* FROM hoja_vida.ubicaciones u
                WHERE u.id_datos_personal = r.id_datos_personal
                ORDER BY u.fecha_edicion DESC NULLS LAST, u.id_ubicacion DESC
                LIMIT 1
            ) u ON TRUE
            LEFT JOIN catalogos.paises p ON p.id_pais = u.id_pais
            LEFT JOIN catalogos.departamentos d ON d.id_departamento = u.id_departamento
            LEFT JOIN catalogos.ciudades c ON c.id_ciudad = u.id_ciudad
            ORDER BY %s
            """.formatted(proyeccion, agrupacion, orden);
        var parametros = new MapSqlParameterSource()
                .addValue("ids", ids)
                .addValue("desde", filtro.desde())
                .addValue("hastaExclusiva", filtro.hasta().plusDays(1))
                .addValue("cuentaDesde", limpiar(filtro.cuentaDesde()))
                .addValue("cuentaHasta", limpiar(filtro.cuentaHasta()))
                .addValue("documento", limpiar(filtro.documento()));
        return jdbc.queryForList(sql, parametros);
    }

    private String limpiar(String valor) {
        return valor == null ? "" : valor.trim();
    }
}
