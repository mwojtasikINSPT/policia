package prog2.policia_frontend.dtos;

import java.time.LocalDateTime;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** Transporta la prueba textual; el autor, la fecha y el identificador los determina el backend. */
@JsonIgnoreProperties(ignoreUnknown = true)
public class PruebaCulpabilidadDTO {
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long id;
    private String casoCodigo;
    private String descripcion;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String fiscalCodigo;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private LocalDateTime fechaPresentacion;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCasoCodigo() { return casoCodigo; }
    public void setCasoCodigo(String casoCodigo) { this.casoCodigo = casoCodigo; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getFiscalCodigo() { return fiscalCodigo; }
    public void setFiscalCodigo(String fiscalCodigo) { this.fiscalCodigo = fiscalCodigo; }
    public LocalDateTime getFechaPresentacion() { return fechaPresentacion; }
    public void setFechaPresentacion(LocalDateTime fechaPresentacion) { this.fechaPresentacion = fechaPresentacion; }
}
