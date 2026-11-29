package prog2.policia_backend.exceptions;

public class EstadoEntidadInvalidoException extends RuntimeException {

    private final String codigoError;

    public EstadoEntidadInvalidoException() {
        this("EntidadInactivaException", "La entidad se encuentra inactiva.");
    }

    public EstadoEntidadInvalidoException(String codigoError, String mensaje) {
        super(mensaje);
        this.codigoError = codigoError;
    }

    public String getCodigoError() {
        return codigoError;
    }
}
