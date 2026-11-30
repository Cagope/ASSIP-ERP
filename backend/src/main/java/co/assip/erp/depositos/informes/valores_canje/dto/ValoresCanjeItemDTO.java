package co.assip.erp.depositos.informes.valores_canje.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ValoresCanjeItemDTO(Integer idCuenta, Integer idPersona, String codigoAgencia, String agencia, String codigoForma, String forma, String cuenta, String documento, String titular, String estadoCuenta, String cheque, LocalDate fechaIngreso, Integer dias, String estadoCanje, BigDecimal valorCanje, BigDecimal valorLiberado, BigDecimal saldoPendiente) {}
