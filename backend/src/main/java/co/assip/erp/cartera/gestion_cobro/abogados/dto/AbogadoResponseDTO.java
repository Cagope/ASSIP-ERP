package co.assip.erp.cartera.gestion_cobro.abogados.dto;

public record AbogadoResponseDTO(Integer idAbogado, Integer idDatosPersonal,
        String documento, String nombre, String tarjetaProfesional,
        String firma, String observaciones, boolean activo) {}
