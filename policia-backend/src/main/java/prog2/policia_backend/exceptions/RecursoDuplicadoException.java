package prog2.policia_backend.exceptions;

public class RecursoDuplicadoException extends RuntimeException {

    private final String codigoError;

    public RecursoDuplicadoException(String codigoError, String mensaje) {
        super(mensaje);
        this.codigoError = codigoError;
    }

    public String getCodigoError() {
        return codigoError;
    }
}
