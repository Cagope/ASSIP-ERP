package co.assip.erp.depositos.apertura_cuentas;

import co.assip.erp.depositos.apertura_cuentas.dto.AperturaCuentaItemDTO;
import co.assip.erp.depositos.apertura_cuentas.dto.AperturaCuentasEntradaDTO;
import co.assip.erp.depositos.apertura_cuentas.dto.AperturaCuentasRespuestaDTO;

import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AperturaCuentasService {

    private final AperturaCuentasRepository repo;
    private final UsuarioSesionService usuarioSesionService;

    // ============================================================
    // 🔹 0. VALIDAR (para el botón Gestionar)
    // ============================================================
    public AperturaCuentasRespuestaDTO validarApertura(Integer idPersona, Integer idAgencia) {

        AperturaCuentasRespuestaDTO res = new AperturaCuentasRespuestaDTO();

        if (idPersona == null || idPersona <= 0) {
            res.setOk(false);
            res.setMensaje("Asociado no válido.");
            return res;
        }

        // 1) Tiene cuentas con saldo
        int cuentasConSaldo = repo.contarCuentasConSaldo(idPersona);
        if (cuentasConSaldo > 0) {
            res.setOk(false);
            res.setMensaje("El asociado tiene cuentas con saldo. No es posible abrir nuevas cuentas.");
            return res;
        }

        // 2) Ya tiene aportes activos
        boolean tieneAportesActivos = repo.tieneAportesActivos(idPersona);
        if (tieneAportesActivos) {
            res.setOk(false);
            res.setMensaje("El asociado ya tiene una cuenta de APORTES activa.");
            return res;
        }

        // 3) NUEVO: validar cuentas ACTIVAS en la misma agencia, aunque saldo = 0
        boolean tieneCuentaActivaAgencia = repo.existeCuentaActivaEnAgencia(idPersona, idAgencia);
        if (tieneCuentaActivaAgencia) {
            res.setOk(false);
            res.setMensaje("El asociado ya tiene una cuenta activa en esta agencia.");
            return res;
        }

        // ✔ Pasa todas las validaciones
        res.setOk(true);
        res.setMensaje("OK");
        return res;
    }

    // ============================================================
    // 🔹 1. LISTAR FORMAS (solo para llenar combo, no valida)
    // ============================================================
    public List<AperturaCuentaItemDTO> listarFormas(Integer idPersona, Integer idAgencia) {
        usuarioSesionService.validarAgencia(idAgencia);
        boolean tieneAportesActivos = repo.tieneAportesActivos(idPersona);
        var lista = repo.listarFormasDisponibles(idPersona, idAgencia);
        lista.removeIf(x -> !idAgencia.equals(x.getIdAgencia()));

        if (tieneAportesActivos) {
            lista.stream()
                    .filter(x -> "01".equals(x.getCodigoForma()))
                    .forEach(x -> x.setObservacion("⚠️ Ya posee cuenta de aportes con saldo/activa"));
        }

        return lista;
    }

    // ============================================================
    // 🔹 2. CREAR DOS CUENTAS EN TRANSACCIÓN
    // ============================================================
    @Transactional
    public AperturaCuentasRespuestaDTO crear(AperturaCuentasEntradaDTO dto) {

        AperturaCuentasRespuestaDTO res = new AperturaCuentasRespuestaDTO(); // ✅ PRIMERO

        Integer idUsuario =
                usuarioSesionService.idUsuario();

        if (dto.getIdDatosPersonal() == null || dto.getIdDatosPersonal() <= 0) {
            res.setOk(false);
            res.setMensaje("Asociado no válido.");
            return res;
        }

        Integer idAgencia = dto.getIdAgenciaUsuario();
        if (idAgencia == null || idAgencia <= 0) {
            res.setOk(false);
            res.setMensaje("Seleccione una agencia de apertura.");
            return res;
        }
        usuarioSesionService.validarAgencia(idAgencia);

        Integer idPersona = dto.getIdDatosPersonal();
        Integer idFormaAhorroSeleccionada = dto.getIdFormaAhorro();

        var formasAgencia = repo.listarFormasDisponibles(idPersona, idAgencia);
        boolean aportesConfigurados = formasAgencia.stream().anyMatch(f ->
                idAgencia.equals(f.getIdAgencia()) && "01".equals(f.getCodigoForma()));
        boolean formaValida = idFormaAhorroSeleccionada != null && formasAgencia.stream().anyMatch(f ->
                idAgencia.equals(f.getIdAgencia()) && idFormaAhorroSeleccionada.equals(f.getIdFormaAhorro()));
        if (!aportesConfigurados || !formaValida) {
            res.setOk(false);
            res.setMensaje("Las formas de ahorro no corresponden a la agencia seleccionada.");
            return res;
        }

        // 🔥 CUENTA 1 — APORTES
        Integer consecutivoAportes =
                repo.incrementarYObtenerConsecutivo(1, idAgencia);

        String codigoAportes = String.format("%06d", consecutivoAportes);

        Integer idCuentaAportes = repo.crearCuenta(
                1,
                idPersona,
                idAgencia,
                codigoAportes,
                "N",
                false,
                idUsuario
        );

        repo.guardarApoderadoBasico(
                idCuentaAportes,
                dto.getDocumentoApoderadoAportes(),
                dto.getNombreApoderadoAportes(),
                dto.getTelefonoApoderadoAportes(),
                dto.getCelularApoderadoAportes(),
                idUsuario
        );

        // 🔥 CUENTA 2 — FORMA SELECCIONADA
        boolean esAportes = idFormaAhorroSeleccionada != null && idFormaAhorroSeleccionada == 1;

        String gmf = dto.getGmf();
        Boolean retencion = dto.getRetencion();

        if (esAportes) {
            gmf = "N";
            retencion = false;
        }

        Integer consecutivoAhorro =
                repo.incrementarYObtenerConsecutivo(idFormaAhorroSeleccionada, idAgencia);

        String codigoAhorro = String.format("%06d", consecutivoAhorro);

        Integer idCuentaAhorro = repo.crearCuenta(
                idFormaAhorroSeleccionada,
                idPersona,
                idAgencia,
                codigoAhorro,
                gmf,
                retencion,
                idUsuario
        );

        repo.guardarApoderadoBasico(
                idCuentaAhorro,
                dto.getDocumentoApoderadoAhorro(),
                dto.getNombreApoderadoAhorro(),
                dto.getTelefonoApoderadoAhorro(),
                dto.getCelularApoderadoAhorro(),
                idUsuario
        );

        res.setOk(true);
        res.setIdCuentaAhorro(idCuentaAhorro);
        res.setCodigoCuenta(codigoAhorro);
        res.setCodigoCuentaAportes(codigoAportes);
        res.setMensaje("✔ Se crearon las dos cuentas correctamente.");

        return res;
    }

}
