package co.assip.erp.cartera.gestion_cobro.prejuridico;


import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class PrejuridicoRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public List<Map<String, Object>> agencias() {
        return jdbc.queryForList("""
            SELECT id_agencia, codigo_agencia, nombre_agencia
            FROM general.datos_agencias
            ORDER BY codigo_agencia
            """, Map.of());
    }

    public List<Map<String, Object>> detalle(
            LocalDate corte, String buscar, List<Integer> agencias, String actuacion) {
        if (agencias.isEmpty()) {
            return List.of();
        }

        return jdbc.queryForList("""
            SELECT
                v.id_cartera_credito,
                v.id_agencia,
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
                u.direccion, u.barrio, ci.nombre_ciudad, z.nombre_zona, sz.nombre_sub_zona,
                u.telefono,
                u.celular_uno,
                u.celular_dos,
                v.proxima_fecha_capital AS fecha_vencimiento,
                v.valor_cuota AS valor_cuota_maestro,
                v.saldo_actual,
                v.valor_desembolsado,
                v.plazo,
                v.tasa_nominal_anual,
                (SELECT tm.tasa_nominal_anual FROM cartera.tasas_mora tm
                 WHERE :corte BETWEEN tm.fecha_inicio AND tm.fecha_fin
                 ORDER BY tm.fecha_inicio DESC LIMIT 1) AS tasa_mora_nominal_anual,
                COALESCE(depositos.aportes, 0) AS aportes,
                COALESCE(depositos.ahorros, 0) AS ahorros,
                v.ultima_fecha_interes,
                cc.ultima_fecha_capital,
                v.proxima_fecha_interes,
                v.edad_de_mora,
                GREATEST(:corte - LEAST(v.proxima_fecha_capital, v.proxima_fecha_interes), 0)
                    AS dias_mora,
                cc.codigo_tipo_cuota,
                cc.tipo_modalidad_interes,
                cc.altura_cuota,
                cc.amortizacion_capital,
                cc.valor_primera_cuota,
                cc.fecha_final,
                cc.intereses_pagados_hasta,
                mi.periodo_meses,
                EXISTS (
                    SELECT 1 FROM cartera.gestiones_cobro gc
                    JOIN cartera.tipos_gestion_cobro tg
                        ON tg.id_tipo_gestion_cobro = gc.id_tipo_gestion_cobro
                    WHERE gc.id_cartera_credito = v.id_cartera_credito
                        AND gc.id_datos_personal = dp.id_datos_personal
                        AND gc.tipo_deudor = 'P'
                        AND tg.codigo = :actuacion
                        AND gc.fecha_gestion = :corte
                ) AS gestionado_hoy,
                g.fecha_gestion AS ultimo_prejuridico,
                g.comentario_1 AS ultima_observacion
            FROM cartera.vw_cartera_creditos_total v
            JOIN cartera.carteras_creditos cc
                ON cc.id_cartera_credito = v.id_cartera_credito
            LEFT JOIN cartera.modalidades_intereses mi
                ON mi.periodo_codigo = cc.periodo_codigo_interes
                AND mi.tipo_modalidad = cc.tipo_modalidad_interes
            LEFT JOIN hoja_vida.datos_personales dp
                ON dp.id_datos_personal = v.id_datos_personal
            LEFT JOIN LATERAL (
                SELECT u0.*
                FROM hoja_vida.ubicaciones u0
                WHERE u0.id_datos_personal = v.id_datos_personal
                ORDER BY u0.fecha_edicion DESC NULLS LAST, u0.id_ubicacion DESC
                LIMIT 1
            ) u ON TRUE
            LEFT JOIN catalogos.ciudades ci ON ci.id_ciudad = u.id_ciudad
            LEFT JOIN general.zonas z ON z.id_zona = u.id_zona
            LEFT JOIN general.sub_zonas sz ON sz.id_sub_zona = u.id_sub_zona
            LEFT JOIN depositos.cuentas_ahorro ca
                ON ca.id_cuenta_ahorro = cc.id_cuenta_aportes
            LEFT JOIN depositos.formas_ahorro fa
                ON fa.id_forma_ahorro = ca.id_forma_ahorro
            LEFT JOIN LATERAL (
                SELECT SUM(c.saldo_actual_cuenta) FILTER (WHERE TRIM(f.codigo_forma) = '01') AS aportes,
                       SUM(c.saldo_actual_cuenta) FILTER (WHERE TRIM(f.codigo_forma) <> '01') AS ahorros
                FROM depositos.cuentas_ahorro c
                JOIN depositos.formas_ahorro f ON f.id_forma_ahorro = c.id_forma_ahorro
                WHERE c.id_datos_personal = v.id_datos_personal
                    AND c.id_agencia = v.id_agencia
            ) depositos ON TRUE
            LEFT JOIN LATERAL (
                SELECT g.fecha_gestion, g.comentario_1
                FROM cartera.gestiones_cobro g
                JOIN cartera.tipos_gestion_cobro t
                    ON t.id_tipo_gestion_cobro = g.id_tipo_gestion_cobro
                WHERE g.id_cartera_credito = v.id_cartera_credito
                    AND t.codigo = :actuacion
                ORDER BY g.fecha_gestion DESC, g.hora_gestion DESC NULLS LAST,
                    g.id_gestion_cobro DESC
                LIMIT 1
            ) g ON TRUE
            WHERE (EXISTS (
                    SELECT 1
                    FROM cartera.reglas_gestion_cobro rg
                    JOIN cartera.tipos_gestion_cobro tg
                        ON tg.id_tipo_gestion_cobro = rg.id_tipo_gestion_cobro
                    WHERE tg.codigo = :actuacion AND tg.activo AND rg.activo
                        AND GREATEST(:corte - LEAST(v.proxima_fecha_capital,
                            v.proxima_fecha_interes), 0)
                            BETWEEN rg.dias_mora_desde AND rg.dias_mora_hasta
                ))
                AND v.proxima_fecha_capital < :corte
                AND v.codigo_estado_cartera = 'A'
                AND v.saldo_actual > 0
                AND v.codigo_agencia <> '00'
                AND v.id_agencia IN (:agencias)
                AND (:buscar = '' OR dp.documento = :buscar
                    OR v.pagare_cartera = :buscar
                    OR concat_ws(' ', dp.nombres, dp.primer_apellido, dp.segundo_apellido) ILIKE concat('%', :buscar, '%'))
            ORDER BY v.proxima_fecha_capital, v.id_cartera_credito,
                dp.id_datos_personal,
                v.codigo_agencia,
                v.codigo_linea_credito, v.pagare_cartera
            """, Map.of("corte", corte, "buscar", buscar, "agencias", agencias, "actuacion", validarActuacion(actuacion)));
    }
    public List<Map<String, Object>> codeudores(
            LocalDate corte, String buscar, List<Integer> agencias, String actuacion) {
        if (agencias.isEmpty()) {
            return List.of();
        }
        return jdbc.queryForList("""
            SELECT DISTINCT
                v.id_cartera_credito,
                dp.id_datos_personal,
                v.codigo_agencia,
                v.codigo_linea_credito,
                v.pagare_cartera AS pagare,
                EXISTS (
                    SELECT 1 FROM cartera.gestiones_cobro gc
                    JOIN cartera.tipos_gestion_cobro tg
                        ON tg.id_tipo_gestion_cobro = gc.id_tipo_gestion_cobro
                    WHERE gc.id_cartera_credito = v.id_cartera_credito
                        AND gc.id_datos_personal = dp.id_datos_personal
                        AND gc.tipo_deudor = 'C'
                        AND tg.codigo = :actuacion
                        AND gc.fecha_gestion = :corte
                ) AS gestionado_hoy,
                t.documento AS documento_titular,
                dp.documento,
                concat_ws(' ', dp.primer_apellido, dp.segundo_apellido,
                    dp.nombres) AS asociado,
                u.celular_uno, u.celular_dos, u.telefono,
                u.direccion, u.barrio, ci.nombre_ciudad, z.nombre_zona, sz.nombre_sub_zona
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
                SELECT u0.*
                FROM hoja_vida.ubicaciones u0
                WHERE u0.id_datos_personal = f.id_datos_personal
                ORDER BY u0.fecha_edicion DESC NULLS LAST, u0.id_ubicacion DESC
                LIMIT 1
            ) u ON TRUE
            LEFT JOIN catalogos.ciudades ci ON ci.id_ciudad = u.id_ciudad
            LEFT JOIN general.zonas z ON z.id_zona = u.id_zona
            LEFT JOIN general.sub_zonas sz ON sz.id_sub_zona = u.id_sub_zona
            WHERE v.id_agencia IN (:agencias)
                AND v.codigo_agencia <> '00'
                AND v.codigo_estado_cartera = 'A'
                AND v.saldo_actual > 0
                AND j.activo = TRUE
                AND f.id_datos_personal <> v.id_datos_personal
                AND (EXISTS (
                    SELECT 1
                    FROM cartera.reglas_gestion_cobro rg
                    JOIN cartera.tipos_gestion_cobro tg
                        ON tg.id_tipo_gestion_cobro = rg.id_tipo_gestion_cobro
                    WHERE tg.codigo = :actuacion AND tg.activo AND rg.activo
                        AND GREATEST(:corte - LEAST(v.proxima_fecha_capital,
                            v.proxima_fecha_interes), 0)
                            BETWEEN rg.dias_mora_desde AND rg.dias_mora_hasta
                ))
            ORDER BY v.codigo_agencia, v.codigo_linea_credito, pagare, asociado
            """, Map.of("corte", corte, "buscar", buscar, "agencias", agencias, "actuacion", validarActuacion(actuacion)));
    }

    public Map<String, Object> agenciaCarta(int agencia) {
        return jdbc.queryForMap("""
            SELECT ci.nombre_ciudad, a.telefono_agencia
            FROM general.datos_agencias a
            LEFT JOIN catalogos.ciudades ci ON ci.id_ciudad = a.id_ciudad
            WHERE a.id_agencia = :agencia
            """, Map.of("agencia", agencia));
    }

    public void bloquear(long credito) {
        jdbc.queryForObject("""
            SELECT id_cartera_credito FROM cartera.carteras_creditos
            WHERE id_cartera_credito = :credito FOR UPDATE
            """, Map.of("credito", credito), Long.class);
    }

    public void registrar(Map<String, Object> credito, Map<String, Object> persona,
            String tipo, String observacion, int usuario, LocalDate fecha,
            String actuacion, int abogado) {
        if ("08".equals(validarActuacion(actuacion)) && !"P".equals(tipo)) {
            throw new IllegalArgumentException("La remisión se registra al titular.");
        }
        var p = new org.springframework.jdbc.core.namedparam.MapSqlParameterSource()
                .addValue("credito", credito.get("id_cartera_credito"))
                .addValue("persona", persona.get("id_datos_personal"))
                .addValue("tipo", tipo)
                .addValue("fecha", fecha)
                .addValue("mora", credito.get("dias_mora"))
                .addValue("inicial", credito.get("valor_desembolsado"))
                .addValue("saldo", credito.get("saldo_actual"))
                .addValue("capital", credito.get("capital_vencido"))
                .addValue("interes", credito.get("interes_corriente_estimado"))
                .addValue("interesMora", credito.get("interes_moratorio_estimado"))
                .addValue("observacion", observacion)
                .addValue("direccion", persona.get("direccion"))
                .addValue("usuario", usuario)
                .addValue("actuacion", actuacion)
                .addValue("abogado", abogado);
        jdbc.update("""
            INSERT INTO cartera.gestiones_cobro (
                id_cartera_credito, id_datos_personal, id_tipo_gestion_cobro,
                tipo_deudor, fecha_gestion, hora_gestion, dias_mora,
                saldo_inicial, saldo_actual, capital, interes, interes_mora, comentario_1,
                comentario_2, fk_seguridad_creacion, id_abogado)
            VALUES (:credito, :persona,
                (SELECT id_tipo_gestion_cobro FROM cartera.tipos_gestion_cobro
                 WHERE codigo = :actuacion AND activo),
                :tipo, :fecha, LOCALTIME, :mora, :inicial, :saldo, :capital,
                :interes, :interesMora, :observacion, :direccion, :usuario, :abogado)
            """, p);
    }

    public List<Map<String, Object>> abogados() {
        return jdbc.queryForList("""
            SELECT a.id_abogado, p.documento,
                concat_ws(' ', p.nombres, p.primer_apellido, p.segundo_apellido) AS nombre,
                a.tarjeta_profesional, a.firma
            FROM cartera.abogados a
            JOIN hoja_vida.datos_personales p ON p.id_datos_personal = a.id_datos_personal
            WHERE a.activo
            ORDER BY nombre
            """, Map.of());
    }

    public List<Map<String, Object>> garantias(long credito, List<Integer> agencias) {
        if (agencias.isEmpty()) {
            return List.of();
        }
        return jdbc.queryForList("""
            SELECT DISTINCT b.id_bien, p.documento,
                concat_ws(' ', p.nombres, p.primer_apellido, p.segundo_apellido) AS propietario,
                bi.numero_matricula_inmobiliaria AS matricula,
                bi.direccion, bi.barrio_vereda, ci.nombre_ciudad
            FROM cartera.carteras_creditos cc
            JOIN cartera.obligaciones_fiadores f
                ON f.id_obligacion_juridica = cc.id_obligacion_juridica
            JOIN cartera.obligaciones_fiadores_bienes fb
                ON fb.id_obligacion_fiador = f.id_obligacion_fiador
            JOIN hoja_vida.bienes b ON b.id_bien = fb.id_bien
            JOIN hoja_vida.bienes_inmuebles bi ON bi.id_bien = b.id_bien
            JOIN hoja_vida.datos_personales p ON p.id_datos_personal = f.id_datos_personal
            LEFT JOIN catalogos.ciudades ci ON ci.id_ciudad = bi.id_ciudad
            WHERE cc.id_cartera_credito = :credito AND cc.id_agencia IN (:agencias)
            ORDER BY propietario, matricula
            """, Map.of("credito", credito, "agencias", agencias));
    }

    private String validarActuacion(String actuacion) {
        if (!"05".equals(actuacion) && !"08".equals(actuacion)) {
            throw new IllegalArgumentException("Actuación prejurídica inválida.");
        }
        return actuacion;
    }
}
