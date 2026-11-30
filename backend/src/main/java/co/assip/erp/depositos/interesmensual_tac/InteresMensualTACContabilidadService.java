package co.assip.erp.depositos.interesmensual_tac;

import co.assip.erp.contabilidad.auxiliares_contables.ContabilidadRegistroService;
import co.assip.erp.contabilidad.auxiliares_contables.dto.MovimientoContableDTO;
import co.assip.erp.contabilidad.origen_comprobantes.dto.OrigenComprobanteDTO;
import co.assip.erp.contabilidad.plan_cuentas.PlanCuenta;
import co.assip.erp.contabilidad.plan_cuentas.PlanCuentaRepository;
import co.assip.erp.depositos.interesmensual_tac.dto.InteresMensualTACEntradaDTO;
import co.assip.erp.depositos.interesmensual_tac.dto.InteresMensualTACItemDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class InteresMensualTACContabilidadService {

    private final NamedParameterJdbcTemplate jdbc;
    private final PlanCuentaRepository planCuentaRepository;
    private final ContabilidadRegistroService contabilidadRegistroService;

    public void registrarComprobante(
            InteresMensualTACEntradaDTO input,
            List<InteresMensualTACItemDTO> lista,
            Integer idUsuario
    ) {

        Map<String, Object> forma = jdbc.queryForMap("""
            SELECT
                codigo_forma,
                nombre_forma,
                tasa_interes_forma::numeric AS tasa_interes_forma,
                valor_minimo::numeric AS valor_minimo,

                cuenta_gasto,
                cuenta_forma_corto,
                cuenta_retencion_fuente

            FROM depositos.formas_ahorro
            WHERE id_forma_ahorro = :formaId
        """, Map.of("formaId", input.getFormaId()));

        String codigoForma =
                String.valueOf(forma.get("codigo_forma"));

        String nombreForma =
                String.valueOf(forma.get("nombre_forma"));

        BigDecimal tasaInteres =
                (BigDecimal) forma.get("tasa_interes_forma");

        BigDecimal valorMinimo =
                (BigDecimal) forma.get("valor_minimo");

        Integer idCuentaGasto =
                ((Number) forma.get("cuenta_gasto")).intValue();

        Integer idCuentaForma =
                ((Number) forma.get("cuenta_forma_corto")).intValue();

        Integer idCuentaRetencion =
                forma.get("cuenta_retencion_fuente") != null
                        ? ((Number) forma.get("cuenta_retencion_fuente")).intValue()
                        : null;

        // Evitar comprobantes aparentemente cuadrados con gasto y pasivo en la misma cuenta.
        if (idCuentaGasto.equals(idCuentaForma)) {
            throw new IllegalStateException(
                    "La forma de ahorro " + codigoForma + " - " + nombreForma
                            + " tiene la misma cuenta contable para gasto de intereses "
                            + "y ahorro (id=" + idCuentaGasto + "). "
                            + "Revise la parametrizacion antes de aplicar intereses TAC."
            );
        }

        PlanCuenta cuentaGasto = planCuentaRepository.findById(idCuentaGasto)
                .orElseThrow(() -> new RuntimeException(
                        "No existe cuenta gasto id: " + idCuentaGasto
                ));

        PlanCuenta cuentaForma = planCuentaRepository.findById(idCuentaForma)
                .orElseThrow(() -> new RuntimeException(
                        "No existe cuenta forma id: " + idCuentaForma
                ));

        PlanCuenta cuentaRetencion = null;

        if (idCuentaRetencion != null) {
            cuentaRetencion = planCuentaRepository.findById(idCuentaRetencion)
                    .orElseThrow(() -> new RuntimeException(
                            "No existe cuenta retención id: " + idCuentaRetencion
                    ));
        }

        List<MovimientoContableDTO> movimientos = new ArrayList<>();

        for (InteresMensualTACItemDTO item : lista) {

            if (item.getIdDatosPersonal() == null) {
                throw new RuntimeException(
                        "La cuenta "
                                + item.getCodigoCuenta()
                                + " no tiene idDatosPersonal para contabilizar."
                );
            }

            String detalleBase =
                    "LIQ INT MENSUAL TAC CTA "
                            + item.getCodigoCuenta();

            if (mayorCero(item.getInteresBruto())) {

                MovimientoContableDTO debitoGasto =
                        new MovimientoContableDTO();

                debitoGasto.setIdCatalogoCuenta(
                        cuentaGasto.getId()
                );

                debitoGasto.setIdDatosPersonal(
                        item.getIdDatosPersonal()
                );

                debitoGasto.setFechaAuxiliar(
                        input.getFechaProceso()
                );

                debitoGasto.setDetalleMovimiento(
                        detalleBase
                );

                debitoGasto.setValorDebito(
                        nvl(item.getInteresBruto())
                );

                debitoGasto.setValorCredito(
                        BigDecimal.ZERO
                );

                debitoGasto.setValorBase(
                        nvl(item.getInteresBruto())
                );

                movimientos.add(debitoGasto);
            }

            if (mayorCero(item.getInteresNeto())) {

                MovimientoContableDTO creditoAhorro =
                        new MovimientoContableDTO();

                creditoAhorro.setIdCatalogoCuenta(
                        cuentaForma.getId()
                );

                creditoAhorro.setIdDatosPersonal(
                        item.getIdDatosPersonal()
                );

                creditoAhorro.setFechaAuxiliar(
                        input.getFechaProceso()
                );

                creditoAhorro.setDetalleMovimiento(
                        detalleBase
                );

                creditoAhorro.setValorDebito(
                        BigDecimal.ZERO
                );

                creditoAhorro.setValorCredito(
                        nvl(item.getInteresNeto())
                );

                creditoAhorro.setValorBase(
                        nvl(item.getInteresNeto())
                );

                movimientos.add(creditoAhorro);
            }

            if (
                    cuentaRetencion != null
                            && mayorCero(item.getRetencion())
            ) {

                MovimientoContableDTO creditoRetencion =
                        new MovimientoContableDTO();

                creditoRetencion.setIdCatalogoCuenta(
                        cuentaRetencion.getId()
                );

                creditoRetencion.setIdDatosPersonal(
                        item.getIdDatosPersonal()
                );

                creditoRetencion.setFechaAuxiliar(
                        input.getFechaProceso()
                );

                creditoRetencion.setDetalleMovimiento(
                        "RET INT MENSUAL TAC CTA "
                                + item.getCodigoCuenta()
                );

                creditoRetencion.setValorDebito(
                        BigDecimal.ZERO
                );

                creditoRetencion.setValorCredito(
                        nvl(item.getRetencion())
                );

                creditoRetencion.setValorBase(
                        nvl(item.getRetencion())
                );

                movimientos.add(creditoRetencion);
            }
        }

        if (movimientos.isEmpty()) {
            return;
        }

        String conceptoComprobante =
                "LIQ INT MENSUAL TAC "
                        + codigoForma
                        + " "
                        + nombreForma
                        + " TASA "
                        + tasaInteres
                        + "% MIN "
                        + valorMinimo
                        + " "
                        + input.getFechaLiquidacion();

        OrigenComprobanteDTO origen =
                new OrigenComprobanteDTO();

        origen.setOrigenTipo("AUTO");
        origen.setModuloOrigen("DEPOSITOS");
        origen.setProcesoOrigen("INTERES_MENSUAL_TAC");
        origen.setTablaOrigen(
                "depositos.liquidaciones_intereses_control"
        );

        contabilidadRegistroService.registrarComprobante(
                input.getAgenciaId(),
                input.getTipoComprobante(),
                input.getNumeroComprobante(),
                conceptoComprobante,
                origen,
                movimientos,
                idUsuario
        );
    }

    private boolean mayorCero(BigDecimal value) {
        return nvl(value).compareTo(BigDecimal.ZERO) > 0;
    }

    private BigDecimal nvl(BigDecimal value) {
        return value == null
                ? BigDecimal.ZERO
                : value;
    }
}