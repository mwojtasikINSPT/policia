package prog2.policia_backend.exceptions;

/** Representa un conflicto de negocio conservando su código y mensaje públicos. */
public class ConflictoNegocioException extends RuntimeException {
    private final String codigoError;

    public ConflictoNegocioException(String codigoError, String mensaje) {
        super(mensaje);
        this.codigoError = codigoError;
    }

    public String getCodigoError() {
        return codigoError;
    }
}
