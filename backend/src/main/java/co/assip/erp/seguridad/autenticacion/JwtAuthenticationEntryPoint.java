package co.assip.erp.seguridad.autenticacion;

import com.fasterxml.jackson.databind.ObjectMapper;
import co.assip.erp.seguridad.auditoria.LogEvento;
import co.assip.erp.seguridad.auditoria.LogEventoHttpWriter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Maneja los intentos de acceso a recursos protegidos
 * cuando el usuario no se encuentra autenticado.
 *
 * Devuelve una respuesta HTTP 401 en formato JSON
 * sin exponer detalles internos de Spring Security.
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private static final Logger LOGGER = LoggerFactory.getLogger(JwtAuthenticationEntryPoint.class);

    private final ObjectMapper objectMapper;
    private final LogEventoHttpWriter logEventoHttpWriter;

    /**
     * Genera la respuesta estándar cuando Spring Security
     * rechaza una solicitud por falta de autenticación.
     */
    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException
    ) throws IOException {

        response.setStatus(
                HttpServletResponse.SC_UNAUTHORIZED
        );

        response.setContentType(
                "application/json"
        );

        response.setCharacterEncoding(
                "UTF-8"
        );

        Map<String, Object> body =
                new LinkedHashMap<>();

        body.put(
                "timestamp",
                LocalDateTime.now().toString()
        );

        body.put(
                "status",
                HttpServletResponse.SC_UNAUTHORIZED
        );

        body.put(
                "error",
                "No autorizado"
        );

        body.put(
                "message",
                "Se requiere autenticación para acceder al recurso."
        );

        body.put(
                "path",
                request.getRequestURI()
        );

        // No se asigna un usuario cuando no se pudo autenticar la petición.
        // Un error de auditoría no debe impedir la respuesta 401.
        try {
            String ruta = request.getRequestURI();
            String rutaModulo = ruta.replaceFirst("^/api/v1/", "").replaceFirst("^/", "");
            String modulo = rutaModulo.contains("/")
                    ? rutaModulo.substring(0, rutaModulo.indexOf('/')) : rutaModulo;
            if (modulo.isBlank()) {
                modulo = "GENERAL";
            }

            String operacion = request.getMethod() + " " + ruta.replaceAll(
                    "(?i)(/(?:documento|cedula|identificacion|numero-documento|numero_documento)/)[^/]+",
                    "$1[RESERVADO]"
            );

            logEventoHttpWriter.registrar(LogEvento.builder()
                    .idUsuario(null)
                    .modulo(recortar(modulo.toUpperCase(java.util.Locale.ROOT), 100))
                    .accion(recortar(operacion, 100))
                    .descripcion("Acceso sin autenticación válida - estado HTTP 401")
                    .fechaEvento(LocalDateTime.now())
                    .ipOrigen(recortar(request.getRemoteAddr(), 50))
                    .userAgent(request.getHeader("User-Agent"))
                    .resultado("RECHAZADA")
                    .build());
        } catch (Exception ex) {
            LOGGER.error("No fue posible registrar un acceso rechazado", ex);
        }

        objectMapper.writeValue(
                response.getOutputStream(),
                body
        );
    }
    private static String recortar(String valor, int longitud) {
        return valor == null || valor.length() <= longitud
                ? valor : valor.substring(0, longitud);
    }
}
