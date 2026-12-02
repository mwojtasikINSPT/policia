package prog2.policia_frontend.dtos;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

// Transporta el mensaje de una operación cuyo resultado completo se recarga en la vista.
@JsonIgnoreProperties(ignoreUnknown = true)
public class ResultadoOperacionDTO {
    private String mensaje;

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }
}
