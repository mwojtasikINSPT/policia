package prog2.policia_backend.exceptions;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponse;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import org.slf4j.LoggerFactory;
import tools.jackson.databind.exc.InvalidFormatException;

// Centraliza el manejo de excepciones de la API y las convierte en respuestas HTTP
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final org.slf4j.Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ArchivoAdjuntoInvalidoException.class)
    public ResponseEntity<Map<String, String>> manejarArchivoInvalido(ArchivoAdjuntoInvalidoException ex) {
        HttpStatus estado = ArchivoAdjuntoInvalidoException.TAMANO.equals(ex.getMessage())
                ? HttpStatus.CONTENT_TOO_LARGE : HttpStatus.BAD_REQUEST;
        return crearRespuesta(estado, "ARCHIVO_ADJUNTO_INVALIDO", ex.getMessage());
    }

    @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, String>> manejarTamanoMultipart(org.springframework.web.multipart.MaxUploadSizeExceededException ex) {
        return crearRespuesta(HttpStatus.CONTENT_TOO_LARGE, "ARCHIVO_ADJUNTO_INVALIDO", ArchivoAdjuntoInvalidoException.TAMANO);
    }

    @ExceptionHandler(org.springframework.web.multipart.MultipartException.class)
    public ResponseEntity<Map<String, String>> manejarMultipartInvalido(org.springframework.web.multipart.MultipartException ex) {
        return crearRespuesta(HttpStatus.BAD_REQUEST, "MULTIPART_INVALIDO", "La solicitud multipart no es valida.");
    }

    @ExceptionHandler(org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, String>> manejarParametroInvalido(org.springframework.web.method.annotation.MethodArgumentTypeMismatchException ex) {
        return crearRespuesta(HttpStatus.BAD_REQUEST, "PARAMETRO_INVALIDO", "El parametro " + ex.getName() + " no es valido.");
    }

    // Devuelve 404 para recursos inexistentes.
    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<Map<String, String>> manejarRecursoNoEncontrado(RecursoNoEncontradoException ex) {
        return crearRespuesta(HttpStatus.NOT_FOUND, ex.getCodigoError(), ex.getMessage());
    }

    // Devuelve 400 cuando fallan las validaciones de los DTO.
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> manejarValidaciones(MethodArgumentNotValidException ex) {
        StringBuilder mensaje = new StringBuilder();

        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            if (mensaje.length() > 0) {
                mensaje.append("; ");
            }

            mensaje.append(error.getField());
            mensaje.append(": ");
            if ("fechaNacimiento".equals(error.getField()) && "PastOrPresent".equals(error.getCode())) {
                mensaje.append("La fecha de nacimiento no puede ser futura");
            } else {
                mensaje.append(error.getDefaultMessage());
            }
        }

        return crearRespuesta(HttpStatus.BAD_REQUEST, "VALIDACION_INVALIDA", mensaje.toString());
    }

    // Devuelve 400 para las reglas configuradas como peticiones incorrectas.
    @ExceptionHandler({
        OperacionNoPermitidaException.class,
        EdadInvalidaException.class
    })
    public ResponseEntity<Map<String, String>> manejarError400(RuntimeException ex) {
        return crearRespuesta(HttpStatus.BAD_REQUEST, ex.getClass().getSimpleName(), ex.getMessage());
    }

    // Devuelve 403 cuando el usuario no tiene permiso.
    @ExceptionHandler(AccesoDefensaDenegadoException.class)
    public ResponseEntity<Map<String, String>> manejarAccesoDefensaDenegado(AccesoDefensaDenegadoException ex) {
        return crearRespuesta(HttpStatus.FORBIDDEN, "ACCESO_DEFENSA_DENEGADO", ex.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, String>> manejarAccesoDenegado(AccessDeniedException ex) {
        return crearRespuesta(HttpStatus.FORBIDDEN, "ACCESO_DENEGADO", "Acceso denegado - Revise sus credenciales");
    }

    @ExceptionHandler(DatosCondenaInvalidosException.class)
    public ResponseEntity<Map<String, String>> manejarDatosCondenaInvalidos(DatosCondenaInvalidosException ex) {
        HttpStatus estado = esErrorValidacionCondena(ex.getCodigoError())
                ? HttpStatus.BAD_REQUEST : HttpStatus.CONFLICT;
        return crearRespuesta(estado, ex.getCodigoError(), ex.getMessage());
    }

    // Devuelve 409 para los conflictos de reglas de negocio.
    @ExceptionHandler({
        AdministradorNoPuedeDarseDeBajaException.class,
        DefendidoNoInvolucradoException.class,
        RolAbogadoInvalidoException.class,
        AsaltanteNoParticipaEnAsaltoException.class,
        CasoSentenciadoException.class,
        CasoCerradoParaPruebaException.class,
        ContratoVigilanciaCumplidoException.class,
        ContratoVigilanciaDuplicadoException.class,
        VigilanteConContratoFuturoException.class,
        EstadoEntidadInvalidoException.class,
        FechaInvalidaException.class,
        MotivoBajaInvalidoException.class,
        RecursoConDependenciasException.class,
        RecursoDuplicadoException.class,
        RecursoNoReactivableException.class
    })
    public ResponseEntity<Map<String, String>> manejarConflicto(RuntimeException ex) {
        return crearRespuesta(HttpStatus.CONFLICT, obtenerCodigoError(ex), ex.getMessage());
    }

    // Devuelve 400 cuando el JSON recibido es inválido.
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> manejarJsonInvalido(HttpMessageNotReadableException ex) {
        Throwable causa = ex.getCause();

        if (causa instanceof InvalidFormatException) {
            InvalidFormatException formato = (InvalidFormatException) causa;

            if (formato.getTargetType() != null && formato.getTargetType().isEnum()) {
                Object[] valores = formato.getTargetType().getEnumConstants();
                StringBuilder permitidos = new StringBuilder();

                for (Object valor : valores) {
                    if (permitidos.length() > 0) {
                        permitidos.append(", ");
                    }

                    permitidos.append(valor.toString());
                }

                String campo = "campo";

                if (!formato.getPath().isEmpty()) {
                    String descripcion = formato.getPath().get(0).getDescription();
                    int inicio = descripcion.indexOf("[\"");
                    int fin = descripcion.indexOf("\"]");

                    if (inicio >= 0 && fin > inicio) {
                        campo = descripcion.substring(inicio + 2, fin);
                    }
                }

                String mensaje = "Valor no válido para " + campo
                        + ": " + formato.getValue()
                        + ". Valores permitidos: " + permitidos;

                return crearRespuesta(HttpStatus.BAD_REQUEST, "VALOR_ENUM_INVALIDO", mensaje);
            }
        }

        return crearRespuesta(HttpStatus.BAD_REQUEST, "JSON_INVALIDO", "El JSON enviado no es válido");
    }

    // Devuelve 500 ante errores inesperados.
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> manejarErrorGeneral(Exception ex) {
        if (ex instanceof ErrorResponse) {
            ErrorResponse error = (ErrorResponse) ex;
            int codigoEstado = error.getStatusCode().value();
            if (codigoEstado == HttpStatus.NOT_FOUND.value()
                    || codigoEstado == HttpStatus.METHOD_NOT_ALLOWED.value()
                    || codigoEstado == HttpStatus.UNSUPPORTED_MEDIA_TYPE.value()) {
                HttpStatus estado = HttpStatus.valueOf(codigoEstado);
                String mensaje = error.getBody().getDetail();
                if (mensaje == null || mensaje.isBlank()) {
                    mensaje = estado.getReasonPhrase();
                }
                return crearRespuesta(estado, estado.name(), mensaje);
            }
        }

        logger.error("Error inesperado: tipo={}", ex.getClass().getSimpleName());

        return crearRespuesta(HttpStatus.INTERNAL_SERVER_ERROR, "ERROR_INTERNO", "Error interno del servidor");
    }

    // Construye una respuesta uniforme para todos los errores.
    private ResponseEntity<Map<String, String>> crearRespuesta(HttpStatus estado, String codigo, String mensaje) {
        Map<String, String> respuesta = new LinkedHashMap<>();

        respuesta.put("codigo", codigo);
        respuesta.put("mensaje", mensaje);

        return ResponseEntity.status(estado).body(respuesta);
    }

    private String obtenerCodigoError(RuntimeException ex) {
        if (ex instanceof EstadoEntidadInvalidoException) {
            return ((EstadoEntidadInvalidoException) ex).getCodigoError();
        }
        if (ex instanceof FechaInvalidaException) {
            return ((FechaInvalidaException) ex).getCodigoError();
        }
        if (ex instanceof MotivoBajaInvalidoException) {
            return ((MotivoBajaInvalidoException) ex).getCodigoError();
        }
        if (ex instanceof RecursoConDependenciasException) {
            return ((RecursoConDependenciasException) ex).getCodigoError();
        }
        if (ex instanceof RecursoDuplicadoException) {
            return ((RecursoDuplicadoException) ex).getCodigoError();
        }
        if (ex instanceof RecursoNoReactivableException) {
            return ((RecursoNoReactivableException) ex).getCodigoError();
        }
        return ex.getClass().getSimpleName();
    }

    private boolean esErrorValidacionCondena(String codigoError) {
        return "CasoCondenadoSinCarcelException".equals(codigoError)
                || "CasoSinCondenaConCarcelException".equals(codigoError);
    }

    // Devuelve HTTP 400 cuando falta un parámetro obligatorio en la petición.
    @ExceptionHandler(org.springframework.web.bind.MissingServletRequestParameterException.class)
    public ResponseEntity<Map<String, String>> manejarParametroObligatorio(org.springframework.web.bind.MissingServletRequestParameterException ex) {
        return crearRespuesta(HttpStatus.BAD_REQUEST, "PARAMETRO_OBLIGATORIO", "El parámetro " + ex.getParameterName() + " es obligatorio");
    }
}
