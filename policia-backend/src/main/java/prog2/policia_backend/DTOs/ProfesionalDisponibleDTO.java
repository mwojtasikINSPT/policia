package prog2.policia_backend.DTOs;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** Datos mínimos de un usuario habilitado para una asignación profesional. */
@Getter
@AllArgsConstructor
public class ProfesionalDisponibleDTO {
    private String codigo;
    private String nombre;
}
