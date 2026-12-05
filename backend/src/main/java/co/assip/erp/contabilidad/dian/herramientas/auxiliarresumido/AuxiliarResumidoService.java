package co.assip.erp.contabilidad.dian.herramientas.auxiliarresumido;

import co.assip.erp.contabilidad.dian.herramientas.auxiliarresumido.dto.*;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import java.math.BigDecimal;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AuxiliarResumidoService {

    private final AuxiliarResumidoRepository repository;

    public List<Map<String, Object>> agencias() {
        return repository.agencias(SecurityUtils.getAgencias());
    }

    public record Resultado(
            String agencia,
            AuxiliarResumidoTotalesDTO totales,
            List<AuxiliarResumidoFilaDTO> filas,
            List<AuxiliarResumidoAlertaDTO> alertas
    ) {
        public AuxiliarResumidoResponseDTO vistaPrevia() {
            return new AuxiliarResumidoResponseDTO(agencia, totales,
                    filas.stream().limit(200).toList(), alertas.size());
        }
    }

    @Transactional(readOnly = true)
    public Resultado consultar(AuxiliarResumidoRequestDTO filtro) {
        if (filtro == null || filtro.idAgencia() == null
                || filtro.desde() == null || filtro.hasta() == null
                || filtro.desde().isAfter(filtro.hasta())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Agencia y rango de fechas válidos son obligatorios");
        }

        if (filtro.modalidad() != null
                && !Set.of("RESUMIDO", "DETALLADO").contains(filtro.modalidad())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Modalidad no válida");
        }

        // El valor 0 representa exclusivamente las agencias autorizadas.
        var seleccion = agencias().stream()
                .filter(a -> filtro.idAgencia() == 0
                        || filtro.idAgencia().equals(((Number) a.get("id_agencia")).intValue()))
                .toList();
        if (seleccion.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Agencia no autorizada");
        }
        var ids = seleccion.stream()
                .map(a -> ((Number) a.get("id_agencia")).intValue()).toList();
        String agencia = filtro.idAgencia() == 0 ? "00 - TODAS LAS AGENCIAS AUTORIZADAS"
                : texto(seleccion.get(0), "codigo_agencia") + " - "
                    + texto(seleccion.get(0), "nombre_agencia");

        List<AuxiliarResumidoFilaDTO> filas = new ArrayList<>();
        Map<Object, AuxiliarResumidoAlertaDTO> alertas = new LinkedHashMap<>();
        Set<String> cuentas = new HashSet<>();
        Set<Object> terceros = new HashSet<>();
        BigDecimal debitos = BigDecimal.ZERO;
        BigDecimal creditos = BigDecimal.ZERO;
        long movimientos = 0;
        long netoCero = 0;

        for (var dato : repository.consultar(filtro, ids)) {
            var fila = convertir(dato);
            filas.add(fila);
            cuentas.add(fila.cuenta());
            Object tercero = dato.get("id_datos_personal");
            if (tercero != null) {
                terceros.add(tercero);
            }
            debitos = debitos.add(fila.totalDebitos());
            creditos = creditos.add(fila.totalCreditos());
            movimientos += fila.cantidadMovimientos();
            if (fila.movimientoNeto().signum() == 0) {
                netoCero++;
            }
            var alerta = alerta(fila, texto(dato, "tipo_persona"));
            if (alerta != null) {
                alertas.putIfAbsent(tercero, alerta);
            }
        }
        var totales = new AuxiliarResumidoTotalesDTO(filas.size(), cuentas.size(),
                terceros.size(), movimientos, debitos, creditos,
                debitos.subtract(creditos), netoCero);
        return new Resultado(agencia, totales, filas, new ArrayList<>(alertas.values()));
    }

    // Transformación de datos sin sustituir información faltante.
    private AuxiliarResumidoFilaDTO convertir(Map<String, Object> dato) {
        boolean natural = texto(dato, "tipo_persona").equals("1");
        boolean juridica = texto(dato, "tipo_persona").equals("2");
        String[] nombres = texto(dato, "nombres").split("\\s+", 2);
        String naturaleza = texto(dato, "naturaleza");
        BigDecimal debito = (BigDecimal) dato.get("debitos");
        BigDecimal credito = (BigDecimal) dato.get("creditos");
        BigDecimal neto = naturaleza.equals("C")
                ? credito.subtract(debito) : debito.subtract(credito);
        return new AuxiliarResumidoFilaDTO(
                texto(dato, "cuenta"), texto(dato, "nombre_cuenta"), naturaleza,
                tipoDian(texto(dato, "tipo_documento")), texto(dato, "documento"),
                texto(dato, "dv"), natural ? texto(dato, "primer_apellido") : "",
                natural ? texto(dato, "segundo_apellido") : "",
                natural ? nombres[0] : "", natural && nombres.length > 1 ? nombres[1] : "",
                juridica ? texto(dato, "nombres") : "", texto(dato, "direccion"),
                texto(dato, "departamento"), texto(dato, "ciudad"), texto(dato, "pais"),
                debito, credito, neto,
                ((Number) dato.get("movimientos")).longValue(),
                texto(dato, "agencia"),
                texto(dato, "fecha"),
                texto(dato, "tipo_comprobante"),
                texto(dato, "numero_comprobante"),
                texto(dato, "detalle_movimiento"));
    }

    private AuxiliarResumidoAlertaDTO alerta(AuxiliarResumidoFilaDTO f, String tipoPersona) {
        List<String> faltantes = new ArrayList<>();
        verificar(faltantes, "TIPO DOCUMENTO DIAN", f.tipoDocumento());
        verificar(faltantes, "DOCUMENTO", f.documento());
        if (f.tipoDocumento().equals("31")) {
            verificar(faltantes, "DV", f.dv());
        }
        if (tipoPersona.equals("1")) {
            verificar(faltantes, "PRIMER APELLIDO", f.primerApellido());
            verificar(faltantes, "PRIMER NOMBRE", f.primerNombre());
        } else if (tipoPersona.equals("2")) {
            verificar(faltantes, "RAZON SOCIAL", f.razonSocial());
        } else {
            faltantes.add("TIPO PERSONA");
        }
        verificar(faltantes, "DIRECCION", f.direccion());
        verificar(faltantes, "DEPARTAMENTO", f.departamento());
        verificar(faltantes, "CIUDAD", f.ciudad());
        verificar(faltantes, "PAIS", f.pais());
        String nombre = String.join(" ", f.primerNombre(), f.segundoNombre(),
                f.primerApellido(), f.segundoApellido(), f.razonSocial()).trim();
        return faltantes.isEmpty() ? null : new AuxiliarResumidoAlertaDTO(
                f.documento(), nombre, String.join(" | ", faltantes));
    }

    private void verificar(List<String> faltantes, String campo, String valor) {
        if (valor.isBlank()) {
            faltantes.add(campo);
        }
    }

    private String texto(Map<String, Object> dato, String campo) {
        return Objects.toString(dato.get(campo), "").trim();
    }

    private String tipoDian(String tipo) {
        return switch (tipo) {
            case "R" -> "11";
            case "T" -> "12";
            case "C" -> "13";
            case "E" -> "21";
            case "N" -> "31";
            default -> "";
        };
    }
}
