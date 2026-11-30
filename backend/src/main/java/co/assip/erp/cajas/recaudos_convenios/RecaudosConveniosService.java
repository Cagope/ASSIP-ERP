package co.assip.erp.cajas.recaudos_convenios;

import co.assip.erp.cajas.recaudos_convenios.dto.RecaudoConvenioConvenioDTO;
import co.assip.erp.cajas.recaudos_convenios.dto.RecaudoConvenioDTO;
import co.assip.erp.cajas.recaudos_convenios.dto.RecaudoConvenioRequestDTO;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;

import co.assip.erp.cajas.captura_depositos.CajaCapturaDepositosRepository;
import co.assip.erp.cajas.captura_depositos.dto.CajaCapturaDepositosCuentaDTO;
import co.assip.erp.contabilidad.consecutivos_comprobantes.ConsecutivosComprobantesService;
import co.assip.erp.contabilidad.auxiliares_contables.ContabilidadRegistroService;
import co.assip.erp.contabilidad.auxiliares_contables.dto.MovimientoContableDTO;
import co.assip.erp.contabilidad.origen_comprobantes.dto.OrigenComprobanteDTO;
import java.util.ArrayList;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RecaudosConveniosService {

    private final RecaudosConveniosRepository repository;
    private final UsuarioSesionService usuarioSesionService;
    private final CajaCapturaDepositosRepository depositosRepository;
    private final ConsecutivosComprobantesService consecutivosService;
    private final ContabilidadRegistroService contabilidadService;

    public List<RecaudoConvenioConvenioDTO> listarConveniosActivos(
            Integer idAgencia
    ) {

        if (idAgencia == null) {
            throw new RuntimeException("La agencia es obligatoria.");
        }

        return repository.listarConveniosActivos(idAgencia);
    }

    public List<RecaudoConvenioDTO> listarPorProvision(
            Long idProvision
    ) {

        if (idProvision == null) {
            throw new RuntimeException("La provisión es obligatoria.");
        }

        return repository.listarPorProvision(idProvision);
    }

    @Transactional
    public RecaudoConvenioDTO aplicar(
            RecaudoConvenioRequestDTO request
    ) {

        validar(request);

        Integer idUsuario =
                usuarioSesionService.idUsuario();

        RecaudoConvenioConvenioDTO convenio = repository.obtenerConvenioActivo(request.getIdConvenio());
        Integer agenciaCaja = repository.obtenerAgenciaProvision(request.getIdProvision());
        if (agenciaCaja == null || !agenciaCaja.equals(convenio.getIdAgencia())) {
            throw new IllegalStateException("El convenio y la caja deben pertenecer a la misma agencia.");
        }
        Long idCaja = repository.obtenerCajaProvision(request.getIdProvision());
        CajaCapturaDepositosCuentaDTO cuenta = depositosRepository.obtenerCuenta(convenio.getIdCuentaAhorro());
        if (cuenta == null || cuenta.getIdDatosPersonal() == null) {
            throw new IllegalStateException("La cuenta del convenio no tiene titular válido.");
        }
        Integer cuentaCaja = depositosRepository.obtenerCuentaContableCaja(idCaja);
        if (cuentaCaja == null) {
            throw new IllegalStateException("La caja no tiene cuenta contable configurada.");
        }
        Integer cuentaProducto = resolverCuentaProducto(cuenta);
        Long departamento = repository.obtenerDepartamentoDepositos();
        Long operacion = repository.obtenerOperacionCaja("CIERRE_RECAUDOS");
        if (departamento == null || operacion == null) {
            throw new IllegalStateException("Falta parametrizar la operación de recaudos de Caja.");
        }

        Long id = repository.guardar(request, idUsuario);
        String numeroRC = consecutivosService.generarNumeroDefinitivo("RC", agenciaCaja, idUsuario);
        String factura = request.getNumeroFactura().trim();
        String concepto = "Recaudo convenio " + convenio.getCodigoConvenio()
                + " factura " + factura + " cuenta " + convenio.getCodigoCuenta();
        java.time.LocalDate fecha = repository.obtenerFechaProvision(request.getIdProvision());

        List<MovimientoContableDTO> movimientos = new ArrayList<>();
        movimientos.add(linea(cuentaCaja, agenciaCaja, cuenta.getIdDatosPersonal(), fecha,
                request.getValorRecaudo(), BigDecimal.ZERO, concepto));
        movimientos.add(linea(cuentaProducto, agenciaCaja, cuenta.getIdDatosPersonal(), fecha,
                BigDecimal.ZERO, request.getValorRecaudo(), concepto));

        OrigenComprobanteDTO origen = new OrigenComprobanteDTO();
        origen.setOrigenTipo("AUTO");
        origen.setModuloOrigen("CAJAS");
        origen.setProcesoOrigen("RECAUDOS_CONVENIOS");
        origen.setTablaOrigen("cajas.recaudos_convenios");
        origen.setIdOrigen(id);
        contabilidadService.registrarComprobante(agenciaCaja, "RC", numeroRC,
                concepto.length() > 250 ? concepto.substring(0, 250) : concepto,
                origen, movimientos, idUsuario);

        repository.insertarMovimientoCaja(request.getIdProvision(), idCaja,
                departamento, operacion, "CAJAS", "RECAUDOS_CONVENIOS",
                "cajas.recaudos_convenios", id, "RC", numeroRC,
                convenio.getCodigoCuenta(), "INGRESO", "EFECTIVO",
                request.getValorRecaudo(), concepto, idUsuario);
        repository.actualizarSaldoCuenta(convenio.getIdCuentaAhorro(),
                request.getValorRecaudo(), idUsuario);
        repository.insertarExtractoCuentaAhorro(convenio.getIdCuentaAhorro(),
                fecha, "RC", numeroRC, "001", request.getValorRecaudo(),
                concepto, idUsuario);
        repository.marcarAplicado(id, numeroRC, idUsuario);
        return repository.obtener(id);
    }

    private Integer resolverCuentaProducto(CajaCapturaDepositosCuentaDTO cuenta) {
        Integer corto = cuenta.getIdCatalogoCuentaCorto();
        Integer largo = cuenta.getIdCatalogoCuentaLargo();
        if (corto != null && corto.equals(largo)) return corto;
        Integer plazo = cuenta.getPlazoCuenta();
        if (plazo == null) {
            throw new IllegalStateException("La forma de ahorro requiere plazo para definir su cuenta contable.");
        }
        Integer resultado = plazo <= 12 ? corto : largo;
        if (resultado == null) {
            throw new IllegalStateException("La forma de ahorro no tiene cuenta contable configurada.");
        }
        return resultado;
    }

    private MovimientoContableDTO linea(Integer cuenta, Integer agencia, Long titular,
                                         java.time.LocalDate fecha, BigDecimal debito,
                                         BigDecimal credito, String concepto) {
        MovimientoContableDTO movimiento = new MovimientoContableDTO();
        movimiento.setIdCatalogoCuenta(cuenta);
        movimiento.setIdAgencia(agencia);
        movimiento.setIdDatosPersonal(Math.toIntExact(titular));
        movimiento.setFechaAuxiliar(fecha);
        movimiento.setDetalleMovimiento(concepto.length() > 100 ? concepto.substring(0, 100) : concepto);
        movimiento.setValorDebito(debito);
        movimiento.setValorCredito(credito);
        movimiento.setValorBase(BigDecimal.ZERO);
        return movimiento;
    }

    private void validar(
            RecaudoConvenioRequestDTO request
    ) {

        if (request == null) {
            throw new RuntimeException("No se recibió información del recaudo.");
        }

        if (request.getIdProvision() == null) {
            throw new RuntimeException("La provisión es obligatoria.");
        }

        if (!repository.existeProvisionAbierta(request.getIdProvision())) {
            throw new RuntimeException("La provisión no existe o no está abierta.");
        }

        if (request.getIdConvenio() == null) {
            throw new RuntimeException("El convenio es obligatorio.");
        }

        RecaudoConvenioConvenioDTO convenio =
                repository.obtenerConvenioActivo(
                        request.getIdConvenio()
                );

        if (convenio == null) {
            throw new RuntimeException("El convenio no existe o no está activo.");
        }

        if (isBlank(request.getNumeroFactura())) {
            throw new RuntimeException("El número de factura es obligatorio.");
        }

        if (request.getNumeroFactura() != null && request.getNumeroFactura().trim().length() > 120) {
            throw new RuntimeException("La factura no puede superar 120 caracteres.");
        }

        if (request.getValorRecaudo() == null
                || request.getValorRecaudo().compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("El valor del recaudo debe ser mayor a cero.");
        }
    }

    private boolean isBlank(
            String value
    ) {
        return value == null
                || value.trim().isEmpty();
    }
}