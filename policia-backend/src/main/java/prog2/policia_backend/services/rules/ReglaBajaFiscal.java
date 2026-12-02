package prog2.policia_backend.services.rules;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import prog2.policia_backend.enums.Entidad;
import prog2.policia_backend.models.Usuario;
import prog2.policia_backend.services.DesvinculacionFiscaliaService;

/** Desvincula las relaciones reales del usuario, independientemente de su rol o habilitaciones. */
@Component
@RequiredArgsConstructor
public class ReglaBajaFiscal implements ReglaBajaUsuario {
    private final DesvinculacionFiscaliaService desvinculacionFiscaliaService;

    @Override
    public ResultadoReglaBajaUsuario prepararBaja(Usuario usuario, boolean desvinculacionConfirmada) {
        int cantidad = desvinculacionFiscaliaService.desvincularPorFiscal(usuario.getId(), desvinculacionConfirmada);
        return new ResultadoReglaBajaUsuario(Entidad.CASO_JUDICIAL, cantidad, "Casos desvinculados de fiscalía: " + cantidad);
    }
}
