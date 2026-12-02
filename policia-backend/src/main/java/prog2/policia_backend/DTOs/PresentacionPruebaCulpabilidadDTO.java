package prog2.policia_backend.DTOs;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Recibe exclusivamente el caso y el texto; el servidor determina autor y fecha. */
@Getter
@Setter
public class PresentacionPruebaCulpabilidadDTO {
    @NotBlank
    private String casoCodigo;

    @NotBlank
    @Size(max = 4000)
    private String descripcion;
}
