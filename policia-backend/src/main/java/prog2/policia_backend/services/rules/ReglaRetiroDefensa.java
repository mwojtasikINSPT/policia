package prog2.policia_backend.services.rules;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import prog2.policia_backend.enums.Habilitacion;
import prog2.policia_backend.models.Rol;
import prog2.policia_backend.services.DesvinculacionDefensaService;

@Component
@RequiredArgsConstructor
public class ReglaRetiroDefensa implements ReglaRetiroHabilitacion {

    private final DesvinculacionDefensaService desvinculacionDefensaService;

    @Override
    public Habilitacion getHabilitacion() {
        return Habilitacion.DEFENSA;
    }

    @Override
    public void prepararRetiro(Rol rol, boolean desvinculacionConfirmada) {
        desvinculacionDefensaService.desvincularPorRol(rol.getId());
    }
}
