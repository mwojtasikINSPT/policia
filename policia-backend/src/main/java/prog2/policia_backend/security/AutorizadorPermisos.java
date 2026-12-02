package prog2.policia_backend.security;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.stereotype.Component;
import org.springframework.security.authorization.AuthorizationResult;

import prog2.policia_backend.enums.Entidad;
import prog2.policia_backend.enums.Permiso;

@Component
public class AutorizadorPermisos implements AuthorizationManager<RequestAuthorizationContext> {

    private final Map<String, Entidad> rutas = new HashMap<>();
    private final Map<String, Entidad> rutasRelacionadas = new HashMap<>();

    //Asocio rutas con entidades
    public AutorizadorPermisos() {
        rutas.put("asaltantes", Entidad.ASALTANTE);
        rutas.put("asaltos", Entidad.ASALTO);
        rutas.put("bandas", Entidad.BANDA);
        rutas.put("casos-judiciales", Entidad.CASO_JUDICIAL);
        rutas.put("contratos-vigilancia", Entidad.CONTRATO_VIGILANCIA);
        rutas.put("entidades-bancarias", Entidad.ENTIDAD_BANCARIA);
        rutas.put("jueces", Entidad.JUEZ);
        rutas.put("sentencias-asaltantes", Entidad.SENTENCIA_ASALTANTE);
        rutas.put("sucursales", Entidad.SUCURSAL);
        rutas.put("usuarios", Entidad.USUARIO);
        rutas.put("roles", Entidad.ROL);

        // Identifica la entidad que devuelve cada ruta relacionada.
        rutasRelacionadas.put("sucursales/contratos", Entidad.CONTRATO_VIGILANCIA);
        rutasRelacionadas.put("sucursales/asaltos", Entidad.ASALTO);
        rutasRelacionadas.put("entidades-bancarias/sucursales", Entidad.SUCURSAL);
        rutasRelacionadas.put("bandas/integrantes", Entidad.ASALTANTE);
        rutasRelacionadas.put("asaltantes/asaltos", Entidad.ASALTO);
        rutasRelacionadas.put("asaltantes/casos-judiciales", Entidad.CASO_JUDICIAL);
        rutasRelacionadas.put("jueces/casos-judiciales", Entidad.CASO_JUDICIAL);
        rutasRelacionadas.put("casos-judiciales/sentencias", Entidad.SENTENCIA_ASALTANTE);
    }

    //evaluo si el usuario tiene permiso para acceder a la ruta y método HTTP solicitado
    @Override
    public AuthorizationResult authorize(Supplier<? extends Authentication> authentication, RequestAuthorizationContext context) {
        Authentication usuario = authentication.get();
        if (usuario == null || !usuario.isAuthenticated() || usuario instanceof AnonymousAuthenticationToken) {
            return new AuthorizationDecision(false);
        }
        String ruta = context.getRequest().getServletPath();
        String metodo = context.getRequest().getMethod();
        if (ruta.equals("/api/pruebas-culpabilidad") || ruta.startsWith("/api/pruebas-culpabilidad/")) {
            if (metodo.equals(HttpMethod.GET.name())) {
                return new AuthorizationDecision(puedeLeer(usuario, Entidad.PRUEBA_CULPABILIDAD));
            }
            return new AuthorizationDecision(metodo.equals(HttpMethod.POST.name())
                    && ruta.matches("/api/pruebas-culpabilidad/?")
                    && puedeEscribir(usuario, Entidad.PRUEBA_CULPABILIDAD));
        }
        if (ruta.equals("/api/fiscalia") || ruta.startsWith("/api/fiscalia/")) {
            return new AuthorizationDecision(metodo.equals(HttpMethod.GET.name())
                    && puedeLeerPropios(usuario, Entidad.CASO_JUDICIAL));
        }
        if (ruta.matches("/api/casos-judiciales/[^/]+/fiscal/?")) {
            boolean metodoValido = metodo.equals(HttpMethod.PUT.name()) || metodo.equals(HttpMethod.DELETE.name());
            return new AuthorizationDecision(metodoValido && puedeEscribir(usuario, Entidad.CASO_JUDICIAL));
        }
        if (ruta.matches("/api/usuarios/fiscales-disponibles/?")) {
            return new AuthorizationDecision(metodo.equals(HttpMethod.GET.name())
                    && puedeEscribir(usuario, Entidad.CASO_JUDICIAL));
        }
        if (ruta.equals("/api/pruebas-defensa") || ruta.startsWith("/api/pruebas-defensa/")) {
            if (metodo.equals(HttpMethod.GET.name())) {
                return new AuthorizationDecision(puedeLeer(usuario, Entidad.PRUEBA_DEFENSA));
            }
            return new AuthorizationDecision(metodo.equals(HttpMethod.POST.name())
                    && ruta.matches("/api/pruebas-defensa/?")
                    && puedeEscribir(usuario, Entidad.PRUEBA_DEFENSA));
        }
        if (ruta.equals("/api/defensa") || ruta.startsWith("/api/defensa/")) {
            return new AuthorizationDecision(metodo.equals(HttpMethod.GET.name())
                    && puedeLeerPropios(usuario, Entidad.ASALTANTE));
        }
        if (ruta.matches("/api/asaltantes/[^/]+/abogado-defensor/?")) {
            boolean metodoValido = metodo.equals(HttpMethod.PUT.name()) || metodo.equals(HttpMethod.DELETE.name());
            return new AuthorizationDecision(metodoValido && puedeEscribir(usuario, Entidad.ASALTANTE));
        }
        if (ruta.matches("/api/usuarios/abogados-disponibles/?")) {
            return new AuthorizationDecision(metodo.equals(HttpMethod.GET.name())
                    && puedeEscribir(usuario, Entidad.ASALTANTE));
        }
        if (ruta.equals("/api/usuarios/mi-perfil") || ruta.equals("/api/usuarios/mis-permisos")) {
            return new AuthorizationDecision(metodo.equals(HttpMethod.GET.name()));
        }

        if (ruta.equals("/api/usuarios/password")) {
            boolean permitido = metodo.equals(HttpMethod.PATCH.name())
                    && tienePermiso(usuario, Entidad.USUARIO, Permiso.CAMBIAR_CONTRASENA_PROPIA);
            return new AuthorizationDecision(permitido);
        }

        Entidad entidad = obtenerEntidad(ruta);
        if (entidad == null) {
            return new AuthorizationDecision(false);
        }
        if (metodo.equals(HttpMethod.GET.name())) {
            boolean admiteLecturaPropia = entidad == Entidad.CONTRATO_VIGILANCIA || entidad == Entidad.USUARIO;
            boolean permitido = admiteLecturaPropia ? puedeLeer(usuario, entidad) : puedeLeerTodo(usuario, entidad);
            return new AuthorizationDecision(permitido);
        }
        if (metodo.equals(HttpMethod.POST.name()) || metodo.equals(HttpMethod.PUT.name())
                || metodo.equals(HttpMethod.PATCH.name()) || metodo.equals(HttpMethod.DELETE.name())) {
            return new AuthorizationDecision(puedeEscribir(usuario, entidad));
        }
        return new AuthorizationDecision(false);
    }

    // Obtiene la entidad asociada a la ruta solicitada.
    private Entidad obtenerEntidad(String ruta) {
        if (!ruta.startsWith("/api/")) {
            return null;
        }

        String[] segmentos = ruta.substring(5).split("/");
        String recurso = segmentos[0];

        if (segmentos.length >= 3) {
            Entidad relacionada = rutasRelacionadas.get(recurso + "/" + segmentos[2]);
            if (relacionada != null) {
                return relacionada;
            }
        }

        // Consulta de sentencias por asaltante: /casos-judiciales/sentencias/asaltante/{codigo}.
        if (segmentos.length >= 2 && recurso.equals("casos-judiciales") && segmentos[1].equals("sentencias")) {
            return Entidad.SENTENCIA_ASALTANTE;
        }

        return rutas.get(recurso);
    }

    //Comparo permisos del usuario con los requeridos para la entidad y acción solicitada
    public boolean tienePermiso(Authentication authentication, Entidad entidad, Permiso permiso) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }

        String requerida = permiso.name() + "_" + entidad.name();

        for (GrantedAuthority autoridad : authentication.getAuthorities()) {
            if (requerida.equals(autoridad.getAuthority())) {
                return true;
            }
        }

        return false;
    }

    public boolean puedeLeer(Authentication authentication, Entidad entidad) {
        return tienePermiso(authentication, entidad, Permiso.LECTURA)
                || tienePermiso(authentication, entidad, Permiso.LECTURA_DATOS_PROPIOS);
    }

    public boolean puedeLeerTodo(Authentication authentication, Entidad entidad) {
        return tienePermiso(authentication, entidad, Permiso.LECTURA);
    }

    public boolean puedeLeerPropios(Authentication authentication, Entidad entidad) {
        return tienePermiso(authentication, entidad, Permiso.LECTURA_DATOS_PROPIOS);
    }

    public boolean puedeEscribir(Authentication authentication, Entidad entidad) {
        return tienePermiso(authentication, entidad, Permiso.ESCRITURA);
    }
}
