package prog2.policia_backend.DTOs;

import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Getter;
import prog2.policia_backend.enums.Entidad;

@Getter
@AllArgsConstructor
public class ResultadoBajaUsuarioDTO {
    private String codigo;
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    private Integer defendidosDesvinculados;
    private String mensaje;
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_EMPTY)
    private Map<Entidad, Integer> desvinculaciones;
}
