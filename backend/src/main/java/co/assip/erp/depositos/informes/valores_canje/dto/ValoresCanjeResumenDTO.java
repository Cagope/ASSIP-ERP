package co.assip.erp.depositos.informes.valores_canje.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ValoresCanjeResumenDTO(long titulares, long cuentas, long cheques, BigDecimal valorCanje, BigDecimal valorLiberado, BigDecimal saldoPendiente) {}
