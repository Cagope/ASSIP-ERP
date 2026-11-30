package co.assip.erp.depositos.informes.certificado_saldos.dto;
import java.time.LocalDate;
import java.util.List;
public record CertificadoSaldosResponseDTO(CertificadoSaldosAsociadoDTO asociado, List<CertificadoSaldosAgenciaDTO> agencias, CertificadoSaldosAgenciaDTO emisora, LocalDate corte, LocalDate expedicion, List<CertificadoSaldosItemDTO> depositos, List<CertificadoSaldosItemDTO> cdats, List<CertificadoSaldosItemDTO> cartera, CertificadoSaldosRendimientosDTO rendimientos, boolean pdfDisponible, String advertencia) {}
