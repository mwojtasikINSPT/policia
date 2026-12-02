package prog2.policia_backend.services.rules;

import prog2.policia_backend.exceptions.ConflictoNegocioException;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import prog2.policia_backend.models.Usuario;
import prog2.policia_backend.repositories.ContratoVigilanciaRepository;

@Component
@RequiredArgsConstructor
public class ReglaBajaVigilante implements ReglaBajaUsuario {
    private final ContratoVigilanciaRepository contratoVigilanciaRepository;

    @Override
    public ResultadoReglaBajaUsuario prepararBaja(Usuario usuario, boolean desvinculacionConfirmada) {
        if (contratoVigilanciaRepository.existsByVigilante_IdAndFechaGreaterThanEqualAndActivoTrue(usuario.getId(), LocalDate.now())) {
            throw new ConflictoNegocioException("VigilanteConContratoFuturoException", "No se puede dar de baja al vigilante porque tiene contratos futuros activos");
        }
        return ResultadoReglaBajaUsuario.sinCambios();
    }
}
