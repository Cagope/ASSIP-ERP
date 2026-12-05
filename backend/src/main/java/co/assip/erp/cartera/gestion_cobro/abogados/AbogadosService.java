package co.assip.erp.cartera.gestion_cobro.abogados;

import co.assip.erp.cartera.gestion_cobro.abogados.dto.*;
import co.assip.erp.seguridad.auditoria.LogEventoService;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.file.*;
import java.io.*;
import java.util.UUID;
import javax.imageio.ImageIO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AbogadosService {
    private final AbogadosRepository repository;
    private final LogEventoService auditoria;

    @Value("${assip.archivos.firmas}")
    private String directorio;

    private String limpiar(String valor, int max) {
        if (valor == null || valor.isBlank()) return null;
        if (valor.trim().length() > max) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Longitud de campo excedida");
        }
        return valor.trim();
    }

    @Transactional
    public AbogadoResponseDTO guardar(Integer id, AbogadoRequestDTO d, int usuario, HttpServletRequest req) {
        var datos = new AbogadoRequestDTO(d.idDatosPersonal(), limpiar(d.tarjetaProfesional(), 30),
            limpiar(d.observaciones(), 500), d.activo());
        boolean nuevo = id == null;
        if (!nuevo) repository.obtener(id);
        try {
            if (nuevo) {
                if (datos.idDatosPersonal() == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Seleccione una persona");
                id = repository.crear(datos, usuario);
            } else {
                repository.editar(id, datos, usuario);
            }
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Persona o tarjeta profesional duplicada o inválida");
        }
        var resultado = repository.obtener(id);
        registrar(usuario, nuevo ? "CREAR ABOGADO" : "EDITAR ABOGADO", resultado, req);
        return resultado;
    }

    private void registrar(int usuario, String accion, AbogadoResponseDTO a, HttpServletRequest req) {
        auditoria.registrarEvento(usuario, "CARTERA", accion,
            "Abogado=" + a.nombre() + " | Documento=" + a.documento() + " | Activo=" + a.activo(), req);
    }

    // Directorio externo existente; las firmas profesionales se separan de las personales.
    private Path carpeta() {
        return Path.of(directorio).toAbsolutePath().normalize().resolve("abogados");
    }

    @Transactional
    public AbogadoResponseDTO cargar(int id, MultipartFile archivo, int usuario, HttpServletRequest req) throws IOException {
        var abogado = repository.obtener(id);
        if (archivo.isEmpty() || archivo.getSize() > 1024 * 1024) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Imagen requerida, máximo 1 MB");
        }
        // Se decodifica y vuelve a guardar como PNG, sin confiar en el nombre enviado.
        try (var entrada = ImageIO.createImageInputStream(archivo.getInputStream())) {
            var lectores = ImageIO.getImageReaders(entrada);
            if (!lectores.hasNext()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Imagen inválida");
            var lector = lectores.next();
            try {
                lector.setInput(entrada);
                String formato = lector.getFormatName();
                if (!(formato.equalsIgnoreCase("png") || formato.equalsIgnoreCase("jpeg"))
                        || lector.getWidth(0) > 3000 || lector.getHeight(0) > 3000) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use PNG o JPG de máximo 3000 píxeles por lado");
                }
                var imagen = lector.read(0);
                Files.createDirectories(carpeta());
                String nombre = "ABOGADO_" + UUID.randomUUID() + ".png";
                Path destino = carpeta().resolve(nombre);
                try {
                    if (!ImageIO.write(imagen, "png", destino.toFile())) throw new IOException("No se pudo guardar la firma");
                    repository.firma(id, nombre, usuario);
                    var resultado = repository.obtener(id);
                    registrar(usuario, "CARGAR FIRMA ABOGADO", resultado, req);
                    return resultado;
                } catch (RuntimeException | IOException e) {
                    Files.deleteIfExists(destino);
                    throw e;
                }
            } finally {
                lector.dispose();
            }
        }
    }

    public byte[] leerFirma(int id) throws IOException {
        String nombre = repository.obtener(id).firma();
        if (nombre == null || !nombre.matches("ABOGADO_[a-f0-9-]+\\.png")) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Firma no registrada");
        }
        Path archivo = carpeta().resolve(nombre);
        if (!Files.isRegularFile(archivo)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Archivo de firma no encontrado");
        return Files.readAllBytes(archivo);
    }
}
