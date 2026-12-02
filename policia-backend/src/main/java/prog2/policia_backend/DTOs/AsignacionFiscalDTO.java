package prog2.policia_backend.DTOs;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/** Solicitud de asignación sin modificar otros atributos del caso. */
@Getter
@Setter
public class AsignacionFiscalDTO {
    @NotBlank
    private String fiscalCodigo;
}
