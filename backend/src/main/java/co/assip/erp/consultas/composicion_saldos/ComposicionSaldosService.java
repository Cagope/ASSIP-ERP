package co.assip.erp.consultas.composicion_saldos;

import co.assip.erp.seguridad.sesion.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ComposicionSaldosService {
    private final ComposicionSaldosDepositosRepository depositos;
    private final ComposicionSaldosRepository perfiles;
    private final ComposicionSaldosCarteraRepository cartera;
    private final ComposicionSaldosCdatRepository cdat;

    public record Categoria(String codigo, String nombreForma, String categoria, long personas,
                            BigDecimal saldo) {}

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public List<Categoria> consultarDepositos(LocalDate corte, Integer agencia,
                                               TipoComposicion tipo) {
        if (corte == null || corte.isAfter(LocalDate.now()) || tipo == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Filtros inválidos");
        }
        var ids = SecurityUtils.getAgencias().stream().distinct().toList();
        if (ids.isEmpty() || (agencia != null && agencia != 0 && !ids.contains(agencia))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Agencia no autorizada");
        }
        var filas = depositos.consultar(corte,
                agencia == null || agencia == 0 ? ids : List.of(agencia));
        return agrupar(filas, tipo);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public List<Categoria> consultarProducto(LocalDate corte, Integer agencia,
                                             TipoComposicion tipo, String producto) {
        if (corte == null || corte.isAfter(LocalDate.now()) || tipo == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Filtros inválidos");
        }
        var ids = SecurityUtils.getAgencias().stream().distinct().toList();
        if (ids.isEmpty() || (agencia != null && agencia != 0 && !ids.contains(agencia))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Agencia no autorizada");
        }
        var agencias = agencia == null || agencia == 0 ? ids : List.of(agencia);
        var aportantes = depositos.consultar(corte, agencias).stream()
                .filter(f -> "01".equals(f.get("codigo")))
                .map(f -> ((Number) f.get("id_datos_personal")).longValue())
                .collect(java.util.stream.Collectors.toSet());
        var filas = switch (producto) {
            case "CARTERA" -> cartera.consultar(corte, agencias);
            case "CDAT" -> cdat.consultar(corte, agencias);
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Producto inválido");
        };
        return agrupar(filas.stream()
                .filter(f -> f.get("id_datos_personal") instanceof Number n
                        && aportantes.contains(n.longValue()))
                .toList(), tipo);
    }

    public record Detalle(String codigo, String nombreForma, String codigoAgencia,
                          String nombreAgencia, String categoria, String documento,
                          String nombre, long productos, BigDecimal saldo,
                          String error,
                          String direccion, String barrio, String municipio,
                          String zona, String subzona, String telefono,
                          String celularUno, String celularDos, String correo) {}

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public List<Detalle> detalle(LocalDate corte, Integer agencia,
                                 TipoComposicion tipo, String producto) {
        if (corte == null || corte.isAfter(LocalDate.now()) || tipo == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Filtros inválidos");
        }
        var ids = SecurityUtils.getAgencias().stream().distinct().toList();
        if (ids.isEmpty() || (agencia != null && agencia != 0 && !ids.contains(agencia))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Agencia no autorizada");
        }
        var agencias = agencia == null || agencia == 0 ? ids : List.of(agencia);
        var ahorros = depositos.consultar(corte, agencias);
        var aportantes = ahorros.stream()
                .filter(f -> "01".equals(f.get("codigo")))
                .map(f -> ((Number) f.get("id_datos_personal")).longValue())
                .collect(java.util.stream.Collectors.toSet());
        var filas = switch (producto) {
            case "DEPOSITOS" -> ahorros;
            case "CARTERA" -> cartera.consultar(corte, agencias);
            case "CDAT" -> cdat.consultar(corte, agencias);
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Producto inválido");
        };
        return clasificar(filas.stream()
                .filter(f -> f.get("id_datos_personal") instanceof Number n
                        && aportantes.contains(n.longValue()))
                .toList(), tipo);
    }

    private List<Detalle> clasificar(List<Map<String, Object>> filas, TipoComposicion tipo) {
        var personas = filas.stream()
                .map(f -> ((Number) f.get("id_datos_personal")).longValue())
                .distinct().toList();
        Map<Long, Map<String, Object>> hojas = new HashMap<>();
        for (var hoja : perfiles.perfiles(personas)) {
            hojas.put(((Number) hoja.get("id_datos_personal")).longValue(), hoja);
        }
        List<Detalle> resultado = new ArrayList<>();
        for (var fila : filas) {
            var hoja = hojas.get(((Number) fila.get("id_datos_personal")).longValue());
            String valor = hoja == null ? "" : texto(hoja.get(tipo.campo()));
            String error = hoja == null ? "Sin hoja de vida" :
                    valor.isBlank() ? "Sin información" : "";
            if (error.isEmpty() && tipo == TipoComposicion.ESTRATO
                    && !valor.matches("[1-6](\\.0+)?")) {
                error = "Datos inconsistentes";
            }
            String nombre = hoja == null ? "" : String.join(" ",
                    texto(hoja.get("nombres")), texto(hoja.get("primer_apellido")),
                    texto(hoja.get("segundo_apellido"))).trim();
            resultado.add(new Detalle(texto(fila.get("codigo")),
                    texto(fila.get("nombre_forma")),
                    texto(fila.get("codigo_agencia")),
                    texto(fila.get("nombre_agencia")),
                    error.isEmpty() ? valor : error,
                    hoja == null ? "" : texto(hoja.get("documento")), nombre,
                    ((Number) fila.get("productos")).longValue(),
                    new BigDecimal(fila.get("saldo").toString()), error,
                    hoja == null ? "" : texto(hoja.get("direccion_residencia")),
                    hoja == null ? "" : texto(hoja.get("barrio")),
                    hoja == null ? "" : texto(hoja.get("ciudad_residencia")),
                    hoja == null ? "" : texto(hoja.get("nombre_zona")),
                    hoja == null ? "" : texto(hoja.get("nombre_sub_zona")),
                    hoja == null ? "" : texto(hoja.get("telefono")),
                    hoja == null ? "" : texto(hoja.get("celular_uno")),
                    hoja == null ? "" : texto(hoja.get("celular_dos")),
                    hoja == null ? "" : texto(hoja.get("correo_personal"))));
        }
        return List.copyOf(resultado);
    }

    private String texto(Object valor) {
        return valor == null ? "" : valor.toString().trim();
    }

    private List<Categoria> agrupar(List<Map<String, Object>> filas, TipoComposicion tipo) {
        return resumir(clasificar(filas, tipo));
    }

    public List<Categoria> resumir(List<Detalle> detalle) {
        record Clave(String codigo, String categoria) {}
        Map<Clave, Categoria> grupos = new LinkedHashMap<>();
        for (var fila : detalle) {
            var clave = new Clave(fila.codigo(), fila.categoria());
            grupos.merge(
                    clave,
                    new Categoria(
                            fila.codigo(),
                            fila.nombreForma(),
                            fila.categoria(),
                            1,
                            fila.saldo()),
                    (a, b) -> new Categoria(
                            a.codigo(),
                            a.nombreForma(),
                            a.categoria(),
                            a.personas() + b.personas(),
                            a.saldo().add(b.saldo())));
        }
        return List.copyOf(grupos.values());
    }
}
