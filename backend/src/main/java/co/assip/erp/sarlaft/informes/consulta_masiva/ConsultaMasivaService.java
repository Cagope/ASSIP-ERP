package co.assip.erp.sarlaft.informes.consulta_masiva;

import co.assip.erp.sarlaft.informes.consulta_masiva.dto.InformeConsultaMasivaDTO;
import co.assip.erp.sarlaft.informes.consulta_masiva.dto.InformeConsultaMasivaDTO.*;
import co.assip.erp.seguridad.sesion.SecurityUtils;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class ConsultaMasivaService {
    private final ConsultaMasivaRepository repository;

    public List<Agencia> agencias() {
        return repository.agencias(SecurityUtils.getAgencias());
    }

    @Transactional(readOnly = true)
    public InformeConsultaMasivaDTO consultar(Solicitud q) {
        if (q == null || q.idAgencia() == null || q.fechaReferencia() == null
                || q.diasAntiguedad() == null || q.diasAntiguedad() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Seleccione agencia, fecha y días válidos");
        }
        var ids = agencias().stream()
                .filter(a -> q.idAgencia() == 0 || a.id().equals(q.idAgencia()))
                .map(Agencia::id).toList();
        if (ids.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Agencia no autorizada");
        }
        var detalle = repository.consultar(ids, q);
        return new InformeConsultaMasivaDTO(q.idAgencia(), q.fechaReferencia(),
                q.diasAntiguedad(), detalle.size(), detalle);
    }

    public byte[] excel(InformeConsultaMasivaDTO informe) throws IOException {
        if (informe.totalPersonas() > 65535) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El resultado supera el límite del formato XLS");
        }
        try (var libro = new HSSFWorkbook(); var salida = new ByteArrayOutputStream()) {
            var hoja = libro.createSheet("Hoja1");
            var encabezado = hoja.createRow(0);
            encabezado.createCell(0).setCellValue("TIPO");
            encabezado.createCell(1).setCellValue("DOCUMENTO");
            encabezado.createCell(2).setCellValue("NOMBRE");
            int indice = 1;
            for (Detalle d : informe.detalle()) {
                var fila = hoja.createRow(indice++);
                fila.createCell(0).setCellValue(d.tipo());
                fila.createCell(1).setCellValue(d.documento());
                fila.createCell(2).setCellValue(d.nombre());
            }
            libro.write(salida);
            return salida.toByteArray();
        }
    }
}
