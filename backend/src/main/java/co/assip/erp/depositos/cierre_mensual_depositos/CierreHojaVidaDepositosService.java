package co.assip.erp.depositos.cierre_mensual_depositos;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Finalización de la fotografía de Hoja de Vida asociada al cierre de Depósitos.
 * No exige estado definitivo de Cartera ni modifica sus fotografías.
 */
@Service
@RequiredArgsConstructor
public class CierreHojaVidaDepositosService {

    private final NamedParameterJdbcTemplate jdbc;

    @Transactional(readOnly = true)
    public void validarFotografia(LocalDate fechaCorte) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("fechaCorte", fechaCorte);

        List<Map<String, Object>> filas = jdbc.queryForList("""
                SELECT hv.id_cierre_hoja_vida,
                       hv.estado,
                       hv.cantidad_personas,
                       (SELECT COUNT(*)
                          FROM hoja_vida.cierres_hoja_vida_personas p
                         WHERE p.id_cierre_hoja_vida = hv.id_cierre_hoja_vida) AS personas,
                       (SELECT COUNT(*)
                          FROM hoja_vida.cierres_hoja_vida_bienes b
                         WHERE b.id_cierre_hoja_vida = hv.id_cierre_hoja_vida) AS bienes,
                       (SELECT COUNT(*)
                          FROM hoja_vida.cierres_hoja_vida_bienes_personas bp
                          JOIN hoja_vida.cierres_hoja_vida_bienes b
                            ON b.id_cierre_hoja_vida_bien = bp.id_cierre_hoja_vida_bien
                         WHERE b.id_cierre_hoja_vida = hv.id_cierre_hoja_vida) AS relaciones,
                       (SELECT COUNT(*)
                          FROM hoja_vida.cierres_hoja_vida_bienes b
                         WHERE b.id_cierre_hoja_vida = hv.id_cierre_hoja_vida
                           AND NOT EXISTS (
                               SELECT 1
                                 FROM hoja_vida.cierres_hoja_vida_bienes_personas bp
                                WHERE bp.id_cierre_hoja_vida_bien = b.id_cierre_hoja_vida_bien
                           )) AS bienes_sin_propietario
                  FROM hoja_vida.cierres_hoja_vida hv
                 WHERE hv.fecha_corte = :fechaCorte
                """, params);

        if (filas.size() != 1) {
            throw new IllegalStateException(
                    "Debe existir una única fotografía de Hoja de Vida para " + fechaCorte + ".");
        }

        Map<String, Object> f = filas.get(0);
        String estado = String.valueOf(f.get("estado")).trim();
        if (!"P".equals(estado) && !"D".equals(estado)) {
            throw new IllegalStateException("Estado de Hoja de Vida no permitido: " + estado);
        }

        long esperadas = numero(f, "cantidad_personas");
        long fotografiadas = numero(f, "personas");
        long bienes = numero(f, "bienes");
        long relaciones = numero(f, "relaciones");
        long sinPropietario = numero(f, "bienes_sin_propietario");

        if (esperadas <= 0 || esperadas != fotografiadas
                || (bienes > 0 && relaciones < bienes) || sinPropietario != 0) {
            throw new IllegalStateException(
                    "Fotografía de Hoja de Vida inconsistente para " + fechaCorte
                    + ": personas " + fotografiadas + "/" + esperadas
                    + ", bienes " + bienes + ", relaciones " + relaciones
                    + ", bienes sin propietario " + sinPropietario + ".");
        }
    }

    @Transactional
    public void cerrarDefinitivo(LocalDate fechaCorte, Integer idUsuario) {
        validarFotografia(fechaCorte);

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("fechaCorte", fechaCorte)
                .addValue("idUsuario", idUsuario);

        int actualizados = jdbc.update("""
                UPDATE hoja_vida.cierres_hoja_vida
                   SET estado = 'D',
                       fk_seguridad_edicion = :idUsuario,
                       fecha_edicion = CURRENT_TIMESTAMP
                 WHERE fecha_corte = :fechaCorte
                   AND estado = 'P'
                """, params);

        if (actualizados == 0) {
            // Ya definitiva: se validó arriba; operación idempotente.
            return;
        }
        if (actualizados != 1) {
            throw new IllegalStateException("No se pudo finalizar Hoja de Vida para " + fechaCorte);
        }
    }

    private long numero(Map<String, Object> fila, String campo) {
        return ((Number) fila.get(campo)).longValue();
    }
}
