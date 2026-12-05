package co.assip.erp.cartera.gestion_cobro.llamadas;

import co.assip.erp.cartera.gestion_cobro.llamadas.dto.LlamadasRegistroDTO;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class LlamadasRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public List<Map<String, Object>> agencias() {
        return jdbc.queryForList("""
            SELECT id_agencia, codigo_agencia, nombre_agencia
            FROM general.datos_agencias
            ORDER BY codigo_agencia
            """, Map.of());
    }

    public List<Map<String, Object>> detalle(
            LocalDate corte, String buscar, List<Integer> agencias) {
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
                g.fecha_gestion AS ultima_llamada,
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
            LEFT JOIN LATERAL (
                SELECT g.fecha_gestion, g.comentario_1
                FROM cartera.gestiones_cobro g
                JOIN cartera.tipos_gestion_cobro t
                    ON t.id_tipo_gestion_cobro = g.id_tipo_gestion_cobro
                WHERE g.id_cartera_credito = v.id_cartera_credito
                    AND t.codigo = '01'
                ORDER BY g.fecha_gestion DESC, g.hora_gestion DESC NULLS LAST,
                    g.id_gestion_cobro DESC
                LIMIT 1
            ) g ON TRUE
            WHERE ( :buscar <> '' OR LEAST(v.proxima_fecha_capital, v.proxima_fecha_interes) < :corte )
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
            """, Map.of("corte", corte, "buscar", buscar, "agencias", agencias));
    }
    public List<Map<String, Object>> codeudores(
            LocalDate corte, String buscar, List<Integer> agencias) {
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
                AND ( :buscar <> '' OR LEAST(v.proxima_fecha_capital, v.proxima_fecha_interes) < :corte )
            ORDER BY v.codigo_agencia, v.codigo_linea_credito, pagare, asociado
            """, Map.of("corte", corte, "buscar", buscar, "agencias", agencias));
    }

    public List<Map<String, Object>> resultados() {
        return jdbc.queryForList("""
            SELECT id_resultado_gestion_cobro, codigo, descripcion,
                contacto_efectivo, requiere_compromiso, requiere_proximo_contacto
            FROM cartera.resultados_gestion_cobro
            WHERE activo = TRUE
            ORDER BY codigo
            """, Map.of());
    }

    public void bloquearCredito(long credito, List<Integer> agencias) {
        if (agencias.isEmpty() || jdbc.queryForList("""
                SELECT cc.id_cartera_credito
                FROM cartera.carteras_creditos cc
                JOIN cartera.vw_cartera_creditos_total v USING (id_cartera_credito)
                WHERE cc.id_cartera_credito = :credito AND v.id_agencia IN (:agencias)
                FOR UPDATE OF cc
                """, Map.of("credito", credito, "agencias", agencias)).isEmpty()) {
            throw new IllegalArgumentException("Crédito no autorizado.");
        }
    }

    public String pagare(long credito) {
        return jdbc.queryForObject("""
                SELECT pagare_cartera FROM cartera.vw_cartera_creditos_total
                WHERE id_cartera_credito = :credito
                """, Map.of("credito", credito), String.class);
    }

    public void insertarGestion(LlamadasRegistroDTO d, Map<String, Object> fila,
            boolean titular, boolean compromiso, boolean proximo, int usuario) {
        var p = new org.springframework.jdbc.core.namedparam.MapSqlParameterSource()
                .addValue("credito", d.credito())
                .addValue("persona", d.persona())
                .addValue("tipo", titular ? "P" : "C")
                .addValue("resultado", d.resultado())
                .addValue("nombre", d.nombre())
                .addValue("telefono", d.telefono().trim())
                .addValue("observaciones", d.observaciones().trim())
                .addValue("proximo", proximo ? d.proximoContacto() : null)
                .addValue("mora", fila.get("dias_mora"))
                .addValue("saldo", fila.get("saldo_actual"))
                .addValue("capital", fila.get("capital_vencido"))
                .addValue("interes", fila.get("interes_corriente_estimado"))
                .addValue("usuario", usuario);
        Long id = jdbc.queryForObject("""
                INSERT INTO cartera.gestiones_cobro (
                    id_cartera_credito, id_datos_personal, id_tipo_gestion_cobro,
                    tipo_deudor, fecha_gestion, hora_gestion, dias_mora,
                    saldo_actual, capital, interes, telefono_contactado, comentario_1,
                    id_resultado_gestion_cobro, nombre_persona_contactada,
                    fecha_proximo_contacto, fk_seguridad_creacion)
                VALUES (:credito, :persona,
                    (SELECT id_tipo_gestion_cobro FROM cartera.tipos_gestion_cobro
                     WHERE codigo = '01' AND activo),
                    :tipo, CURRENT_DATE, LOCALTIME, :mora, :saldo, :capital, :interes,
                    :telefono, :observaciones, :resultado, :nombre, :proximo, :usuario)
                RETURNING id_gestion_cobro
                """, p, Long.class);
        if (compromiso) {
            jdbc.update("""
                    INSERT INTO cartera.gestiones_cobro_compromisos (
                        id_gestion_cobro, fecha_compromiso, valor_compromiso,
                        fk_seguridad_creacion)
                    VALUES (:id, :fecha, :valor, :usuario)
                    """, new org.springframework.jdbc.core.namedparam.MapSqlParameterSource()
                    .addValue("id", id).addValue("fecha", d.fechaCompromiso())
                    .addValue("valor", d.valorCompromiso()).addValue("usuario", usuario));
        }
    }


    public List<Map<String, Object>> historial(long credito, List<Integer> agencias) {
        if (agencias.isEmpty()) {
            throw new IllegalArgumentException("Crédito no autorizado.");
        }
        var parametros = Map.of("credito", credito, "agencias", agencias);
        if (jdbc.queryForList("""
                SELECT id_cartera_credito
                FROM cartera.vw_cartera_creditos_total
                WHERE id_cartera_credito = :credito AND id_agencia IN (:agencias)
                """, parametros).isEmpty()) {
            throw new IllegalArgumentException("Crédito no autorizado.");
        }
        return jdbc.queryForList("""
                SELECT g.fecha_gestion, CAST(g.hora_gestion AS text) AS hora_gestion,
                    g.tipo_deudor, t.descripcion AS tipo_gestion,
                    COALESCE(NULLIF(g.nombre_persona_contactada, ''),
                        NULLIF(trim(concat_ws(' ', p.nombres, p.primer_apellido,
                            p.segundo_apellido)), '')) AS persona,
                    g.telefono_contactado, r.descripcion AS resultado,
                    g.comentario_1, g.comentario_2, g.fecha_proximo_contacto,
                    c.fecha_compromiso, c.valor_compromiso, c.cumplido,
                    c.fecha_cumplimiento, c.observaciones AS observaciones_compromiso,
                    COALESCE(NULLIF(u.nombre_completo, ''), u.username) AS funcionario
                FROM cartera.gestiones_cobro g
                JOIN cartera.tipos_gestion_cobro t USING (id_tipo_gestion_cobro)
                LEFT JOIN cartera.resultados_gestion_cobro r USING (id_resultado_gestion_cobro)
                LEFT JOIN hoja_vida.datos_personales p USING (id_datos_personal)
                LEFT JOIN seguridad.usuarios u ON u.id_usuario = g.fk_seguridad_creacion
                LEFT JOIN cartera.gestiones_cobro_compromisos c USING (id_gestion_cobro)
                WHERE g.id_cartera_credito = :credito
                    AND EXISTS (
                        SELECT 1 FROM cartera.vw_cartera_creditos_total v
                        WHERE v.id_cartera_credito = g.id_cartera_credito
                            AND v.id_agencia IN (:agencias)
                    )
                ORDER BY g.fecha_gestion DESC, g.hora_gestion DESC NULLS LAST,
                    g.id_gestion_cobro DESC, c.id_gestion_cobro_compromiso DESC
                """, parametros);
    }

}
