package co.assip.erp.sarlaft.informes.consulta_masiva.dto;

import java.time.LocalDate;
import java.util.List;

public record InformeConsultaMasivaDTO(Integer idAgencia, LocalDate fechaReferencia,
        Integer diasAntiguedad, int totalPersonas, List<Detalle> detalle) {
    public record Solicitud(Integer idAgencia, LocalDate fechaReferencia, Integer diasAntiguedad) {}
    public record Agencia(Integer id, String codigo, String nombre) {}
    public record Detalle(String tipo, String documento, String nombre) {}
}
