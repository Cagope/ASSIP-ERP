package co.assip.erp.depositos.documentos_soporte;

import co.assip.erp.depositos.documentos_soporte.dto.DocumentosSoporteBusquedaDTO;
import co.assip.erp.depositos.documentos_soporte.dto.DocumentosSoporteCuentaDTO;
import co.assip.erp.depositos.documentos_soporte.dto.DocumentosSoporteFormDTO;
import co.assip.erp.depositos.documentos_soporte.dto.DocumentosSoporteGuardarDTO;
import co.assip.erp.depositos.documentos_soporte.dto.DocumentosSoporteHistoricoDTO;
import co.assip.erp.depositos.documentos_soporte.dto.DocumentosSoporteResponseDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import co.assip.erp.seguridad.sesion.UsuarioSesionService;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DocumentosSoporteService {

    private final DocumentosSoporteRepository repository;
    private final UsuarioSesionService usuarioSesionService;

    public void validarCuentaAutorizada(Integer idCuentaAhorro) {
        Integer agencia = repository.obtenerAgenciaCuenta(idCuentaAhorro);
        if (agencia == null) {
            throw new IllegalArgumentException("No se encontró la cuenta de ahorro.");
        }
        usuarioSesionService.validarAgencia(agencia);
    }

    public Integer agenciaCuenta(Integer idCuentaAhorro) {
        return repository.obtenerAgenciaCuenta(idCuentaAhorro);
    }

    public DocumentosSoporteCuentaDTO datosCuenta(Integer idCuentaAhorro) {
        return repository.obtenerDatosCuenta(idCuentaAhorro).orElse(null);
    }

    public List<DocumentosSoporteCuentaDTO> buscarCuentas(
            DocumentosSoporteBusquedaDTO filtros
    ) {

        if (filtros == null || filtros.getIdAgencia() == null) {
            throw new IllegalArgumentException("Debe seleccionar una agencia.");
        }
        usuarioSesionService.validarAgencia(filtros.getIdAgencia());
        return repository.buscarCuentas(filtros);

    }

    public DocumentosSoporteFormDTO obtenerDocumentoActivo(
            Integer idCuentaAhorro
    ) {

        validarCuentaAutorizada(idCuentaAhorro);
        return repository.obtenerDocumentoActivo(idCuentaAhorro)
                .orElse(null);

    }

    public List<DocumentosSoporteHistoricoDTO> obtenerHistorico(
            Integer idCuentaAhorro
    ) {

        validarCuentaAutorizada(idCuentaAhorro);
        return repository.obtenerHistorico(idCuentaAhorro);

    }

    @Transactional
    public DocumentosSoporteResponseDTO guardar(
            DocumentosSoporteGuardarDTO dto
    ) {

        if (dto == null) {
            return DocumentosSoporteResponseDTO.builder()
                    .success(false).message("Solicitud inválida.").build();
        }
        validarCuentaAutorizada(dto.getIdCuentaAhorro());

        if (dto.getAccion() == null
                || dto.getAccion().isBlank()) {

            return DocumentosSoporteResponseDTO.builder()
                    .success(false)
                    .message("Debe indicar la acción.")
                    .build();

        }

        String accion = dto.getAccion().trim().toUpperCase(java.util.Locale.ROOT);
        if (!java.util.Set.of("INCLUIR", "CAMBIAR", "INACTIVAR", "PERDIDO", "ROBADO")
                .contains(accion)) {
            return DocumentosSoporteResponseDTO.builder()
                    .success(false).message("Acción documental no válida.").build();
        }

        DocumentosSoporteCuentaDTO cuenta =
                repository.obtenerDatosCuenta(
                        dto.getIdCuentaAhorro()
                ).orElse(null);

        if (cuenta == null) {

            return DocumentosSoporteResponseDTO.builder()
                    .success(false)
                    .message("No se encontró la cuenta.")
                    .build();

        }

        DocumentosSoporteFormDTO documentoActivo =
                repository.obtenerDocumentoActivo(
                        dto.getIdCuentaAhorro()
                ).orElse(null);


        /*
         * =========================================
         * INACTIVAR
         * =========================================
         */
        if ("INACTIVAR".equals(accion)
                || "PERDIDO".equals(accion)
                || "ROBADO".equals(accion)) {

            if (documentoActivo == null) {

                return DocumentosSoporteResponseDTO.builder()
                        .success(false)
                        .message(
                                "La cuenta no tiene documento activo."
                        )
                        .build();

            }

            String nuevoEstado = switch (accion) {
                case "PERDIDO" -> "P";
                case "ROBADO" -> "R";
                default -> "I";
            };

            repository.actualizarEstadoDocumento(
                    documentoActivo.getIdDocumentoSoporte(),
                    nuevoEstado
            );

            return DocumentosSoporteResponseDTO.builder()
                    .success(true)
                    .message("Documento actualizado correctamente.")
                    .idDocumentoSoporte(
                            documentoActivo.getIdDocumentoSoporte()
                    )
                    .build();

        }

        /*
         * =========================================
         * INCLUIR / CAMBIAR
         * =========================================
         */

        if ("INCLUIR".equals(accion)
                && documentoActivo != null) {

            return DocumentosSoporteResponseDTO.builder()
                    .success(false)
                    .message(
                            "La cuenta ya tiene un documento activo."
                    )
                    .build();

        }

        if ("CAMBIAR".equals(accion)
                && documentoActivo == null) {

            return DocumentosSoporteResponseDTO.builder()
                    .success(false)
                    .message(
                            "La cuenta no tiene documento activo."
                    )
                    .build();

        }

        if (dto.getNumeroInicial() == null
                || dto.getNumeroInicial().isBlank()) {

            return DocumentosSoporteResponseDTO.builder()
                    .success(false)
                    .message(
                            "Debe indicar el número inicial."
                    )
                    .build();

        }

        String numeroInicial =
                dto.getNumeroInicial()
                        .trim()
                        .replace(".", "")
                        .replace(",", "");

        if (!numeroInicial.matches("\\d+")) {

            return DocumentosSoporteResponseDTO.builder()
                    .success(false)
                    .message(
                            "El número inicial debe ser numérico."
                    )
                    .build();

        }

        if (numeroInicial.length() > 7) {
            return DocumentosSoporteResponseDTO.builder()
                    .success(false).message("El número inicial excede 7 dígitos.").build();
        }
        long inicial;
        try {
            inicial = Long.parseLong(numeroInicial);
        } catch (NumberFormatException ex) {
            return DocumentosSoporteResponseDTO.builder()
                    .success(false).message("Número inicial fuera de rango.").build();
        }
        if (cuenta.getCantidadSoporte() == null || cuenta.getCantidadSoporte() <= 0
                || inicial > 9999999L - cuenta.getCantidadSoporte() + 1L) {
            return DocumentosSoporteResponseDTO.builder()
                    .success(false).message("Rango documental no válido.").build();
        }
        numeroInicial =
                String.format(
                        "%07d",
                        Long.parseLong(numeroInicial)
                );


        long finalNumero =
                inicial
                        + cuenta.getCantidadSoporte()
                        - 1L;

        String numeroFinal =
                String.format(
                        "%07d",
                        finalNumero
                );

        boolean rangoExiste =
                repository.existeRangoActivo(
                        cuenta.getIdFormaAhorro(),
                        cuenta.getDocumentoForma(),
                        numeroInicial,
                        numeroFinal
                );

        if (rangoExiste) {

            return DocumentosSoporteResponseDTO.builder()
                    .success(false)
                    .message(
                            "El rango documental ya existe."
                    )
                    .build();

        }

        /*
         * =========================================
         * CAMBIAR
         * =========================================
         */

        if ("CAMBIAR".equals(accion)) {

            repository.actualizarEstadoDocumento(
                    documentoActivo.getIdDocumentoSoporte(),
                    "I"
            );

        }

        Integer idDocumento =
                repository.guardar(
                        dto,
                        cuenta.getDocumentoForma(),
                        numeroInicial,
                        numeroFinal
                );

        return DocumentosSoporteResponseDTO.builder()
                .success(true)
                .message(
                        "Documento registrado correctamente."
                )
                .idDocumentoSoporte(idDocumento)
                .build();

    }

}