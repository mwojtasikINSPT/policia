package prog2.policia_backend.exceptions;

public class RecursoNoEncontradoException extends RuntimeException {

    private final String codigoError;

    public RecursoNoEncontradoException(String recurso, Long id) {
        super(recurso + " no encontrado con ID: " + id);
        this.codigoError = "RecursoNoEncontradoException";
    }

    public RecursoNoEncontradoException(String recurso, String codigo) {
        super(recurso + " no encontrado con código: " + codigo);
        this.codigoError = "RecursoNoEncontradoException";
    }

    public RecursoNoEncontradoException(String recurso, String codigo, String codigoError) {
        super(recurso + " no encontrado con código: " + codigo);
        this.codigoError = codigoError;
    }

    public String getCodigoError() {
        return codigoError;
    }
}