package prog2.policia_backend.services.rules;

import prog2.policia_backend.enums.Habilitacion;
import prog2.policia_backend.models.Rol;

public interface ReglaRetiroHabilitacion {

    Habilitacion getHabilitacion();

    void prepararRetiro(Rol rol, boolean desvinculacionConfirmada);
}
