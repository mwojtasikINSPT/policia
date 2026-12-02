package prog2.policia_backend.services.rules;

import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import prog2.policia_backend.enums.Habilitacion;
import prog2.policia_backend.models.Rol;
import prog2.policia_backend.repositories.ContratoVigilanciaRepository;
import prog2.policia_backend.exceptions.OperacionNoPermitidaException;

@Component
@RequiredArgsConstructor
public class ReglaRetiroVigilancia implements ReglaRetiroHabilitacion {

    private final ContratoVigilanciaRepository contratoVigilanciaRepository;

    @Override
    public Habilitacion getHabilitacion() {
        return Habilitacion.VIGILANCIA;
    }

    @Override
    public void prepararRetiro(Rol rol, boolean desvinculacionConfirmada) {
        if (contratoVigilanciaRepository
                .existsByVigilante_Rol_IdAndFechaGreaterThanEqualAndActivoTrue(
                        rol.getId(), LocalDate.now())) {
            throw new OperacionNoPermitidaException(
                    "No se puede retirar la habilitación de vigilancia: "
                    + "hay usuarios del rol con contratos activos de hoy o futuros.");
        }
    }
}
