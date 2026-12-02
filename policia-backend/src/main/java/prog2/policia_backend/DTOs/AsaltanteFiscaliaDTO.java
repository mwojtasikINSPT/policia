package prog2.policia_backend.DTOs;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** Identifica a un participante únicamente dentro del caso autorizado. */
@Getter
@AllArgsConstructor
public class AsaltanteFiscaliaDTO {
    private String codigo;
    private String nombre;
    private boolean activo;
}
