package prog2.policia_backend.services.rules;

import prog2.policia_backend.models.Usuario;

/** Regla ejecutada exclusivamente antes de la baja del usuario. */
public interface ReglaBajaUsuario {
    ResultadoReglaBajaUsuario prepararBaja(Usuario usuario, boolean desvinculacionConfirmada);
}
