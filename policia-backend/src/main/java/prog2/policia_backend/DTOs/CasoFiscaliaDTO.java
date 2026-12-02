package prog2.policia_backend.DTOs;

import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Getter;
import prog2.policia_backend.enums.EstadoCasoJudicial;

/** Consulta del caso asignado sin exponer auditoría ni entidades JPA. */
@Getter
@AllArgsConstructor
public class CasoFiscaliaDTO {
    private String codigo;
    private String asaltoCodigo;
    private LocalDate fechaAsalto;
    private String juezCodigo;
    private boolean activo;
    private EstadoCasoJudicial estado;
    private boolean sentenciado;
}
