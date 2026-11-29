package prog2.policia_backend.exceptions;

public class DatosCondenaInvalidosException extends RuntimeException {

    private final String codigoError;

    public DatosCondenaInvalidosException() {
        this("DatosCondenaInvalidosException", "El tiempo de cárcel no puede ser negativo.");
    }

    public DatosCondenaInvalidosException(String codigoError, String mensaje) {
        super(mensaje);
        this.codigoError = codigoError;
    }

    public String getCodigoError() {
        return codigoError;
    }
}