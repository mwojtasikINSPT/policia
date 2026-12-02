package prog2.policia_frontend.dtos;

/** Envía únicamente el usuario seleccionado para la asignación fiscal. */
public class AsignacionFiscalDTO {
    private String fiscalCodigo;

    public AsignacionFiscalDTO(String fiscalCodigo) {
        this.fiscalCodigo = fiscalCodigo;
    }

    public String getFiscalCodigo() { return fiscalCodigo; }
    public void setFiscalCodigo(String fiscalCodigo) { this.fiscalCodigo = fiscalCodigo; }
}
