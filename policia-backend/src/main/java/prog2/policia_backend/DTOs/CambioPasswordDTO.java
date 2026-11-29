package prog2.policia_backend.DTOs;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CambioPasswordDTO {

    @NotBlank
    private String passwordActual;

    @NotBlank
    @Size(min = 4, max = 20)
    private String passwordNueva;
}