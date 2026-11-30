package co.assip.erp.cartera.informes.prorrogas;
import co.assip.erp.cartera.informes.prorrogas.dto.CarteraProrrogasResponseDTO;
import java.time.LocalDate;
import java.util.*;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
@RequiredArgsConstructor
public class CarteraProrrogasService {
    private final CarteraProrrogasRepository repository;
    @Transactional(readOnly=true)
    public CarteraProrrogasResponseDTO consultar(String modalidad, LocalDate desde, LocalDate hasta, Integer agencia, boolean consolidado, String clasificacion, String linea, String garantia, String zona, String estado, Integer cantidad) {
        boolean actual = "CREDITOS".equals(modalidad);
        if (!actual && !"REALIZADAS".equals(modalidad)) throw new IllegalArgumentException("Modalidad inválida.");
        LocalDate hoy=LocalDate.now(java.time.ZoneId.of("America/Bogota"));
        if (!actual && (desde==null || hasta==null || desde.isAfter(hasta))) throw new IllegalArgumentException("Seleccione un rango de fechas válido.");
        var filas=repository.detalle(actual?hoy:desde,actual?hoy:hasta,agencia,consolidado,actual,clasificacion,linea,garantia,zona,estado);
        if (!actual) return new CarteraProrrogasResponseDTO(hasta,modalidad,filas,filas,List.of());
        Map<Object,List<Map<String,Object>>> grupos=new LinkedHashMap<>();
        for(var f:filas) grupos.computeIfAbsent(f.get("id_credito"),k->new ArrayList<>()).add(f);
        List<Map<String,Object>> detalle=new ArrayList<>(), operaciones=new ArrayList<>();
        List<Map<String,Object>> universo=new ArrayList<>();
        for(var g:grupos.values()) {
            var base=new LinkedHashMap<>(g.get(0));
            boolean tiene=base.get("numero_prorroga")!=null;
            base.put("cantidad_prorrogas",tiene?g.size():0);
            universo.add(base);
            if(!tiene) continue;
            if(cantidad>0 && g.size()!=cantidad) continue;
            var f=new LinkedHashMap<>(g.get(g.size()-1));
            f.put("cantidad_prorrogas",g.size());
            f.put("primera_prorroga",g.get(0).get("fecha_prorroga"));
            f.put("ultima_prorroga",g.get(g.size()-1).get("fecha_prorroga"));
            f.put("valor_total_pagado",g.stream().map(x->new BigDecimal(x.get("valor_total_pagado").toString())).reduce(BigDecimal.ZERO,BigDecimal::add));
            detalle.add(f); operaciones.addAll(g);
        }
        return new CarteraProrrogasResponseDTO(hoy,modalidad,detalle,operaciones,universo);
    }
}
