package prog2.policia_backend.services;

import java.util.Locale;
import java.util.Optional;

import lombok.RequiredArgsConstructor;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import prog2.policia_backend.enums.Entidad;
import prog2.policia_backend.enums.Habilitacion;
import prog2.policia_backend.exceptions.AccesoDefensaDenegadoException;
import prog2.policia_backend.exceptions.ConflictoNegocioException;
import prog2.policia_backend.exceptions.RecursoNoEncontradoException;
import prog2.policia_backend.models.Asaltante;
import prog2.policia_backend.models.CasoJudicial;
import prog2.policia_backend.models.SentenciaAsaltante;
import prog2.policia_backend.models.Usuario;
import prog2.policia_backend.repositories.AsaltanteRepository;
import prog2.policia_backend.repositories.CasoJudicialRepository;
import prog2.policia_backend.repositories.RolRepository;
import prog2.policia_backend.repositories.SentenciaAsaltanteRepository;
import prog2.policia_backend.repositories.UsuarioRepository;
import prog2.policia_backend.security.AutorizadorPermisos;
import prog2.policia_backend.security.UsuarioDetails;

/** Autoriza las operaciones judiciales según permisos y asignaciones actuales de Defensa y Fiscalía. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AccesoJudicialService {
    private final UsuarioRepository usuarioRepository;
    private final AsaltanteRepository asaltanteRepository;
    private final CasoJudicialRepository casoJudicialRepository;
    private final SentenciaAsaltanteRepository sentenciaAsaltanteRepository;
    private final RolRepository rolRepository;
    private final AutorizadorPermisos autorizadorPermisos;

    public Usuario obtenerAbogadoAutenticado() {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        exigirPermisoPropioDefensa(autenticacion, Entidad.ASALTANTE);
        Optional<Usuario> resultado = usuarioRepository.findByCodigo(autenticacion.getName());
        if (resultado.isEmpty()) {
            throw new AccesoDefensaDenegadoException("El usuario autenticado no esta disponible");
        }
        Usuario abogado = resultado.get();
        if (!abogado.isActivo() || !Boolean.TRUE.equals(abogado.getRol().getActivo())) {
            throw new AccesoDefensaDenegadoException("Se requiere un usuario y un rol activos para consultar la defensa");
        }
        return abogado;
    }

    public Asaltante obtenerDefendidoAutorizado(String codigo) {
        return obtenerDefendidoAutorizado(codigo, false);
    }

    private Asaltante obtenerDefendidoAutorizado(String codigo, boolean bloquear) {
        Usuario abogado = obtenerAbogadoAutenticado();
        Asaltante defendido = obtenerAsaltante(codigo, bloquear, "Defendido");
        if (defendido.getAbogadoDefensor() == null
                || !abogado.getId().equals(defendido.getAbogadoDefensor().getId())) {
            throw new AccesoDefensaDenegadoException("El defendido no esta asignado actualmente al abogado autenticado");
        }
        return defendido;
    }

    public Asaltante obtenerDefendidoParaConsultaJudicial(String codigo) {
        Asaltante defendido = obtenerDefendidoAutorizado(codigo);
        exigirPermisosJudicialesDefensa();
        return defendido;
    }

    private void exigirPermisosJudicialesDefensa() {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        exigirPermisoPropioDefensa(autenticacion, Entidad.CASO_JUDICIAL);
        exigirPermisoPropioDefensa(autenticacion, Entidad.SENTENCIA_ASALTANTE);
    }

    public SentenciaAsaltante obtenerParticipacionDefensaParaConsulta(String codigo, String casoCodigo) {
        Asaltante defendido = obtenerDefendidoParaConsultaJudicial(codigo);
        return obtenerParticipacion(defendido, casoCodigo, false);
    }

    /** Serializa la presentacion con la desvinculacion y con el cierre del caso. */
    @Transactional
    public SentenciaAsaltante obtenerParticipacionDefensaParaPresentacion(String codigo, String casoCodigo) {
        Asaltante defendido = obtenerDefendidoAutorizado(codigo, true);
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (!autorizadorPermisos.puedeEscribir(autenticacion, Entidad.PRUEBA_DEFENSA)) {
            throw new AccesoDefensaDenegadoException("No tiene permiso de escritura para presentar pruebas");
        }
        return obtenerParticipacion(defendido, casoCodigo, true);
    }

    private Asaltante obtenerAsaltante(String codigo, boolean bloquear, String recurso) {
        Optional<Asaltante> resultado;
        if (bloquear) {
            resultado = asaltanteRepository.findConBloqueoByCodigo(normalizar(codigo));
        } else {
            resultado = asaltanteRepository.findByCodigo(normalizar(codigo));
        }
        if (resultado.isEmpty()) {
            throw new RecursoNoEncontradoException(recurso, codigo);
        }
        return resultado.get();
    }

    private SentenciaAsaltante obtenerParticipacion(Asaltante defendido, String casoCodigo, boolean bloquear) {
        CasoJudicial caso = obtenerCaso(casoCodigo, bloquear);
        return obtenerParticipacion(defendido, caso);
    }

    private SentenciaAsaltante obtenerParticipacion(Asaltante asaltante, CasoJudicial caso) {
        // La participación existe desde que se crea el caso, incluso sin sentencia.
        Optional<SentenciaAsaltante> resultado = sentenciaAsaltanteRepository
                .findByCasoJudicial_IdAndAsaltante_Id(caso.getId(), asaltante.getId());
        if (resultado.isEmpty()) {
            throw new ConflictoNegocioException("DefendidoNoInvolucradoException",
                    "El defendido no esta involucrado en el caso judicial consultado");
        }
        return resultado.get();
    }

    private void exigirPermisoPropioDefensa(Authentication autenticacion, Entidad entidad) {
        if (autenticacion == null || !autenticacion.isAuthenticated()
                || autenticacion instanceof AnonymousAuthenticationToken
                || !autorizadorPermisos.puedeLeerPropios(autenticacion, entidad)) {
            throw new AccesoDefensaDenegadoException("No tiene permiso de consulta de defensa sobre " + entidad.name());
        }
    }

    private String normalizar(String codigo) {
        return codigo.trim().toUpperCase(Locale.ROOT);
    }

    public Usuario obtenerFiscalAutenticado() {
        exigirLecturaPropiaFiscalia(Entidad.CASO_JUDICIAL);
        return obtenerUsuarioAutenticado(false, "Se requiere un usuario autenticado.");
    }

    public CasoJudicial obtenerCasoFiscaliaAutorizado(String codigo) {
        Usuario fiscal = obtenerFiscalAutenticado();
        Optional<CasoJudicial> resultado = casoJudicialRepository
                .findByCodigoAndFiscal_Id(normalizar(codigo), fiscal.getId());
        if (resultado.isEmpty()) {
            throw new AccessDeniedException("El caso no está asignado actualmente al usuario autenticado.");
        }
        return resultado.get();
    }

    @Transactional
    public CasoJudicial obtenerCasoFiscaliaParaPresentacion(String codigo) {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (!autorizadorPermisos.puedeEscribir(autenticacion, Entidad.PRUEBA_CULPABILIDAD)) {
            throw new AccessDeniedException("No tiene permiso para presentar pruebas de culpabilidad.");
        }
        Usuario fiscal = obtenerUsuarioAutenticado(true, "Se requiere un usuario autenticado.");
        if (rolRepository.findConBloqueoParaHabilitacionByUsuarioCodigo(
                fiscal.getCodigo(), Habilitacion.FISCALIA).isEmpty()) {
            throw new AccessDeniedException("Se requiere la habilitación vigente de fiscalía.");
        }
        CasoJudicial caso = obtenerCaso(codigo, true);
        if (caso.getFiscal() == null || !fiscal.getId().equals(caso.getFiscal().getId())) {
            throw new AccessDeniedException("El caso no está asignado actualmente al usuario autenticado.");
        }
        return caso;
    }

    public void exigirLecturaPropiaFiscalia(Entidad entidad) {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (!autorizadorPermisos.puedeLeerPropios(autenticacion, entidad)) {
            throw new AccessDeniedException("No tiene permiso de lectura propia sobre " + entidad.name());
        }
    }

    private Usuario obtenerUsuarioAutenticado(boolean bloquear, String mensajeAutenticacion) {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion == null || !autenticacion.isAuthenticated()
                || !(autenticacion.getPrincipal() instanceof UsuarioDetails)) {
            throw new AccessDeniedException(mensajeAutenticacion);
        }
        Optional<Usuario> resultado;
        if (bloquear) {
            resultado = usuarioRepository.findConBloqueoByCodigo(autenticacion.getName());
        } else {
            resultado = usuarioRepository.findByCodigo(autenticacion.getName());
        }
        if (resultado.isEmpty() || !resultado.get().isActivo()
                || !Boolean.TRUE.equals(resultado.get().getRol().getActivo())) {
            throw new AccessDeniedException("El usuario y su rol deben estar activos.");
        }
        return resultado.get();
    }

    public SentenciaAsaltante obtenerParticipacionParaConsultaPruebasDefensa(String asaltanteCodigo, String casoCodigo) {
        Usuario usuario = obtenerUsuarioAutenticado(false, "Se requiere un usuario autenticado para consultar pruebas.");
        boolean propia = exigirPermisoConsultaPruebas(Entidad.PRUEBA_DEFENSA);
        CasoJudicial caso = obtenerCaso(casoCodigo, false);
        Asaltante asaltante = obtenerAsaltante(asaltanteCodigo, false, "Asaltante");
        SentenciaAsaltante participacion = obtenerParticipacion(asaltante, caso);
        if (propia && !esFiscalAsignado(caso, usuario)
                && (asaltante.getAbogadoDefensor() == null
                || !usuario.getId().equals(asaltante.getAbogadoDefensor().getId()))) {
            throw new AccessDeniedException("No tiene una asignación vigente para consultar estas pruebas de defensa.");
        }
        return participacion;
    }

    public CasoJudicial obtenerCasoParaConsultaPruebasCulpabilidad(String casoCodigo) {
        Usuario usuario = obtenerUsuarioAutenticado(false, "Se requiere un usuario autenticado para consultar pruebas.");
        boolean propia = exigirPermisoConsultaPruebas(Entidad.PRUEBA_CULPABILIDAD);
        CasoJudicial caso = obtenerCaso(casoCodigo, false);
        if (propia && !esFiscalAsignado(caso, usuario)
                && !sentenciaAsaltanteRepository.existsByCasoJudicial_IdAndAsaltante_AbogadoDefensor_Id(
                        caso.getId(), usuario.getId())) {
            throw new AccessDeniedException("No tiene una asignación vigente para consultar estas pruebas de culpabilidad.");
        }
        return caso;
    }

    private boolean exigirPermisoConsultaPruebas(Entidad prueba) {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        // Se conserva la prioridad del alcance propio sobre la lectura general de Defensa.
        boolean propia = autorizadorPermisos.puedeLeerPropios(autenticacion, Entidad.ASALTANTE)
                || autorizadorPermisos.puedeLeerPropios(autenticacion, prueba);
        if (propia) {
            if (!autorizadorPermisos.puedeLeerPropios(autenticacion, prueba)
                    || !autorizadorPermisos.puedeLeerPropios(autenticacion, Entidad.ASALTANTE)
                    || !autorizadorPermisos.puedeLeerPropios(autenticacion, Entidad.CASO_JUDICIAL)
                    || !autorizadorPermisos.puedeLeerPropios(autenticacion, Entidad.SENTENCIA_ASALTANTE)) {
                throw new AccessDeniedException("Faltan permisos de lectura propia para consultar estas pruebas.");
            }
        } else if (!autorizadorPermisos.puedeLeerTodo(autenticacion, prueba)) {
            throw new AccessDeniedException("No tiene permiso para consultar estas pruebas.");
        }
        return propia;
    }

    private CasoJudicial obtenerCaso(String codigo, boolean bloquear) {
        Optional<CasoJudicial> resultado;
        if (bloquear) {
            resultado = casoJudicialRepository.findConBloqueoByCodigo(normalizar(codigo));
        } else {
            resultado = casoJudicialRepository.findByCodigo(normalizar(codigo));
        }
        if (resultado.isEmpty()) {
            throw new RecursoNoEncontradoException("Caso judicial", codigo);
        }
        return resultado.get();
    }

    private boolean esFiscalAsignado(CasoJudicial caso, Usuario usuario) {
        return caso.getFiscal() != null && usuario.getId().equals(caso.getFiscal().getId());
    }
}
