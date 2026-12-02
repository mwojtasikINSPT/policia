package prog2.policia_backend.DTOs;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** Informa la asignación anterior y vigente del caso judicial. */
@Getter
@AllArgsConstructor
public class ResultadoAsignacionFiscalDTO {
    private String casoCodigo;
    private String fiscalAnteriorCodigo;
    private String fiscalCodigo;
    private String mensaje;
}
