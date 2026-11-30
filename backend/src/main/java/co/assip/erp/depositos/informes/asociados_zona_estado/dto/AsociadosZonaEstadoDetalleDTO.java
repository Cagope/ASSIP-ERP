package co.assip.erp.depositos.informes.asociados_zona_estado.dto;

import java.math.BigDecimal;
public record AsociadosZonaEstadoDetalleDTO(String codigoAgencia, String agencia, String cuenta, String documento, String nombre, String fechaApertura, String estado, String zona, String subzona, String direccion, String celular, String telefono, String correo, BigDecimal saldo) {}
