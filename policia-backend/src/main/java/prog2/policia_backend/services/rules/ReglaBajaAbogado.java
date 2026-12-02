package prog2.policia_backend.services.rules;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import prog2.policia_backend.enums.Entidad;
import prog2.policia_backend.models.Usuario;
import prog2.policia_backend.services.DesvinculacionDefensaService;

@Component
@RequiredArgsConstructor
public class ReglaBajaAbogado implements ReglaBajaUsuario {

    private final DesvinculacionDefensaService desvinculacionDefensaService;

    @Override
    public ResultadoReglaBajaUsuario prepararBaja(Usuario usuario, boolean desvinculacionConfirmada) {
        int cantidad = desvinculacionDefensaService.desvincularPorAbogado(usuario.getId());
        return new ResultadoReglaBajaUsuario(Entidad.ASALTANTE, cantidad, "Defendidos desvinculados: " + cantidad);
    }
}
