
package co.assip.erp.seguridad.informes.usuarios_roles_permisos;

import co.assip.erp.seguridad.informes.usuarios_roles_permisos.dto.UsuarioRolesPermisosDTO;
import co.assip.erp.seguridad.informes.usuarios_roles_permisos.dto.UsuarioRolesPermisosDTO.PermisoDTO;
import co.assip.erp.seguridad.informes.usuarios_roles_permisos.dto.UsuarioRolesPermisosDTO.RolAsignadoDTO;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class UsuarioRolesPermisosExcelService {

    private static final DateTimeFormatter FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private static final String[] RESUMEN = {
            "ID USUARIO", "USUARIO", "NOMBRE", "CORREO",
            "ACTIVO", "BLOQUEADO", "ACCESO VIGENTE",
            "ROLES ASIGNADOS", "ROLES EFECTIVOS",
            "PERMISOS EFECTIVOS"
    };

    private static final String[] DETALLE = {
            "ID USUARIO", "USUARIO", "NOMBRE",
            "ID ROL", "ROL", "DESCRIPCIÓN ROL",
            "ROL ACTIVO", "ASIGNACIÓN ACTIVA",
            "DESDE", "HASTA", "ASIGNACIÓN VIGENTE",
            "ACCESO EFECTIVO", "CÓDIGO PERMISO",
            "DESCRIPCIÓN PERMISO", "PERMISO ACTIVO",
            "PERMISO EFECTIVO"
    };

    public byte[] generar(List<UsuarioRolesPermisosDTO> usuarios) {

        try (XSSFWorkbook libro = new XSSFWorkbook();
             ByteArrayOutputStream salida = new ByteArrayOutputStream()) {

            CellStyle titulo = crearEstilo(libro, true, true);
            CellStyle cabecera = crearEstilo(libro, true, true);
            CellStyle normal = crearEstilo(libro, false, false);

            crearResumen(libro, usuarios, titulo, cabecera, normal);
            crearDetalle(libro, usuarios, titulo, cabecera, normal);

            libro.setActiveSheet(0);
            libro.write(salida);

            return salida.toByteArray();

        } catch (IOException e) {
            throw new IllegalStateException(
                    "No fue posible generar el informe Excel de Seguridad.",
                    e
            );
        }
    }

    private void crearResumen(
            XSSFWorkbook libro,
            List<UsuarioRolesPermisosDTO> usuarios,
            CellStyle titulo,
            CellStyle cabecera,
            CellStyle normal
    ) {

        Sheet hoja = prepararHoja(
                libro, "Resumen de usuarios", RESUMEN,
                titulo, cabecera
        );

        int numeroFila = 4;

        for (UsuarioRolesPermisosDTO usuario : usuarios) {

            Row fila = hoja.createRow(numeroFila++);

            escribir(fila, 0, usuario.getIdUsuario(), normal);
            escribir(fila, 1, usuario.getUsername(), normal);
            escribir(fila, 2, usuario.getNombreCompleto(), normal);
            escribir(fila, 3, usuario.getEmail(), normal);
            escribir(fila, 4, estado(usuario.getUsuarioActivo()), normal);
            escribir(fila, 5, estado(usuario.getUsuarioBloqueado()), normal);
            escribir(fila, 6, estado(usuario.getAccesoUsuarioVigente()), normal);

            escribir(fila, 7, usuario.getRoles().size(), normal);

            long rolesEfectivos = usuario.getRoles()
                    .stream()
                    .filter(rol -> Boolean.TRUE.equals(
                            rol.getAccesoEfectivo()
                    ))
                    .count();

            escribir(fila, 8, rolesEfectivos, normal);

            escribir(
                    fila,
                    9,
                    usuario.getPermisosEfectivos().size(),
                    normal
            );
        }

        finalizarHoja(hoja, RESUMEN.length, numeroFila);
    }

    private void crearDetalle(
            XSSFWorkbook libro,
            List<UsuarioRolesPermisosDTO> usuarios,
            CellStyle titulo,
            CellStyle cabecera,
            CellStyle normal
    ) {

        Sheet hoja = prepararHoja(
                libro, "Detalle roles permisos", DETALLE,
                titulo, cabecera
        );

        int numeroFila = 4;

        for (UsuarioRolesPermisosDTO usuario : usuarios) {

            if (usuario.getRoles().isEmpty()) {
                Row fila = hoja.createRow(numeroFila++);
                escribirUsuario(fila, usuario, normal);
                escribir(fila, 4, "SIN ROLES ASIGNADOS", normal);
                continue;
            }

            for (RolAsignadoDTO rol : usuario.getRoles()) {

                if (rol.getPermisos().isEmpty()) {
                    Row fila = hoja.createRow(numeroFila++);
                    escribirUsuario(fila, usuario, normal);
                    escribirRol(fila, rol, normal);
                    escribir(fila, 12, "SIN PERMISOS", normal);
                    continue;
                }

                for (PermisoDTO permiso : rol.getPermisos()) {

                    Row fila = hoja.createRow(numeroFila++);

                    escribirUsuario(fila, usuario, normal);
                    escribirRol(fila, rol, normal);

                    escribir(fila, 12, permiso.getCodigo(), normal);
                    escribir(fila, 13, permiso.getDescripcion(), normal);
                    escribir(fila, 14, estado(permiso.getActivo()), normal);
                    escribir(fila, 15, estado(permiso.getEfectivo()), normal);
                }
            }
        }

        finalizarHoja(hoja, DETALLE.length, numeroFila);
    }

    private void escribirUsuario(
            Row fila,
            UsuarioRolesPermisosDTO usuario,
            CellStyle estilo
    ) {

        escribir(fila, 0, usuario.getIdUsuario(), estilo);
        escribir(fila, 1, usuario.getUsername(), estilo);
        escribir(fila, 2, usuario.getNombreCompleto(), estilo);
    }

    private void escribirRol(
            Row fila,
            RolAsignadoDTO rol,
            CellStyle estilo
    ) {

        escribir(fila, 3, rol.getIdRol(), estilo);
        escribir(fila, 4, rol.getNombreRol(), estilo);
        escribir(fila, 5, rol.getDescripcionRol(), estilo);
        escribir(fila, 6, estado(rol.getRolActivo()), estilo);
        escribir(fila, 7, estado(rol.getAsignacionActiva()), estilo);
        escribir(fila, 8, fecha(rol.getFechaDesde()), estilo);
        escribir(fila, 9, fecha(rol.getFechaHasta()), estilo);
        escribir(fila, 10, estado(rol.getAsignacionVigente()), estilo);
        escribir(fila, 11, estado(rol.getAccesoEfectivo()), estilo);
    }

    private Sheet prepararHoja(
            XSSFWorkbook libro,
            String nombre,
            String[] columnas,
            CellStyle titulo,
            CellStyle cabecera
    ) {

        Sheet hoja = libro.createSheet(nombre);

        Row primera = hoja.createRow(0);
        Cell celdaTitulo = primera.createCell(0);

        celdaTitulo.setCellValue(
                "COOPVALLE - INFORME DE USUARIOS, ROLES Y PERMISOS"
        );
        celdaTitulo.setCellStyle(titulo);

        hoja.addMergedRegion(
                new CellRangeAddress(0, 0, 0, columnas.length - 1)
        );

        Row segunda = hoja.createRow(1);
        segunda.createCell(0).setCellValue(
                "Fecha de generación: " + fecha(LocalDateTime.now())
        );

        Row tercera = hoja.createRow(2);
        tercera.createCell(0).setCellValue(nombre.toUpperCase());

        Row encabezados = hoja.createRow(3);

        for (int i = 0; i < columnas.length; i++) {
            Cell celda = encabezados.createCell(i);
            celda.setCellValue(columnas[i]);
            celda.setCellStyle(cabecera);
        }

        hoja.setDisplayGridlines(false);
        hoja.createFreezePane(3, 4);

        return hoja;
    }

    private void finalizarHoja(
            Sheet hoja,
            int columnas,
            int siguienteFila
    ) {

        if (siguienteFila > 4) {
            hoja.setAutoFilter(
                    new CellRangeAddress(
                            3, siguienteFila - 1, 0, columnas - 1
                    )
            );
        }

        for (int i = 0; i < columnas; i++) {
            hoja.setColumnWidth(i, 22 * 256);
        }

        hoja.setColumnWidth(2, 38 * 256);

        if (columnas == DETALLE.length) {
            hoja.setColumnWidth(5, 38 * 256);
            hoja.setColumnWidth(13, 48 * 256);
        }

        hoja.setFitToPage(true);

        PrintSetup impresion = hoja.getPrintSetup();
        impresion.setLandscape(true);
        impresion.setFitWidth((short) 1);
        impresion.setFitHeight((short) 0);

        hoja.setRepeatingRows(
                new CellRangeAddress(3, 3, 0, columnas - 1)
        );
    }

    private CellStyle crearEstilo(
            Workbook libro,
            boolean negrita,
            boolean encabezado
    ) {

        CellStyle estilo = libro.createCellStyle();

        Font fuente = libro.createFont();
        fuente.setBold(negrita);

        if (encabezado) {
            fuente.setColor(IndexedColors.WHITE.getIndex());
            estilo.setFillForegroundColor(
                    IndexedColors.DARK_GREEN.getIndex()
            );
            estilo.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        }

        estilo.setFont(fuente);
        estilo.setVerticalAlignment(VerticalAlignment.CENTER);

        return estilo;
    }

    private void escribir(
            Row fila,
            int columna,
            Object valor,
            CellStyle estilo
    ) {

        Cell celda = fila.createCell(columna);
        celda.setCellStyle(estilo);

        if (valor == null) {
            celda.setBlank();
        } else if (valor instanceof Number numero) {
            celda.setCellValue(numero.doubleValue());
        } else {
            celda.setCellValue(valor.toString());
        }
    }

    private String estado(Boolean valor) {
        return valor == null ? "NO DEFINIDO"
                : valor ? "SÍ" : "NO";
    }

    private String fecha(LocalDateTime valor) {
        return valor == null ? "" : valor.format(FECHA);
    }
}
