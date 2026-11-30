package co.assip.erp.sarlaft.informes.titulares_desactualizados_cdat.dto;

public class InformeTitularesDesactualizadosCdatDTO {

    public record Agencia(Integer id, String codigo, String nombre) {}
    public String agencia;
    public Long idDatosPersonal;
    public String documento;
    public String nombreCompleto;
    public String fechaActualizacion;
    public Integer diasDesactualizado;
    public java.math.BigDecimal saldoCdat;
    public Long cantidadCdats;
    public String estado;  // ACTUALIZADO / DESACTUALIZADO

    // 🔹 Datos de contacto (para Excel)
    public String telefono;
    public String celularUno;
    public String celularDos;
    public String correoPersonal;

    // 🔹 Zona / Subzona
    public String nombreZona;
    public String nombreSubZona;

    // 🔹 Permisos especiales
    public Boolean recibeLlamadas;
    public Boolean recibeMsm;
    public Boolean recibeEmails;
    public Boolean recibeCartas;
    public Boolean recibeRedesSociales;



}
