package co.assip.erp.cartera.gestion_cobro.preventivo;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class CobroPreventivoRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public List<Map<String, Object>> agencias() {
        return jdbc.queryForList("""
            SELECT id_agencia, codigo_agencia, nombre_agencia
            FROM general.datos_agencias
            ORDER BY codigo_agencia
            """, Map.of());
    }

    public List<Map<String, Object>> detalle(
            LocalDate desde, LocalDate hasta, List<Integer> agencias) {
        if (agencias.isEmpty()) {
            return List.of();
        }

        return jdbc.queryForList("""
            SELECT
                v.id_cartera_credito,
                v.id_datos_personal,
                v.codigo_agencia,
                v.nombre_agencia,
                v.codigo_linea_credito,
                v.nombre_linea_credito,
                v.pagare_cartera AS pagare,
                fa.codigo_forma AS codigo_forma_ahorro,
                fa.nombre_forma AS nombre_forma_ahorro,
                ca.codigo_cuenta AS codigo_ahorro,
                dp.documento,
                concat_ws(' ', dp.nombres, dp.primer_apellido,
                    dp.segundo_apellido) AS asociado,
                u.telefono,
                u.celular_uno,
                u.celular_dos,
                v.proxima_fecha_capital AS fecha_vencimiento,
                v.valor_cuota AS valor_cuota_maestro,
                v.saldo_actual,
                v.valor_desembolsado,
                v.plazo,
                v.tasa_nominal_anual,
                v.ultima_fecha_interes,
                v.edad_de_mora,
                GREATEST(CURRENT_DATE - v.proxima_fecha_capital, 0)
                    AS dias_mora,
                cc.codigo_tipo_cuota,
                cc.tipo_modalidad_interes,
                cc.altura_cuota,
                cc.amortizacion_capital,
                cc.valor_primera_cuota,
                cc.fecha_final,
                cc.intereses_pagados_hasta,
                mi.periodo_meses
            FROM cartera.vw_cartera_creditos_total v
            JOIN cartera.carteras_creditos cc
                ON cc.id_cartera_credito = v.id_cartera_credito
            LEFT JOIN cartera.modalidades_intereses mi
                ON mi.periodo_codigo = cc.periodo_codigo_interes
                AND mi.tipo_modalidad = cc.tipo_modalidad_interes
            LEFT JOIN hoja_vida.datos_personales dp
                ON dp.id_datos_personal = v.id_datos_personal
            LEFT JOIN LATERAL (
                SELECT u0.telefono, u0.celular_uno, u0.celular_dos
                FROM hoja_vida.ubicaciones u0
                WHERE u0.id_datos_personal = v.id_datos_personal
                ORDER BY u0.id_ubicacion DESC
                LIMIT 1
            ) u ON TRUE
            LEFT JOIN depositos.cuentas_ahorro ca
                ON ca.id_cuenta_ahorro = cc.id_cuenta_aportes
            LEFT JOIN depositos.formas_ahorro fa
                ON fa.id_forma_ahorro = ca.id_forma_ahorro
            WHERE v.proxima_fecha_capital BETWEEN :desde AND :hasta
                AND v.codigo_estado_cartera = 'A'
                AND v.saldo_actual > 0
                AND v.codigo_agencia <> '00'
                AND v.id_agencia IN (:agencias)
            ORDER BY v.proxima_fecha_capital, v.codigo_agencia,
                v.codigo_linea_credito, v.pagare_cartera
            """, Map.of("desde", desde, "hasta", hasta, "agencias", agencias));
    }
    public List<Map<String, Object>> codeudores(
            LocalDate desde, LocalDate hasta, List<Integer> agencias) {
        if (agencias.isEmpty()) {
            return List.of();
        }
        return jdbc.queryForList("""
            SELECT DISTINCT
                v.codigo_agencia,
                v.codigo_linea_credito,
                v.pagare_cartera AS pagare,
                t.documento AS documento_titular,
                dp.documento,
                concat_ws(' ', dp.primer_apellido, dp.segundo_apellido,
                    dp.nombres) AS asociado,
                u.celular_uno, u.celular_dos, u.telefono
            FROM cartera.vw_cartera_creditos_total v
            JOIN cartera.obligaciones_juridicas j
                ON j.id_agencia = v.id_agencia
                AND j.id_linea_credito = v.id_linea_credito
                AND j.numero_pagare = v.pagare_cartera
                AND j.id_datos_personal = v.id_datos_personal
            JOIN cartera.obligaciones_fiadores f
                ON f.id_obligacion_juridica = j.id_obligacion_juridica
            JOIN hoja_vida.datos_personales dp
                ON dp.id_datos_personal = f.id_datos_personal
            JOIN hoja_vida.datos_personales t
                ON t.id_datos_personal = v.id_datos_personal
            LEFT JOIN LATERAL (
                SELECT u0.celular_uno, u0.celular_dos, u0.telefono
                FROM hoja_vida.ubicaciones u0
                WHERE u0.id_datos_personal = f.id_datos_personal
                ORDER BY u0.id_ubicacion DESC
                LIMIT 1
            ) u ON TRUE
            WHERE v.id_agencia IN (:agencias)
                AND v.codigo_agencia <> '00'
                AND v.codigo_estado_cartera = 'A'
                AND v.saldo_actual > 0
                AND j.activo = TRUE
                AND f.id_datos_personal <> v.id_datos_personal
                AND v.proxima_fecha_capital BETWEEN :desde AND :hasta
            ORDER BY v.codigo_agencia, v.codigo_linea_credito, pagare, asociado
            """, Map.of("desde", desde, "hasta", hasta, "agencias", agencias));
    }

    public void bloquearRegistro() {
        jdbc.getJdbcTemplate().execute(
                "LOCK TABLE cartera.gestiones_cobro IN SHARE ROW EXCLUSIVE MODE");
    }

    public int registrar(Map<String, Object> datos) {
        return jdbc.update("""
            INSERT INTO cartera.gestiones_cobro (
                id_cartera_credito, id_datos_personal, id_tipo_gestion_cobro,
                tipo_deudor, fecha_gestion, hora_gestion, dias_mora,
                saldo_inicial, saldo_actual, capital, interes,
                telefono_contactado, comentario_1, comentario_2,
                valor1, valor2, fk_seguridad_creacion
            )
            SELECT :credito, :persona, t.id_tipo_gestion_cobro,
                'P', CURRENT_DATE, LOCALTIME, :mora,
                :inicial, :saldo, :capital, :interes,
                :celular, :mensaje, 'NO POSEE', 0, 0, :usuario
            FROM cartera.tipos_gestion_cobro t
            WHERE t.codigo = '07' AND t.activo = TRUE
                AND NOT EXISTS (
                    SELECT 1 FROM cartera.gestiones_cobro g
                    WHERE g.id_cartera_credito = :credito
                        AND g.id_datos_personal = :persona
                        AND g.id_tipo_gestion_cobro = t.id_tipo_gestion_cobro
                        AND g.tipo_deudor = 'P'
                        AND g.fecha_gestion = CURRENT_DATE
                        AND g.comentario_1 = :mensaje
                )
            """, datos);
    }

    public boolean tipoSmsActivo() {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
            SELECT EXISTS (
                SELECT 1 FROM cartera.tipos_gestion_cobro
                WHERE codigo = '07' AND activo = TRUE
            )
            """, Map.of(), Boolean.class));
    }
}
