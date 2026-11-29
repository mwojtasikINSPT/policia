package prog2.policia_backend.exceptions;

public class MotivoBajaInvalidoException extends RuntimeException {

    private final String codigoError;

    public MotivoBajaInvalidoException() {
        this("MotivoBajaObligatorioException", "El motivo de baja es obligatorio");
    }

    public MotivoBajaInvalidoException(String codigoError, String mensaje) {
        super(mensaje);
        this.codigoError = codigoError;
    }

    public String getCodigoError() {
        return codigoError;
    }
}
