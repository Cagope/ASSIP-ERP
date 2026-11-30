package co.assip.erp.depositos.informes.estado_aportes_ahorros.dto;

import java.math.BigDecimal;
public record EstadoAportesAhorrosDetalleDTO(String codigoAgencia, String agencia, String cuenta, String documento, String nombre, String fechaApertura, String estado, String zona, String subzona, String direccion, String celular, String telefono, String correo, BigDecimal saldo, BigDecimal ahorros) {}
