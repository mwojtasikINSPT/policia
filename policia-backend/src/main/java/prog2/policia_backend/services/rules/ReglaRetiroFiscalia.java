package prog2.policia_backend.services.rules;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import prog2.policia_backend.enums.Habilitacion;
import prog2.policia_backend.models.Rol;
import prog2.policia_backend.services.DesvinculacionFiscaliaService;

/** Retira asignaciones de fiscalía mediante el contrato común de habilitaciones. */
@Component
@RequiredArgsConstructor
public class ReglaRetiroFiscalia implements ReglaRetiroHabilitacion {
    private final DesvinculacionFiscaliaService desvinculacionFiscaliaService;

    @Override
    public Habilitacion getHabilitacion() {
        return Habilitacion.FISCALIA;
    }

    @Override
    public void prepararRetiro(Rol rol, boolean desvinculacionConfirmada) {
        desvinculacionFiscaliaService.desvincularPorRol(rol.getId(), desvinculacionConfirmada);
    }
}
