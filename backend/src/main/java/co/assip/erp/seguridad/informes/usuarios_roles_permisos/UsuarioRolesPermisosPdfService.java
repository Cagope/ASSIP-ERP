
package co.assip.erp.seguridad.informes.usuarios_roles_permisos;

import co.assip.erp.shared.pdf.AssipPdf;

import co.assip.erp.seguridad.informes.usuarios_roles_permisos.dto.UsuarioRolesPermisosDTO;
import co.assip.erp.seguridad.informes.usuarios_roles_permisos.dto.UsuarioRolesPermisosDTO.PermisoDTO;
import co.assip.erp.seguridad.informes.usuarios_roles_permisos.dto.UsuarioRolesPermisosDTO.RolAsignadoDTO;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfWriter;

import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Informe institucional de Usuarios, Roles y Permisos.
 *
 * Genera un PDF paginado independiente de Angular.
 * Incluye asignaciones históricas y accesos efectivos.
 */
@Service
public class UsuarioRolesPermisosPdfService {

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private static final Color VERDE = new Color(20, 83, 45);
    private static final Color VERDE_CLARO = new Color(220, 252, 231);
    private static final Color GRIS = new Color(242, 244, 246);

    private static final Font TITULO =
            new Font(Font.HELVETICA, 14, Font.BOLD, VERDE);

    private static final Font SUBTITULO =
            new Font(Font.HELVETICA, 10, Font.BOLD, VERDE);

    private static final Font NORMAL =
            new Font(Font.HELVETICA, 8);

    private static final Font NEGRITA =
            new Font(Font.HELVETICA, 8, Font.BOLD);

    private static final Font CABECERA =
            new Font(Font.HELVETICA, 7, Font.BOLD, Color.WHITE);

    private static final Font DETALLE =
            new Font(Font.HELVETICA, 7);

    /**
     * Genera el informe completo en formato PDF.
     */
    public byte[] generar(List<UsuarioRolesPermisosDTO> usuarios) {

        try (ByteArrayOutputStream salida =
                     new ByteArrayOutputStream()) {

            Document documento = new Document(
                    PageSize.A4.rotate(),
                    30,
                    30,
                    55,
                    45
            );

            PdfWriter escritor =
                    PdfWriter.getInstance(documento, salida);

            escritor.setPageEvent(new PiePagina());

            documento.open();

            agregarEncabezado(documento, usuarios);
            agregarResumen(documento, usuarios);
            agregarDetalle(documento, usuarios);

            documento.close();

            return salida.toByteArray();

        } catch (DocumentException | java.io.IOException e) {
            throw new IllegalStateException(
                    "No fue posible generar el informe PDF "
                            + "de Usuarios, Roles y Permisos.",
                    e
            );
        }
    }

    private void agregarEncabezado(
            Document documento,
            List<UsuarioRolesPermisosDTO> usuarios
    ) throws DocumentException {

        Paragraph titulo = new Paragraph(
                "COOPVALLE",
                TITULO
        );

        titulo.setAlignment(Element.ALIGN_CENTER);
        documento.add(titulo);

        Paragraph subtitulo = new Paragraph(
                "INFORME DE USUARIOS, ROLES Y PERMISOS",
                SUBTITULO
        );

        subtitulo.setAlignment(Element.ALIGN_CENTER);
        subtitulo.setSpacingAfter(8);
        documento.add(subtitulo);

        Paragraph fecha = new Paragraph(
                "Fecha de generación: "
                        + LocalDateTime.now().format(FORMATO_FECHA)
                        + "     |     Usuarios consultados: "
                        + usuarios.size(),
                NORMAL
        );

        fecha.setAlignment(Element.ALIGN_CENTER);
        fecha.setSpacingAfter(14);
        documento.add(fecha);
    }

    private void agregarResumen(
            Document documento,
            List<UsuarioRolesPermisosDTO> usuarios
    ) throws DocumentException {

        Paragraph titulo = new Paragraph(
                "1. RESUMEN GENERAL DE USUARIOS",
                SUBTITULO
        );

        titulo.setSpacingAfter(7);
        documento.add(titulo);

        PdfPTable tabla = new PdfPTable(
                new float[]{9, 17, 30, 12, 12, 12, 12}
        );

        tabla.setWidthPercentage(100);
        tabla.setHeaderRows(1);

        String[] columnas = {
                "ID",
                "USUARIO",
                "NOMBRE COMPLETO",
                "ACTIVO",
                "ACCESO",
                "ROLES",
                "PERMISOS"
        };

        for (String columna : columnas) {
            agregarCelda(tabla, columna, true, false);
        }

        for (UsuarioRolesPermisosDTO usuario : usuarios) {

            long rolesEfectivos = usuario.getRoles()
                    .stream()
                    .filter(rol -> Boolean.TRUE.equals(
                            rol.getAccesoEfectivo()
                    ))
                    .count();

            agregarCelda(
                    tabla,
                    valor(usuario.getIdUsuario()),
                    false,
                    false
            );

            agregarCelda(
                    tabla,
                    usuario.getUsername(),
                    false,
                    false
            );

            agregarCelda(
                    tabla,
                    usuario.getNombreCompleto(),
                    false,
                    false
            );

            agregarCelda(
                    tabla,
                    estado(usuario.getUsuarioActivo()),
                    false,
                    true
            );

            agregarCelda(
                    tabla,
                    estado(usuario.getAccesoUsuarioVigente()),
                    false,
                    true
            );

            agregarCelda(
                    tabla,
                    rolesEfectivos + " / " + usuario.getRoles().size(),
                    false,
                    true
            );

            agregarCelda(
                    tabla,
                    valor(usuario.getPermisosEfectivos().size()),
                    false,
                    true
            );
        }

        documento.add(tabla);

        Paragraph aclaracion = new Paragraph(
                "ROLES: efectivos / asignados. "
                        + "PERMISOS: cantidad de permisos efectivos "
                        + "sin duplicados.",
                NORMAL
        );

        aclaracion.setSpacingBefore(5);
        aclaracion.setSpacingAfter(15);
        documento.add(aclaracion);
    }

    private void agregarDetalle(
            Document documento,
            List<UsuarioRolesPermisosDTO> usuarios
    ) throws DocumentException {

        Paragraph titulo = new Paragraph(
                "2. DETALLE DE ROLES Y PERMISOS",
                SUBTITULO
        );

        titulo.setSpacingAfter(8);
        documento.add(titulo);

        for (UsuarioRolesPermisosDTO usuario : usuarios) {

            Paragraph encabezadoUsuario = new Paragraph(
                    valor(usuario.getUsername())
                            + " - "
                            + valor(usuario.getNombreCompleto())
                            + " | ID: "
                            + valor(usuario.getIdUsuario())
                            + " | Acceso vigente: "
                            + estado(usuario.getAccesoUsuarioVigente()),
                    NEGRITA
            );

            encabezadoUsuario.setSpacingBefore(10);
            encabezadoUsuario.setSpacingAfter(5);

            documento.add(encabezadoUsuario);

            if (usuario.getRoles().isEmpty()) {

                Paragraph sinRoles = new Paragraph(
                        "Sin roles asignados.",
                        NORMAL
                );

                sinRoles.setSpacingAfter(6);
                documento.add(sinRoles);
                continue;
            }

            for (RolAsignadoDTO rol : usuario.getRoles()) {

                agregarDetalleRol(documento, rol);
            }
        }
    }

    private void agregarDetalleRol(
            Document documento,
            RolAsignadoDTO rol
    ) throws DocumentException {

        PdfPTable informacionRol = new PdfPTable(
                new float[]{27, 15, 15, 15, 14, 14}
        );

        informacionRol.setWidthPercentage(100);
        informacionRol.setKeepTogether(true);

        agregarCelda(
                informacionRol,
                "ROL: " + valor(rol.getNombreRol()),
                false,
                false
        );

        agregarCelda(
                informacionRol,
                "Activo: " + estado(rol.getRolActivo()),
                false,
                false
        );

        agregarCelda(
                informacionRol,
                "Asignado: " + estado(rol.getAsignacionActiva()),
                false,
                false
        );

        agregarCelda(
                informacionRol,
                "Vigente: " + estado(rol.getAsignacionVigente()),
                false,
                false
        );

        agregarCelda(
                informacionRol,
                "Acceso: " + estado(rol.getAccesoEfectivo()),
                false,
                false
        );

        agregarCelda(
                informacionRol,
                "ID: " + valor(rol.getIdRol()),
                false,
                false
        );

        documento.add(informacionRol);

        Paragraph vigencia = new Paragraph(
                "Vigencia: "
                        + fecha(rol.getFechaDesde())
                        + " hasta "
                        + fecha(rol.getFechaHasta()),
                NORMAL
        );

        vigencia.setSpacingBefore(3);
        vigencia.setSpacingAfter(5);
        documento.add(vigencia);

        PdfPTable tabla = new PdfPTable(
                new float[]{22, 58, 10, 10}
        );

        tabla.setWidthPercentage(100);
        tabla.setHeaderRows(1);

        agregarCelda(tabla, "CÓDIGO", true, false);
        agregarCelda(tabla, "DESCRIPCIÓN DEL PERMISO", true, false);
        agregarCelda(tabla, "ACTIVO", true, true);
        agregarCelda(tabla, "EFECTIVO", true, true);

        if (rol.getPermisos().isEmpty()) {

            agregarCelda(tabla, "SIN PERMISOS", false, false);
            agregarCelda(tabla, "", false, false);
            agregarCelda(tabla, "", false, false);
            agregarCelda(tabla, "", false, false);

        } else {

            for (PermisoDTO permiso : rol.getPermisos()) {

                agregarCelda(
                        tabla,
                        permiso.getCodigo(),
                        false,
                        false
                );

                agregarCelda(
                        tabla,
                        permiso.getDescripcion(),
                        false,
                        false
                );

                agregarCelda(
                        tabla,
                        estado(permiso.getActivo()),
                        false,
                        true
                );

                agregarCelda(
                        tabla,
                        estado(permiso.getEfectivo()),
                        false,
                        true
                );
            }
        }

        documento.add(tabla);
    }

    private void agregarCelda(
            PdfPTable tabla,
            String texto,
            boolean encabezado,
            boolean centrado
    ) {

        PdfPCell celda = AssipPdf.celdaConBorde(
                new Phrase(valor(texto), encabezado ? CABECERA : DETALLE),
                5,
                new Color(215, 220, 215)
        );

        celda.setVerticalAlignment(Element.ALIGN_MIDDLE);

        celda.setHorizontalAlignment(
                centrado
                        ? Element.ALIGN_CENTER
                        : Element.ALIGN_LEFT
        );


        if (encabezado) {
            celda.setBackgroundColor(VERDE);
        } else if (tabla.getRows().size() % 2 == 0) {
            celda.setBackgroundColor(GRIS);
        }

        tabla.addCell(celda);
    }

    private String estado(Boolean valor) {

        if (valor == null) {
            return "N/D";
        }

        return valor ? "SÍ" : "NO";
    }

    private String fecha(LocalDateTime valor) {

        return valor == null
                ? "SIN LÍMITE"
                : valor.format(FORMATO_FECHA);
    }

    private String valor(Object valor) {

        return valor == null ? "" : valor.toString();
    }

    /**
     * Encabezado y pie institucional repetidos en cada página.
     */
    private static class PiePagina extends PdfPageEventHelper {

        @Override
        public void onEndPage(PdfWriter writer, Document documento) {

            Rectangle pagina = documento.getPageSize();

            com.lowagie.text.pdf.PdfContentByte contenido =
                    writer.getDirectContent();

            Phrase encabezado = new Phrase(
                    "COOPVALLE | SEGURIDAD | INFORME DE AUDITORÍA",
                    new Font(Font.HELVETICA, 8, Font.BOLD, VERDE)
            );

            com.lowagie.text.pdf.ColumnText.showTextAligned(
                    contenido,
                    Element.ALIGN_LEFT,
                    encabezado,
                    documento.left(),
                    pagina.getTop() - 28,
                    0
            );

            Phrase pie = new Phrase(
                    "Informe de consulta - Página " + writer.getPageNumber(),
                    new Font(Font.HELVETICA, 8)
            );

            com.lowagie.text.pdf.ColumnText.showTextAligned(
                    contenido,
                    Element.ALIGN_CENTER,
                    pie,
                    (pagina.getLeft() + pagina.getRight()) / 2,
                    pagina.getBottom() + 22,
                    0
            );
        }
    }
}
