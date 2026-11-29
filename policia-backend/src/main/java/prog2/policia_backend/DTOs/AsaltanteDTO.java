package prog2.policia_backend.DTOs;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import prog2.policia_backend.enums.MotivoBajaPersona;
import prog2.policia_backend.validations.OnCreate;
import prog2.policia_backend.validations.OnUpdate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AsaltanteDTO {

    private Long id;

    @NotBlank(groups = OnCreate.class)
    @Pattern(regexp = ".*\\S.*", groups = OnUpdate.class)
    private String nombre;
    private String bandaCodigo;
    private String codigo;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String abogadoDefensorCodigo;

    private MotivoBajaPersona motivoBaja;

    private Boolean quitarDeBanda;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Boolean activo;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private LocalDateTime fechaCreacion;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private LocalDateTime fechaModificacion;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String creadoPor;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String modificadoPor;

}
