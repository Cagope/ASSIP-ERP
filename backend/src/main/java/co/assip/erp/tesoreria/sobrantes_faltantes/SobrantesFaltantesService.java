package co.assip.erp.tesoreria.sobrantes_faltantes;

import co.assip.erp.tesoreria.sobrantes_faltantes.dto.AjusteRequest;
import co.assip.erp.contabilidad.auxiliares_contables.ContabilidadRegistroService;
import co.assip.erp.contabilidad.auxiliares_contables.dto.MovimientoContableDTO;
import co.assip.erp.contabilidad.consecutivos_comprobantes.ConsecutivosComprobantesService;
import co.assip.erp.contabilidad.origen_comprobantes.dto.OrigenComprobanteDTO;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import co.assip.erp.general.agencia.AgenciaRepository;
import com.fasterxml.jackson.annotation.JsonIgnore;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SobrantesFaltantesService {
    private final SobrantesFaltantesRepository repository;
    private final ConsecutivosComprobantesService consecutivos;
    private final ContabilidadRegistroService contabilidad;
    private final UsuarioSesionService sesion;
    private final AgenciaRepository agencias;

    public List<SobrantesFaltantesRepository.CajaTrasladoAbierta> cajas(Integer agencia, LocalDate fecha) {
        SecurityUtils.validarAgencia(agencia);
        return repository.listarCajasTrasladoAbiertas(agencia, fecha);
    }

    public record Partida(Integer idCuenta, String codigo, String nombre,
                          BigDecimal debito, BigDecimal credito) {}
    public record Resultado(String tipoComprobante, String numeroComprobante,
                            String caja, LocalDate fecha, List<Partida> partidas,
                            @JsonIgnore String descripcionAuditoria) {}

    @Transactional
    public Resultado preview(AjusteRequest r) {
        return procesar(r, false);
    }

    @Transactional
    public Resultado aplicar(AjusteRequest r) {
        return procesar(r, true);
    }

    private Resultado procesar(AjusteRequest r, boolean aplicar) {
        if (r == null || r.idCaja() == null || r.idProvision() == null
                || r.fechaContable() == null || r.tipo() == null
                || r.idDatosPersonal() == null || r.idCuentaContrapartida() == null || r.valor() == null
                || r.valor().signum() <= 0 || r.valor().stripTrailingZeros().scale() > 2
                || r.concepto() == null || r.concepto().isBlank()
                || r.concepto().trim().length() > 100) {
            throw new IllegalArgumentException("Complete los datos del ajuste; concepto máximo 100 caracteres y valor positivo con hasta dos decimales.");
        }
        SecurityUtils.validarAgencia(r.idAgencia());
        var caja = repository.obtenerCajaConProvisionAbiertaConLock(
                r.idCaja(), r.idAgencia(), r.fechaContable());
        if (caja == null || !caja.idProvision().equals(r.idProvision())) {
            throw new IllegalStateException("La provisión seleccionada ya no está abierta.");
        }
        var cajero = repository.obtenerCajero(r.idCaja(), r.fechaContable());
        if (cajero == null || !cajero.idDatosPersonal().equals(r.idDatosPersonal())) {
            throw new IllegalArgumentException(
                    "La asignación activa del cajero no es única o cambió. Recargue las cajas.");
        }
        var cuenta = repository.cuenta(r.idAgencia(), r.idCuentaContrapartida());
        if (cuenta.id().equals(caja.idCuentaContableCaja())) {
            throw new IllegalArgumentException("La contrapartida debe ser diferente de la cuenta de Caja.");
        }
        boolean sobrante = r.tipo() == AjusteRequest.Tipo.SOBRANTE;
        String tipo = sobrante ? "CI" : "CE";
        BigDecimal valor = r.valor();
        BigDecimal cero = BigDecimal.ZERO;
        List<Partida> partidas = List.of(
                new Partida(caja.idCuentaContableCaja(), caja.codigoCuentaContableCaja(),
                        caja.nombreCuentaContableCaja(), sobrante ? valor : cero, sobrante ? cero : valor),
                new Partida(cuenta.id(), cuenta.codigo(), cuenta.nombre(),
                        sobrante ? cero : valor, sobrante ? valor : cero));
        if (!aplicar) {
            return new Resultado(tipo, null, caja.codigoCaja(), r.fechaContable(), partidas, null);
        }
        var agencia = agencias.findById(r.idAgencia()).orElseThrow(() ->
                new IllegalArgumentException("La agencia no existe."));
        Integer usuario = sesion.idUsuario();
        Integer tercero = cajero.idDatosPersonal();
        Long departamento = repository.obtenerDepartamentoOperativo("28");
        String proceso = sobrante ? "SOBRANTE_CAJA" : "FALTANTE_CAJA";
        Long operacion = repository.obtenerOperacionCaja(proceso);
        if (departamento == null || operacion == null) {
            throw new IllegalStateException("Falta parametrizar la operación de ajuste de Caja.");
        }
        String numero = consecutivos.generarNumeroDefinitivo(tipo, r.idAgencia(), usuario);
        if (numero == null || numero.isBlank()) {
            throw new IllegalStateException("No se pudo generar el consecutivo.");
        }
        // El movimiento ajusta el saldo del sistema, no implica entrega física.
        Long movimiento = repository.insertarMovimientoCaja(caja.idProvision(), r.idCaja(),
                departamento, operacion, proceso, tipo, numero, numero,
                sobrante ? "INGRESO" : "EGRESO", "EFECTIVO", valor, r.concepto().trim(), usuario);
        OrigenComprobanteDTO origen = new OrigenComprobanteDTO();
        origen.setOrigenTipo("AUTO");
        origen.setModuloOrigen("TESORERIA");
        origen.setProcesoOrigen(proceso);
        origen.setTablaOrigen("cajas.movimientos_caja");
        origen.setIdOrigen(movimiento);
        List<MovimientoContableDTO> movimientos = partidas.stream().map(p -> {
            MovimientoContableDTO m = new MovimientoContableDTO();
            m.setIdDatosPersonal(tercero);
            m.setIdCatalogoCuenta(p.idCuenta());
            m.setIdAgencia(r.idAgencia());
            m.setFechaAuxiliar(r.fechaContable());
            m.setTipoComprobante(tipo);
            m.setNumeroComprobante(numero);
            m.setDetalleMovimiento(r.concepto().trim());
            m.setValorDebito(p.debito());
            m.setValorCredito(p.credito());
            m.setValorBase(cero);
            m.setDocumentoSoporte(numero);
            m.setOrigenModulo("TESORERIA");
            m.setDocumentoOrigen(proceso);
            return m;
        }).toList();
        contabilidad.registrarComprobanteNuevo(r.idAgencia(), tipo, numero,
                r.concepto().trim(), origen, movimientos, usuario);
        repository.asociarComprobanteContable(movimiento, tipo, numero, usuario);
        // Datos de negocio obtenidos de la misma operación validada.
        var formato = java.text.NumberFormat.getNumberInstance(
                java.util.Locale.forLanguageTag("es-CO"));
        formato.setMinimumFractionDigits(2);
        formato.setMaximumFractionDigits(2);
        String descripcion = "Agencia=" + agencia.getCodigoAgencia().trim()
                + " - " + agencia.getNombreAgencia().trim()
                + " | Caja=" + caja.codigoCaja().trim() + " - " + caja.nombreCaja()
                + " | Fecha contable=" + r.fechaContable()
                + " | Cajero=" + cajero.documento() + " - " + cajero.nombre()
                + " | Valor=" + formato.format(valor)
                + " | Comprobante=" + tipo + "-" + numero.trim()
                + " | Concepto=" + r.concepto().trim();
        return new Resultado(tipo, numero, caja.codigoCaja(), r.fechaContable(),
                partidas, descripcion);
    }
}
