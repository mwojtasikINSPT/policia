package prog2.policia_backend.exceptions;

public class FechaInvalidaException extends RuntimeException {

    private final String codigoError;

    public FechaInvalidaException(String codigoError, String mensaje) {
        super(mensaje);
        this.codigoError = codigoError;
    }

    public String getCodigoError() {
        return codigoError;
    }
}
