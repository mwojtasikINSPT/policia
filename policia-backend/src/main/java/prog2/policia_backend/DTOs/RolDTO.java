package prog2.policia_backend.DTOs;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;
import java.util.Set;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.NotEmpty;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import prog2.policia_backend.validations.OnCreate;
import prog2.policia_backend.validations.OnUpdate;
import prog2.policia_backend.enums.Habilitacion;

@Getter
@Setter
@NoArgsConstructor
public class RolDTO {

    private Long id;
    private String codigo;

    @NotBlank(groups = OnCreate.class)
    @Pattern(regexp = ".*\\S.*", groups = OnUpdate.class)
    private String nombre;

    @NotBlank(groups = OnCreate.class)
    @Pattern(regexp = ".*\\S.*", groups = OnUpdate.class)
    private String prefijo;

    @Valid
    @NotEmpty(groups = OnCreate.class)
    private Set<RolPermisoEntidadDTO> permisosPorEntidad;

    private String descripcion;

    private Habilitacion habilitacion;

    @JsonIgnore
    @Setter(AccessLevel.NONE)
    private boolean habilitacionInformada;

    public void setHabilitacion(Habilitacion habilitacion) {
        this.habilitacion = habilitacion;
        this.habilitacionInformada = true;
    }

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Boolean confirmarDesvinculacionFiscalia;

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
