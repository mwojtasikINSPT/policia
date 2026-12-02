package prog2.policia_backend.DTOs;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** Devuelve el texto completo y la autoría histórica sin datos privados del usuario. */
@Getter
@AllArgsConstructor
public class PruebaCulpabilidadDTO {
    private Long id;
    private String descripcion;
    private LocalDateTime fechaPresentacion;
    private String fiscalCodigo;
    private String casoCodigo;
}
