package co.assip.erp.depositos.informes.certificado_saldos.dto;
import java.time.LocalDate;
import java.util.List;
public record CertificadoSaldosRequestDTO(String documento, Integer agencia, Integer agenciaEmisora, LocalDate corte, LocalDate expedicion) {}
