package prog2.policia_backend.DTOs;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;
import java.time.LocalDateTime;

import prog2.policia_backend.enums.MotivoBajaPersona;
import prog2.policia_backend.validations.OnCreate;
import prog2.policia_backend.validations.OnUpdate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class JuezDTO {

    private Long id;

    @NotBlank(groups = OnCreate.class)
    private String nombre;

    @NotNull(groups = OnCreate.class)
    @PastOrPresent(groups = { OnCreate.class, OnUpdate.class })
    private LocalDate juezDesde;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Integer aniosServicio;
    private String codigo;

    private MotivoBajaPersona motivoBaja;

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
