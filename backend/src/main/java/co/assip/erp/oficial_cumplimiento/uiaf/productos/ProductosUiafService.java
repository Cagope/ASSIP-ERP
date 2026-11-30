package co.assip.erp.oficial_cumplimiento.uiaf.productos;

import co.assip.erp.oficial_cumplimiento.uiaf.productos.dto.*;
import co.assip.erp.seguridad.autorizacion.AccessValidator;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;
import co.assip.erp.seguridad.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Locale;
import java.util.HashSet;
import java.util.Set;
import org.springframework.jdbc.core.JdbcTemplate;

@Service
@RequiredArgsConstructor
public class ProductosUiafService {
    private final ProductosUiafRepository repository;
    private final UsuarioSesionService sesion;
    private final AccessValidator acceso;
    private final JdbcTemplate jdbc;

    @Transactional(readOnly=true)
    public List<ProductoUiafDTO> consultar(ProductosUiafRequestDTO solicitud) {
        validar(solicitud,"UIAF_PRODUCTOS_VIEW");
        LocalDate inicio=LocalDate.of(solicitud.anio(),solicitud.mes(),1);
        List<ProductoUiafDTO> productos = repository.consultar(inicio,inicio.withDayOfMonth(inicio.lengthOfMonth()));
        validarProductosUnicos(productos);
        return productos;
    }

    @Transactional(readOnly=true)
    public List<ProductoTitularUiafDTO> titulares(ProductosUiafRequestDTO solicitud) {
        List<ProductoUiafDTO> productos = consultar(solicitud);
        Map<Integer, Titular> personas = cargarTitulares(productos);
        List<ProductoTitularUiafDTO> salida = new ArrayList<>(productos.size());
        for (ProductoUiafDTO producto : productos) {
            Integer idPersona = producto.idDatosPersonal();
            Titular titular = idPersona == null ? null : personas.get(idPersona);
            if (titular == null) {
                throw new IllegalStateException("Titular no encontrado en Hoja de Vida para PRODUCTO "
                        + producto.producto() + " e id_datos_personal " + idPersona);
            }
            salida.add(new ProductoTitularUiafDTO(
                    producto.csc(), producto.producto(), producto.tipoProducto(), "1",
                    titular.tipoId(), titular.documento(), titular.dv(),
                    titular.nombres(), titular.apellidos(), titular.razonSocial()));
        }
        validarTitularesUnicos(salida);
        if (salida.size() != productos.size()) {
            throw new IllegalStateException("La cantidad de titulares no coincide con los productos.");
        }
        return salida;
    }

    /** La llave regulatoria es PRODUCTO + TIPO PRODUCTO, nunca el documento. */
    private void validarProductosUnicos(List<ProductoUiafDTO> productos) {
        Set<String> llaves = new HashSet<>();
        for (ProductoUiafDTO p : productos) {
            String llave = llaveProducto(p.producto(), p.tipoProducto());
            if (!llaves.add(llave)) {
                throw new IllegalStateException("Producto y tipo de producto duplicados en Archivo 1: "
                        + p.producto() + " / " + p.tipoProducto());
            }
        }
    }

    private void validarTitularesUnicos(List<ProductoTitularUiafDTO> titulares) {
        Set<String> llaves = new HashSet<>();
        for (ProductoTitularUiafDTO t : titulares) {
            String llave = llaveProducto(t.producto(), t.tipoProducto());
            if (!llaves.add(llave)) {
                throw new IllegalStateException("Producto y tipo de producto duplicados en Archivo 2: "
                        + t.producto() + " / " + t.tipoProducto());
            }
        }
    }

    private String llaveProducto(String producto, String tipo) {
        return (producto == null ? "" : producto.trim()) + "\u0000"
                + (tipo == null ? "" : tipo.trim());
    }

    private record Titular(String tipoId, String documento, String dv,
                           String nombres, String apellidos, String razonSocial) {}

    private String normalizarDocumento(String documento) {
        return documento == null ? "" : documento.trim();
    }

    /**
     * Los datos del titular provienen de los campos individuales de Hoja de Vida.
     * La tabla de tipos de documento aporta el codigo DIAN cuando corresponde.
     */
    /** Identificacion directa por FK del producto; la cedula no es unica. */
    private Map<Integer, Titular> cargarTitulares(List<ProductoUiafDTO> productos) {
        List<Integer> ids = productos.stream().map(ProductoUiafDTO::idDatosPersonal)
                .filter(java.util.Objects::nonNull).distinct().toList();
        Map<Integer, Titular> salida = new HashMap<>();
        for (int desde = 0; desde < ids.size(); desde += 500) {
            List<Integer> bloque = ids.subList(desde, Math.min(desde + 500, ids.size()));
            String marcadores = String.join(",", java.util.Collections.nCopies(bloque.size(), "?"));
            String sql = """
                    SELECT dp.id_datos_personal, dp.documento, dp.tipo_documento,
                           dp.tipo_persona, dp.digito_verificacion, dp.nombres,
                           dp.primer_apellido, dp.segundo_apellido,
                           td.tipo_documento_dian, td.nombre_tipo_documento
                    FROM hoja_vida.datos_personales dp
                    LEFT JOIN catalogos.tipos_documentos td
                      ON td.tipo_documento = dp.tipo_documento
                    WHERE dp.id_datos_personal IN (%s)
                    """.formatted(marcadores);
            jdbc.query(sql, rs -> {
                int id = rs.getInt("id_datos_personal");
                String tipo = tipoId(rs.getString("tipo_documento"),
                        rs.getString("tipo_documento_dian"), rs.getString("nombre_tipo_documento"));
                boolean juridica = "2".equals(rs.getString("tipo_persona"));
                String nombres = limpiar(rs.getString("nombres"));
                String apellidos = (limpiar(rs.getString("primer_apellido")) + " "
                        + limpiar(rs.getString("segundo_apellido"))).trim();
                String dv = limpiar(rs.getString("digito_verificacion"));
                if (dv.isEmpty()) dv = "-1";
                String razon = juridica ? nombres : "-1";
                // Orden de columnas conforme a los datos reales de Hoja de Vida.
                Titular titular = new Titular(tipo, normalizarDocumento(rs.getString("documento")),
                        dv, juridica ? "-1" : nombres, juridica ? "-1" : apellidos, razon);
                if (salida.putIfAbsent(id, titular) != null) {
                    throw new IllegalStateException("ID personal duplicado en consulta: " + id);
                }
            }, bloque.toArray());
        }
        return salida;
    }

    private String limpiar(String texto) {
        return texto == null ? "" : texto.trim().toUpperCase(Locale.ROOT);
    }

    private String tipoId(String interno, String dian, String nombre) {
        String codigo = limpiar(interno);
        String codigoDian = limpiar(dian);
        String descripcion = limpiar(nombre);
        // Codigos regulatorios equivalentes a la tabla del proceso VB6.
        if (java.util.Set.of("11", "12", "13", "21", "31").contains(codigoDian)) return codigoDian;
        if (java.util.Set.of("11", "12", "13", "21", "31").contains(codigo)) return codigo;
        return switch (codigo) {
            case "R", "RC" -> "11";
            case "T", "I", "TI" -> "12";
            case "C", "CC" -> "13";
            case "E", "CE" -> "21";
            case "N", "NI", "NIT" -> "31";
            default -> {
                if (descripcion.contains("REGISTRO CIVIL")) yield "11";
                if (descripcion.contains("TARJETA DE IDENTIDAD")) yield "12";
                if (descripcion.contains("CEDULA DE CIUDADANIA") || descripcion.contains("CÉDULA DE CIUDADANÍA")) yield "13";
                if (descripcion.contains("CEDULA DE EXTRANJERIA") || descripcion.contains("CÉDULA DE EXTRANJERÍA")) yield "21";
                if (descripcion.contains("NIT") || descripcion.contains("IDENTIFICACION TRIBUTARIA")) yield "31";
                yield "00"; // Equivalencia por defecto del proceso VB6 (Case Else).
            }
        };
    }

    public void validar(ProductosUiafRequestDTO solicitud,String permiso) {
        if(solicitud==null||solicitud.anio()==null||solicitud.mes()==null||
                solicitud.mes()<1||solicitud.mes()>12) {
            throw new IllegalArgumentException("Año y mes son obligatorios.");
        }
        Usuario usuario=new Usuario();
        usuario.setIdUsuario(sesion.idUsuario());
        acceso.validarAcceso(usuario,permiso);
        sesion.validarAgencia(2);
        sesion.validarAgencia(3);
    }
}
