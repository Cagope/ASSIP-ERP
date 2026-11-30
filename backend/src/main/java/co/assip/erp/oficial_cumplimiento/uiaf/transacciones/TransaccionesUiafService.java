package co.assip.erp.oficial_cumplimiento.uiaf.transacciones;

import co.assip.erp.oficial_cumplimiento.uiaf.transacciones.dto.TransaccionUiafDTO;
import co.assip.erp.oficial_cumplimiento.uiaf.transacciones.dto.TransaccionesUiafRequestDTO;
import co.assip.erp.general.parametro.Parametro;
import co.assip.erp.general.parametro.ParametroRepository;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

/**
 * Etapa de consulta de candidatos: NO equivale al archivo regulatorio definitivo.
 * Las operaciones con origen ambiguo se excluyen hasta integrar su fuente real.
 */
@Service
@RequiredArgsConstructor
public class TransaccionesUiafService {
    private static final int CODIGO_MULTIPLES = 905;
    private static final int CODIGO_INDIVIDUALES = 906;
    private static final Set<String> MOVIMIENTOS_IDENTIFICABLES = Set.of(
            "001", "551", "334", "335", "881", "884", "885", "886");

    private final TransaccionesUiafRepository repository;
    private final UsuarioSesionService sesion;
    private final AccessValidator acceso;
    private final JdbcTemplate jdbc;
    private final ParametroRepository parametroRepository;

    public void validar(TransaccionesUiafRequestDTO solicitud, String permiso) {
        if (solicitud == null || solicitud.anio() == null || solicitud.mes() == null
                || solicitud.mes() < 1 || solicitud.mes() > 12) {
            throw new IllegalArgumentException("Año y mes son obligatorios.");
        }
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(sesion.idUsuario());
        acceso.validarAcceso(usuario, permiso);
        if (solicitud.idAgencia() != null) {
            sesion.validarAgencia(solicitud.idAgencia());
        }
    }

    @Transactional(readOnly = true)
    public List<TransaccionUiafDTO> consultar(TransaccionesUiafRequestDTO solicitud) {
        validar(solicitud, "UIAF_TRANSACCIONES_VIEW");
        List<Integer> agencias = agenciasPermitidas(solicitud.idAgencia());
        Map<Integer, Topes> topesPorAgencia = consultarTopes(agencias);
        LocalDate inicio = LocalDate.of(solicitud.anio(), solicitud.mes(), 1);
        var movimientos = repository.consultarMovimientosDepositos(inicio, inicio.plusMonths(1), agencias);
        // Solo movimientos cuyo significado operativo es explícito. No inferir medio de notas contables.
        var candidatos = movimientos.stream()
                .filter(m -> MOVIMIENTOS_IDENTIFICABLES.contains(m.codigoMovimiento()))
                .filter(m -> m.debito().signum() > 0 ^ m.credito().signum() > 0)
                .toList();
        Map<Integer, Persona> personas = consultarPersonas(candidatos.stream()
                .map(TransaccionesUiafRepository.MovimientoDeposito::idDatosPersonal)
                .distinct().toList());
        Map<String, BigDecimal> acumulados = new HashMap<>();
        for (var m : candidatos) {
            Persona p = personas.get(m.idDatosPersonal());
            if (p == null || p.documento().isBlank()) {
                throw new IllegalStateException("Falta titular de movimiento " + m.idExtracto());
            }
            String llave = m.idAgencia() + "|" + p.tipoDocumento() + "|" + p.documento() + "|" + naturaleza(m);
            acumulados.merge(llave, importe(m), BigDecimal::add);
        }
        List<TransaccionUiafDTO> salida = new ArrayList<>();
        long consecutivo = 0;
        for (var m : candidatos) {
            Persona p = personas.get(m.idDatosPersonal());
            String sentido = naturaleza(m);
            String llave = m.idAgencia() + "|" + p.tipoDocumento() + "|" + p.documento() + "|" + sentido;
            Topes topes = topesPorAgencia.get(m.idAgencia());
            boolean multiple = acumulados.get(llave).compareTo(topes.multiple()) >= 0;
            if (!multiple && importe(m).compareTo(topes.individual()) < 0) continue;
            // Códigos regulatorios pendientes de validación: no se inventan.
            salida.add(new TransaccionUiafDTO(++consecutivo, m.fecha(), "COP",
                    String.valueOf(m.idAgencia()), m.codigoProducto(),
                    sentido.equals("EGRESO") ? "1" : "2", importe(m),
                    medio(m.codigoMovimiento()), m.numeroCuenta(), p.documento(),
                    p.dv(), p.tipoDocumento(), p.apellidos(), p.nombres(), p.razon(),
                    "", "", BigDecimal.ZERO, multiple ? "M" : "I", "",
                    m.numeroComprobante(), m.codigoMovimiento(), m.idAgencia(),
                    m.idDatosPersonal(), "DEPOSITOS", "EXTRACTO",
                    "EXTRACTO:" + m.idExtracto()));
        }
        return salida;
    }

    private record Topes(BigDecimal multiple, BigDecimal individual) {}

    /**
     * Reutiliza la entidad y el repositorio de parámetros de ASSIP ERP.
     * Los topes se configuran por agencia y no tienen valores por defecto.
     */
    private Map<Integer, Topes> consultarTopes(List<Integer> agencias) {
        Map<Integer, Topes> resultado = new HashMap<>();
        for (Integer idAgencia : agencias) {
            BigDecimal multiple = obtenerTope(idAgencia, CODIGO_MULTIPLES);
            BigDecimal individual = obtenerTope(idAgencia, CODIGO_INDIVIDUALES);
            resultado.put(idAgencia, new Topes(multiple, individual));
        }
        return resultado;
    }

    private BigDecimal obtenerTope(Integer idAgencia, int codigo) {
        Parametro parametro = parametroRepository
                .findByIdAgenciaAndCodigoParametro(idAgencia, codigo)
                .orElseThrow(() -> new IllegalStateException(
                        "Falta el parámetro UIAF " + codigo + " para la agencia " + idAgencia));

        BigDecimal valor = parametro.getValorParametro();
        if (valor == null || valor.signum() <= 0) {
            throw new IllegalStateException(
                    "Valor inválido del parámetro UIAF " + codigo + " para la agencia " + idAgencia);
        }
        return valor;
    }

    private List<Integer> agenciasPermitidas(Integer agencia) {
        if (agencia != null) return List.of(agencia);
        if (sesion.tieneAccesoTotal()) {
            return jdbc.queryForList("SELECT id_agencia FROM general.datos_agencias", Integer.class);
        }
        List<Integer> autorizadas = sesion.agencias();
        return autorizadas == null ? List.of() : autorizadas.stream().filter(Objects::nonNull).distinct().toList();
    }

    private BigDecimal importe(TransaccionesUiafRepository.MovimientoDeposito m) {
        return m.credito().signum() > 0 ? m.credito() : m.debito();
    }

    private String naturaleza(TransaccionesUiafRepository.MovimientoDeposito m) {
        return m.credito().signum() > 0 ? "INGRESO" : "EGRESO";
    }

    private String medio(String codigo) {
        return switch (codigo) {
            case "001", "551", "335", "885" -> "EFECTIVO";
            case "881", "886" -> "CHEQUE";
            case "334", "884" -> "TRANSFERENCIA";
            default -> "SIN_CLASIFICAR";
        };
    }

    private record Persona(String tipoDocumento, String documento, String dv,
                           String nombres, String apellidos, String razon) {}

    private Map<Integer, Persona> consultarPersonas(List<Integer> ids) {
        Map<Integer, Persona> personas = new HashMap<>();
        for (int i = 0; i < ids.size(); i += 500) {
            List<Integer> bloque = ids.subList(i, Math.min(ids.size(), i + 500));
            String marcadores = String.join(",", Collections.nCopies(bloque.size(), "?"));
            jdbc.query("""
                    SELECT id_datos_personal, tipo_documento, documento, digito_verificacion,
                           nombres, primer_apellido, segundo_apellido, tipo_persona
                    FROM hoja_vida.datos_personales
                    WHERE id_datos_personal IN (%s)
                    """.formatted(marcadores), rs -> {
                String nombres = limpio(rs.getString("nombres"));
                String apellidos = (limpio(rs.getString("primer_apellido")) + " "
                        + limpio(rs.getString("segundo_apellido"))).trim();
                boolean juridica = "2".equals(rs.getString("tipo_persona"));
                personas.put(rs.getInt("id_datos_personal"), new Persona(
                        limpio(rs.getString("tipo_documento")), limpio(rs.getString("documento")),
                        limpio(rs.getString("digito_verificacion")), juridica ? "" : nombres,
                        juridica ? "" : apellidos, juridica ? nombres : ""));
            }, bloque.toArray());
        }
        return personas;
    }

    private String limpio(String valor) {
        return valor == null ? "" : valor.trim();
    }
}
