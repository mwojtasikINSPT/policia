package prog2.policia_backend.services;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import prog2.policia_backend.DTOs.RolDTO;
import prog2.policia_backend.DTOs.RolPermisoEntidadDTO;
import prog2.policia_backend.enums.Entidad;
import prog2.policia_backend.enums.Habilitacion;
import prog2.policia_backend.enums.Permiso;
import prog2.policia_backend.exceptions.OperacionNoPermitidaException;
import prog2.policia_backend.exceptions.RecursoNoEncontradoException;
import prog2.policia_backend.exceptions.RolAbogadoInvalidoException;
import prog2.policia_backend.models.Asaltante;
import prog2.policia_backend.models.Rol;
import prog2.policia_backend.models.Usuario;
import prog2.policia_backend.repositories.AsaltanteRepository;
import prog2.policia_backend.repositories.ContratoVigilanciaRepository;
import prog2.policia_backend.repositories.RolRepository;
import prog2.policia_backend.repositories.UsuarioRepository;
import prog2.policia_backend.services.rules.ReglaRetiroDefensa;
import prog2.policia_backend.services.rules.ReglaRetiroVigilancia;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class RolServiceTest {
    private RolRepository roles;
    private UsuarioRepository usuarios;
    private AsaltanteRepository asaltantes;
    private ContratoVigilanciaRepository contratos;
    private RolService servicio;

    @BeforeEach
    void setUp() {
        roles = mock(RolRepository.class);
        usuarios = mock(UsuarioRepository.class);
        asaltantes = mock(AsaltanteRepository.class);
        contratos = mock(ContratoVigilanciaRepository.class);

        DesvinculacionDefensaService desvinculacion = new DesvinculacionDefensaService(asaltantes);

        servicio = new RolService(
                roles,
                usuarios,
                List.of(
                        new ReglaRetiroDefensa(desvinculacion),
                        new ReglaRetiroVigilancia(contratos)),
                desvinculacion);
    }

    @Test
    void buscarRolInexistente() {
        when(roles.findByCodigo("ROL1")).thenReturn(Optional.empty());
        assertThrows(RecursoNoEncontradoException.class, () -> servicio.buscarPorCodigo("rol1"));
    }

    @Test
    void noPermiteDarDeBajaRolConUsuariosActivos() {
        Rol rol = new Rol("SUPERVISOR", "SUP", null, Set.of());
        ReflectionTestUtils.setField(rol, "id", 1L);
        when(roles.findByCodigo("ROL1")).thenReturn(Optional.of(rol));
        when(usuarios.existsByRol_IdAndActivoTrue(1L)).thenReturn(true);
        assertThrows(OperacionNoPermitidaException.class, () -> servicio.eliminar("ROL1"));
        verify(roles, never()).save(any());
    }

    @Test
    void noPermiteCrearRolSinPermisos() {
        RolDTO dto = new RolDTO();
        dto.setNombre("VIGILANTE");
        dto.setPrefijo("VIG");
        assertThrows(OperacionNoPermitidaException.class, () -> servicio.guardar(dto));
        verify(roles, never()).save(any());
    }

    @Test
    void actualizaPermisosPorEntidad() {
        Rol rol = new Rol("VIGILANTE", "VIG", null, Set.of());
        RolPermisoEntidadDTO permiso = new RolPermisoEntidadDTO();
        permiso.setEntidad(Entidad.CONTRATO_VIGILANCIA);
        permiso.setPermiso(Permiso.LECTURA_DATOS_PROPIOS);
        RolDTO dto = new RolDTO();
        dto.setPermisosPorEntidad(Set.of(permiso));
        when(roles.findConBloqueoByCodigo("ROL1")).thenReturn(Optional.of(rol));
        when(roles.save(rol)).thenReturn(rol);
        RolDTO resultado = servicio.actualizar("ROL1", dto);
        assertEquals(1, resultado.getPermisosPorEntidad().size());
        assertEquals(Permiso.LECTURA_DATOS_PROPIOS, resultado.getPermisosPorEntidad().iterator().next().getPermiso());
    }

    @Test
    void actualizaTodasLasHabilitaciones() {
        Rol rol = new Rol("MULTI", "MUL", null, Set.of());
        RolDTO dto = new RolDTO();
        dto.setHabilitaciones(Set.of(Habilitacion.DEFENSA, Habilitacion.VIGILANCIA));

        when(roles.findConBloqueoByCodigo("ROL1")).thenReturn(Optional.of(rol));
        when(roles.save(rol)).thenReturn(rol);

        RolDTO resultado = servicio.actualizar("ROL1", dto);

        assertEquals(2, resultado.getHabilitaciones().size());
        assertTrue(rol.tieneHabilitacion(Habilitacion.DEFENSA));
        assertTrue(rol.tieneHabilitacion(Habilitacion.VIGILANCIA));
    }

    @Test
    void permiteRetirarDefensaYDesvinculaDefendidos() {
        Rol rol = new Rol("ABOGADO", "ABO", null, Set.of(Habilitacion.DEFENSA));
        ReflectionTestUtils.setField(rol, "id", 1L);

        RolDTO dto = new RolDTO();
        dto.setHabilitaciones(Set.of());

        Asaltante defendido = mock(Asaltante.class);

        when(roles.findConBloqueoByCodigo("ROL1")).thenReturn(Optional.of(rol));
        when(asaltantes.findByAbogadoDefensor_Rol_Id(1L))
                .thenReturn(List.of(defendido));
        when(roles.save(any(Rol.class))).thenReturn(rol);

        servicio.actualizar("ROL1", dto);

        verify(defendido).desvincularAbogadoDefensor();
        verify(asaltantes).saveAll(List.of(defendido));
        assertFalse(rol.tieneHabilitacion(Habilitacion.DEFENSA));
    }

    @Test
    void impideRetirarVigilanciaConContratosActivos() {
        Rol rol = new Rol("VIGILANTE", "VIG", null, Set.of(Habilitacion.VIGILANCIA));
        ReflectionTestUtils.setField(rol, "id", 1L);
        RolDTO dto = new RolDTO();
        dto.setHabilitaciones(Set.of());

        when(roles.findConBloqueoByCodigo("ROL1")).thenReturn(Optional.of(rol));
        when(contratos.existsByVigilante_Rol_IdAndFechaGreaterThanEqualAndActivoTrue(
                eq(1L), any(LocalDate.class))).thenReturn(true);

        assertThrows(OperacionNoPermitidaException.class,
                () -> servicio.actualizar("ROL1", dto));
        verify(roles, never()).save(any());
    }

    @Test
    void permiteRetirarHabilitacionesSinRelaciones() {
        Rol rol = new Rol("MULTI", "MUL", null,
                Set.of(Habilitacion.DEFENSA, Habilitacion.VIGILANCIA));
        ReflectionTestUtils.setField(rol, "id", 1L);
        RolDTO dto = new RolDTO();
        dto.setHabilitaciones(Set.of());

        when(roles.findConBloqueoByCodigo("ROL1")).thenReturn(Optional.of(rol));
        when(roles.save(rol)).thenReturn(rol);

        RolDTO resultado = servicio.actualizar("ROL1", dto);

        assertTrue(resultado.getHabilitaciones().isEmpty());
        assertFalse(rol.tieneHabilitacion(Habilitacion.DEFENSA));
        assertFalse(rol.tieneHabilitacion(Habilitacion.VIGILANCIA));
    }

    @Test
    void rechazaHabilitacionesNulas() {
        assertThrows(OperacionNoPermitidaException.class,
                () -> new Rol("SIN_HABILITACIONES", "SIN", null, null));
    }

    @Test
    void impideAsignarAbogadoSinHabilitacionDeDefensa() {
        Rol rolSinDefensa = new Rol("VIGILANTE", "VIG", null,
                Set.of(Habilitacion.VIGILANCIA));
        Usuario abogado = new Usuario(
                "Abogado", LocalDate.of(1990, 1, 1), rolSinDefensa);
        Asaltante asaltante = new Asaltante("Defendido", null);

        assertThrows(RolAbogadoInvalidoException.class,
                () -> asaltante.asignarAbogadoDefensor(abogado));
    }
}
