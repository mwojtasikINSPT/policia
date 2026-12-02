package prog2.policia_backend.DTOs;

import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import prog2.policia_backend.enums.MotivoBajaPersona;
import prog2.policia_backend.enums.Habilitacion;
import prog2.policia_backend.validations.OnCreate;
import prog2.policia_backend.validations.OnUpdate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UsuarioDTO {

    private Long id;
    private String codigo;

    @NotBlank(groups = OnCreate.class)
    private String nombre;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @NotBlank(groups = OnCreate.class)
    @Size(min = 4, max = 20, groups = {OnCreate.class, OnUpdate.class})
    private String password;

    @NotBlank(groups = OnCreate.class)
    private String rol;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Habilitacion habilitacion;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Integer defendidosDesvinculados;

    @NotNull(groups = OnCreate.class)
    @PastOrPresent(groups = {OnCreate.class, OnUpdate.class})
    private LocalDate fechaNacimiento;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Integer edad;
    private MotivoBajaPersona motivoBaja;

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
