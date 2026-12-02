package prog2.policia_backend.services.rules;

import lombok.AllArgsConstructor;
import lombok.Getter;
import prog2.policia_backend.enums.Entidad;

/** Describe el efecto de una regla sin confundir distintos recursos desvinculados. */
@Getter
@AllArgsConstructor
public class ResultadoReglaBajaUsuario {
    private final Entidad entidad;
    private final int cantidad;
    private final String mensaje;

    public static ResultadoReglaBajaUsuario sinCambios() {
        return new ResultadoReglaBajaUsuario(null, 0, "");
    }
}
