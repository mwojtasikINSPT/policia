package prog2.policia_backend.exceptions;

public class RecursoNoReactivableException extends RuntimeException {

    private final String codigoError;

    public RecursoNoReactivableException(String codigoError, String mensaje) {
        super(mensaje);
        this.codigoError = codigoError;
    }

    public String getCodigoError() {
        return codigoError;
    }
}
