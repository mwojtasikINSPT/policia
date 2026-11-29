package prog2.policia_backend.exceptions;

public class RecursoConDependenciasException extends RuntimeException {

    private final String codigoError;

    public RecursoConDependenciasException(String codigoError, String mensaje) {
        super(mensaje);
        this.codigoError = codigoError;
    }

    public String getCodigoError() {
        return codigoError;
    }
}
