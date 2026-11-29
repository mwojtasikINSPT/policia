package prog2.policia_backend.DTOs;

import java.time.LocalDate;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import prog2.policia_backend.enums.MotivoBajaContrato;
import prog2.policia_backend.validations.OnCreate;
import prog2.policia_backend.validations.OnUpdate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ContratoVigilanciaDTO {

    private Long id;

    @FutureOrPresent (groups = {OnCreate.class, OnUpdate.class})
    @NotNull(groups = OnCreate.class)
    private LocalDate fecha;
    
    @NotNull(groups = OnCreate.class)
    private Boolean conArma;

    @NotBlank(groups = OnCreate.class)
    private String vigilanteCodigo;

    
    @NotBlank(groups = OnCreate.class)
    private String sucursalCodigo;
    private String codigo;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Boolean activo;

    private MotivoBajaContrato motivoBaja;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private LocalDateTime fechaCreacion;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private LocalDateTime fechaModificacion;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String creadoPor;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String modificadoPor;
}
