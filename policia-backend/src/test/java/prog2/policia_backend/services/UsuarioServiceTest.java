package prog2.policia_backend.services;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import prog2.policia_backend.DTOs.CambioPasswordDTO;
import prog2.policia_backend.DTOs.UsuarioDTO;
import prog2.policia_backend.enums.MotivoBajaPersona;
import prog2.policia_backend.exceptions.*;
import prog2.policia_backend.models.*;
import prog2.policia_backend.repositories.ContratoVigilanciaRepository;
import prog2.policia_backend.repositories.UsuarioRepository;
import prog2.policia_backend.repositories.RolRepository;
import prog2.policia_backend.security.AutorizadorPermisos;
import prog2.policia_backend.security.SeguridadAdministrativa;
import prog2.policia_backend.services.rules.ReglaBajaUsuario;
import prog2.policia_backend.services.rules.ReglaBajaVigilante;
import prog2.policia_backend.DTOs.ResultadoBajaUsuarioDTO;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UsuarioServiceTest {

    private UsuarioRepository usuarioRepository;
    private RolRepository rolRepository;
    private PasswordEncoder passwordEncoder;
    private UsuarioService usuarioService;
    private ContratoVigilanciaRepository contratoVigilanciaRepository;

    @BeforeEach
    void setUp() {
        usuarioRepository = mock(UsuarioRepository.class);
        rolRepository = mock(RolRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        contratoVigilanciaRepository = mock(ContratoVigilanciaRepository.class);
        List<ReglaBajaUsuario> reglasBaja = new ArrayList<>();
        reglasBaja.add(new ReglaBajaVigilante(contratoVigilanciaRepository));

        usuarioService = new UsuarioService(
                usuarioRepository,
                rolRepository,
                passwordEncoder,
                reglasBaja,
                new AutorizadorPermisos(new SeguridadAdministrativa())
        );
    }

    @AfterEach
    void limpiarContexto() {
        SecurityContextHolder.clearContext();
    }

    private Rol crearRol(String nombre, String prefijo) {
        Rol rol = new Rol(nombre, prefijo, null, java.util.Set.of());
        ReflectionTestUtils.setField(rol, "id", 1L);
        return rol;
    }

    private Usuario crearUsuario(String codigo, String nombre, boolean activo) {
        Rol rol;
        if (codigo.startsWith("VIG")) {
            rol = crearRol("VIGILANTE", "VIG");
        } else {
            rol = crearRol("ADMINISTRADOR", "ADM");
        }
        Usuario usuario = new Usuario(nombre, LocalDate.now().minusYears(30), rol);
        usuario.cambiarPassword("encoded");
        ReflectionTestUtils.setField(usuario, "id", 1L);
        usuario.asignarCodigo(codigo);
        if (!activo) {
            usuario.darDeBaja(MotivoBajaPersona.RENUNCIA);
        }

        return usuario;
    }

    private UsuarioDTO crearDTO(String nombre, String rol) {
        UsuarioDTO dto = new UsuarioDTO();

        dto.setNombre(nombre);
        dto.setPassword("clave123");
        dto.setRol(rol);

        return dto;
    }

    private void autenticar(String codigo) {
        UsernamePasswordAuthenticationToken autenticacion
                = new UsernamePasswordAuthenticationToken(codigo, "password");

        SecurityContextHolder.getContext().setAuthentication(autenticacion);
    }

    // LISTAR
    @Test
    void listarTodosLosUsuarios() {
        Usuario usuario = crearUsuario("ADM00001", "Juan Perez", true);

        Usuario vigilante = new Usuario(
                "Pedro Gomez", LocalDate.now().minusYears(25), crearRol("VIGILANTE", "VIG"));
        vigilante.cambiarPassword("encoded");
        ReflectionTestUtils.setField(vigilante, "id", 2L);
        vigilante.asignarCodigo("VIG00001");

        List<Usuario> usuarios = new ArrayList<>();
        usuarios.add(usuario);
        usuarios.add(vigilante);

        when(usuarioRepository.findAll()).thenReturn(usuarios);

        List<UsuarioDTO> resultado = usuarioService.listar(null);

        assertEquals(2, resultado.size());
        assertEquals("ADM00001", resultado.get(0).getCodigo());
        assertEquals("VIG00001", resultado.get(1).getCodigo());
    }

    @Test
    void listarUsuariosPorEstado() {
        Usuario usuario = crearUsuario("ADM00001", "Juan Perez", true);
        Usuario inactivo = crearUsuario("ADM00002", "Maria Gomez", false);
        ReflectionTestUtils.setField(inactivo, "id", 2L);

        List<Usuario> usuarios = new ArrayList<>();
        usuarios.add(usuario);
        usuarios.add(inactivo);

        when(usuarioRepository.findAll()).thenReturn(usuarios);

        List<UsuarioDTO> resultado = usuarioService.listar(true);

        assertEquals(2, resultado.size());
        assertTrue(resultado.get(0).getActivo());
        assertFalse(resultado.get(1).getActivo());
        verify(usuarioRepository).findAll();
    }

    @Test
    void listarSinResultados() {
        when(usuarioRepository.findAll()).thenReturn(new ArrayList<Usuario>());

        List<UsuarioDTO> resultado = usuarioService.listar(null);

        assertTrue(resultado.isEmpty());
    }

    // LISTAR PROPIO
    @Test
    void listarPropioDevuelveSusDatos() {
        Usuario usuario = crearUsuario("ADM00001", "Juan Perez", true);

        when(usuarioRepository.findByCodigo("ADM00001"))
                .thenReturn(Optional.of(usuario));

        List<UsuarioDTO> resultado = usuarioService.listarPropio("ADM00001", null);

        assertEquals(1, resultado.size());
        assertEquals("ADM00001", resultado.get(0).getCodigo());
    }

    @Test
    void listarPropioNoAplicaFiltroVisualDeEstado() {
        Usuario usuario = crearUsuario("ADM00001", "Juan Perez", true);

        when(usuarioRepository.findByCodigo("ADM00001"))
                .thenReturn(Optional.of(usuario));

        List<UsuarioDTO> resultado = usuarioService.listarPropio("ADM00001", false);

        assertEquals(1, resultado.size());
        assertEquals("ADM00001", resultado.get(0).getCodigo());
    }

    @Test
    void listarPropioPermiteVigilantes() {
        Usuario vigilante = new Usuario(
                "Pedro Gomez", LocalDate.now().minusYears(25), crearRol("VIGILANTE", "VIG"));
        vigilante.cambiarPassword("encoded");
        vigilante.asignarCodigo("VIG00001");

        when(usuarioRepository.findByCodigo("VIG00001"))
                .thenReturn(Optional.of(vigilante));

        List<UsuarioDTO> resultado = usuarioService.listarPropio("VIG00001", null);

        assertEquals(1, resultado.size());
        assertEquals("VIG00001", resultado.get(0).getCodigo());
    }

    // BUSCAR POR NOMBRE

    // BUSCAR POR CODIGO
    @Test
    void buscarPorCodigoEncuentraUsuario() {
        Usuario usuario = crearUsuario("ADM00001", "Juan Perez", true);

        when(usuarioRepository.findByCodigo("ADM00001"))
                .thenReturn(Optional.of(usuario));

        UsuarioDTO resultado = usuarioService.buscarPorCodigo(" adm00001 ");

        assertEquals("ADM00001", resultado.getCodigo());
        verify(usuarioRepository).findByCodigo("ADM00001");
    }

    @Test
    void buscarPorCodigoPermiteVigilantes() {
        Usuario vigilante = crearUsuario("VIG00001", "Juan Perez", true);

        when(usuarioRepository.findByCodigo("VIG00001")).thenReturn(Optional.of(vigilante));

        UsuarioDTO resultado = usuarioService.buscarPorCodigo("VIG00001");

        assertEquals("VIG00001", resultado.getCodigo());
    }

    @Test
    void buscarPorCodigoInexistenteLanzaExcepcion() {
        when(usuarioRepository.findByCodigo("ADM00001"))
                .thenReturn(Optional.empty());

        try {
            usuarioService.buscarPorCodigo("ADM00001");
            fail("Debía lanzar RecursoNoEncontradoException");
        } catch (RecursoNoEncontradoException e) {
            assertNotNull(e);
        }
    }

    // GUARDAR
    @Test
    void guardarUsuarioCorrectamente() {
        Rol rol = crearRol("ADMINISTRADOR", "ADM");
        when(rolRepository.findByNombre("ADMINISTRADOR"))
                .thenReturn(Optional.of(rol));

        when(passwordEncoder.encode("clave123"))
                .thenReturn("encoded");

        when(usuarioRepository.save(any(Usuario.class)))
                .thenAnswer(new org.mockito.stubbing.Answer<Usuario>() {
                    @Override
                    public Usuario answer(org.mockito.invocation.InvocationOnMock invocation) {
                        Usuario usuario = invocation.getArgument(0);
                        if (usuario.getId() == null) {
                            ReflectionTestUtils.setField(usuario, "id", 1L);
                        }
                        return usuario;
                    }
                });

        when(usuarioRepository.existsByCodigo(anyString()))
                .thenReturn(false);

        UsuarioDTO dto = crearDTO("Juan Perez", "ADMINISTRADOR");
        dto.setFechaNacimiento(LocalDate.now().minusYears(30));

        UsuarioDTO resultado = usuarioService.guardar(dto);

        assertNotNull(resultado);
        assertNotNull(resultado.getCodigo());
        assertEquals("Juan Perez", resultado.getNombre());
        assertTrue(resultado.getActivo());
        assertEquals(30, resultado.getEdad());

        verify(usuarioRepository, times(2)).save(any(Usuario.class));
        verify(passwordEncoder).encode("clave123");
    }

    @Test
    void guardarPermiteRolVigilante() {
        Rol rol = crearRol("VIGILANTE", "VIG");
        when(rolRepository.findByNombre("VIGILANTE")).thenReturn(Optional.of(rol));
        when(passwordEncoder.encode("clave123")).thenReturn("encoded");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(new org.mockito.stubbing.Answer<Usuario>() {
            @Override
            public Usuario answer(org.mockito.invocation.InvocationOnMock invocation) {
                Usuario usuario = invocation.getArgument(0);
                if (usuario.getId() == null) {
                    ReflectionTestUtils.setField(usuario, "id", 1L);
                }
                return usuario;
            }
        });
        UsuarioDTO dto = crearDTO("Juan Perez", "VIGILANTE");
        dto.setFechaNacimiento(LocalDate.now().minusYears(30));

        UsuarioDTO resultado = usuarioService.guardar(dto);

        assertEquals("VIGILANTE", resultado.getRol());
        assertEquals("Juan Perez", resultado.getNombre());
        verify(usuarioRepository, times(2)).save(any(Usuario.class));
    }

    @Test
    void guardarRechazaRolInexistente() {
        when(rolRepository.findByNombre("ADMINISTRADOR"))
                .thenReturn(Optional.empty());

        try {
            usuarioService.guardar(crearDTO("Juan Perez", "ADMINISTRADOR"));
            fail("Debía lanzar RecursoNoEncontradoException");
        } catch (RecursoNoEncontradoException e) {
            assertNotNull(e);
        }
    }

    // ACTUALIZAR
    @Test
    void actualizarNombreCorrectamente() {
        Usuario usuario = crearUsuario("ADM00001", "Juan Perez", true);

        when(usuarioRepository.findConBloqueoByCodigo("ADM00001"))
                .thenReturn(Optional.of(usuario));

        when(usuarioRepository.save(any(Usuario.class)))
                .thenReturn(usuario);

        UsuarioDTO dto = new UsuarioDTO();
        dto.setNombre("Carlos Gomez");

        UsuarioDTO resultado = usuarioService.actualizar("ADM00001", dto);

        assertEquals("Carlos Gomez", resultado.getNombre());
        verify(usuarioRepository).save(usuario);
    }

    @Test
    void actualizarContraseñaCorrectamente() {
        Usuario usuario = crearUsuario("ADM00001", "Juan Perez", true);

        when(usuarioRepository.findConBloqueoByCodigo("ADM00001"))
                .thenReturn(Optional.of(usuario));

        when(passwordEncoder.encode("nueva123"))
                .thenReturn("nuevaEncoded");

        when(usuarioRepository.save(any(Usuario.class)))
                .thenReturn(usuario);

        UsuarioDTO dto = new UsuarioDTO();
        dto.setPassword("nueva123");

        usuarioService.actualizar("ADM00001", dto);

        assertEquals("nuevaEncoded", usuario.getPassword());
        verify(passwordEncoder).encode("nueva123");
    }

    @Test
    void actualizarRechazaUsuarioInactivo() {
        Usuario usuario = crearUsuario("ADM00001", "Juan Perez", false);

        when(usuarioRepository.findConBloqueoByCodigo("ADM00001"))
                .thenReturn(Optional.of(usuario));

        try {
            usuarioService.actualizar("ADM00001", new UsuarioDTO());
            fail("Debía lanzar EstadoEntidadInvalidoException");
        } catch (EstadoEntidadInvalidoException e) {
            assertNotNull(e);
        }

        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void actualizarRechazaCambioDeRol() {
        autenticar("ADM00002");
        Usuario usuario = crearUsuario("ADM00001", "Juan Perez", true);

        when(usuarioRepository.findConBloqueoByCodigo("ADM00001"))
                .thenReturn(Optional.of(usuario));

        UsuarioDTO dto = new UsuarioDTO();
        dto.setRol("VIGILANTE");

        try {
            usuarioService.actualizar("ADM00001", dto);
            fail("Debía lanzar OperacionNoPermitidaException");
        } catch (OperacionNoPermitidaException e) {
            assertEquals("No se puede cambiar el rol de un usuario existente.", e.getMessage());
        }
        assertEquals("ADMINISTRADOR", usuario.getRol().getNombre());
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    // ELIMINAR
    @Test
    void eliminarUsuarioCorrectamente() {
        Usuario usuario = crearUsuario("ADM00001", "Juan Perez", true);

        autenticar("ADM00002");

        when(usuarioRepository.findConBloqueoByCodigo("ADM00001"))
                .thenReturn(Optional.of(usuario));

        UsuarioDTO dto = new UsuarioDTO();
        dto.setMotivoBaja(MotivoBajaPersona.RENUNCIA);

        ResultadoBajaUsuarioDTO resultado = usuarioService.eliminar("ADM00001", dto);

        assertFalse(usuario.isActivo());
        assertEquals("Usuario dado de baja.", resultado.getMensaje());
        assertNull(resultado.getDefendidosDesvinculados());
        assertEquals(MotivoBajaPersona.RENUNCIA, usuario.getMotivoBaja());

        verify(usuarioRepository).save(usuario);
    }

    @Test
    void eliminarExigeMotivoBaja() {
        Usuario usuario = crearUsuario("ADM00001", "Juan Perez", true);

        autenticar("ADM00002");

        when(usuarioRepository.findConBloqueoByCodigo("ADM00001"))
                .thenReturn(Optional.of(usuario));

        try {
            usuarioService.eliminar("ADM00001", new UsuarioDTO());
            fail("Debía lanzar MotivoBajaInvalidoException");
        } catch (MotivoBajaInvalidoException e) {
            assertNotNull(e);
        }

        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void eliminarRechazaUsuarioYaInactivo() {
        Usuario usuario = crearUsuario("ADM00001", "Juan Perez", false);

        autenticar("ADM00002");

        when(usuarioRepository.findConBloqueoByCodigo("ADM00001"))
                .thenReturn(Optional.of(usuario));

        UsuarioDTO dto = new UsuarioDTO();
        dto.setMotivoBaja(MotivoBajaPersona.RENUNCIA);

        try {
            usuarioService.eliminar("ADM00001", dto);
            fail("Debía lanzar EstadoEntidadInvalidoException");
        } catch (EstadoEntidadInvalidoException e) {
            assertNotNull(e);
        }
    }

    @Test
    void administradorNoPuedeEliminarseASiMismo() {
        Usuario usuario = crearUsuario("ADM00001", "Juan Perez", true);

        autenticar("ADM00001");

        when(usuarioRepository.findConBloqueoByCodigo("ADM00001"))
                .thenReturn(Optional.of(usuario));

        UsuarioDTO dto = new UsuarioDTO();
        dto.setMotivoBaja(MotivoBajaPersona.RENUNCIA);

        try {
            usuarioService.eliminar("ADM00001", dto);
            fail("Debía lanzar OperacionNoPermitidaException");
        } catch (OperacionNoPermitidaException e) {
            assertNotNull(e);
        }

        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    // REACTIVAR
    @Test
    void reactivarUsuarioCorrectamente() {
        Usuario usuario = crearUsuario("ADM00001", "Juan Perez", false);

        when(usuarioRepository.findByCodigo("ADM00001"))
                .thenReturn(Optional.of(usuario));

        when(usuarioRepository.save(any(Usuario.class)))
                .thenReturn(usuario);

        UsuarioDTO resultado = usuarioService.reactivar("ADM00001");

        assertTrue(usuario.isActivo());
        assertNull(usuario.getMotivoBaja());
        assertEquals("ADM00001", resultado.getCodigo());
    }

    @Test
    void reactivarRechazaUsuarioYaActivo() {
        Usuario usuario = crearUsuario("ADM00001", "Juan Perez", true);

        when(usuarioRepository.findByCodigo("ADM00001"))
                .thenReturn(Optional.of(usuario));

        try {
            usuarioService.reactivar("ADM00001");
            fail("Debía lanzar EstadoEntidadInvalidoException");
        } catch (EstadoEntidadInvalidoException e) {
            assertNotNull(e);
        }
    }

    @Test
    void reactivarRechazaUsuarioFallecido() {
        Usuario usuario = crearUsuario("ADM00001", "Juan Perez", true);
        usuario.darDeBaja(MotivoBajaPersona.FALLECIMIENTO);

        when(usuarioRepository.findByCodigo("ADM00001"))
                .thenReturn(Optional.of(usuario));

        try {
            usuarioService.reactivar("ADM00001");
            fail("Debía lanzar RecursoNoReactivableException");
        } catch (RecursoNoReactivableException e) {
            assertNotNull(e);
        }
    }

    @Test
    void cambiarPasswordCorrectamente() {
        Usuario usuario = crearUsuario("ADM00001", "Juan Perez", true);
        autenticar("ADM00001");

        when(usuarioRepository.findByCodigo("ADM00001"))
                .thenReturn(Optional.of(usuario));

        when(passwordEncoder.matches("actual123", "encoded"))
                .thenReturn(true);

        when(passwordEncoder.encode("nueva123"))
                .thenReturn("nuevaEncoded");

        CambioPasswordDTO dto = new CambioPasswordDTO();
        dto.setPasswordActual("actual123");
        dto.setPasswordNueva("nueva123");

        usuarioService.cambiarPassword(dto);

        assertEquals("nuevaEncoded", usuario.getPassword());
        verify(passwordEncoder).matches("actual123", "encoded");
        verify(passwordEncoder).encode("nueva123");
        verify(usuarioRepository).save(usuario);
    }

    @Test
    void cambiarPasswordRechazaPasswordActualIncorrecta() {
        Usuario usuario = crearUsuario("ADM00001", "Juan Perez", true);
        autenticar("ADM00001");

        when(usuarioRepository.findByCodigo("ADM00001"))
                .thenReturn(Optional.of(usuario));

        CambioPasswordDTO dto = new CambioPasswordDTO();
        dto.setPasswordActual("incorrecta");
        dto.setPasswordNueva("nueva123");

        try {
            usuarioService.cambiarPassword(dto);
            fail("Debía lanzar OperacionNoPermitidaException");
        } catch (OperacionNoPermitidaException e) {
            assertNotNull(e);
        }

        verify(usuarioRepository, never()).save(any(Usuario.class));
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    void cambiarPasswordRechazaUsuarioInactivo() {
        Usuario usuario = crearUsuario("ADM00001", "Juan Perez", false);
        autenticar("ADM00001");

        when(usuarioRepository.findByCodigo("ADM00001"))
                .thenReturn(Optional.of(usuario));

        when(passwordEncoder.matches("actual123", "encoded"))
                .thenReturn(true);

        CambioPasswordDTO dto = new CambioPasswordDTO();
        dto.setPasswordActual("actual123");
        dto.setPasswordNueva("nueva123");

        try {
            usuarioService.cambiarPassword(dto);
            fail("Debía lanzar EstadoEntidadInvalidoException");
        } catch (EstadoEntidadInvalidoException e) {
            assertNotNull(e);
        }

        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void cambiarPasswordPermiteVigilantes() {
        Usuario vigilante = new Usuario(
                "Juan Perez", LocalDate.now().minusYears(30), crearRol("VIGILANTE", "VIG"));
        vigilante.cambiarPassword("encoded");
        vigilante.asignarCodigo("VIG00001");

        autenticar("VIG00001");

        when(usuarioRepository.findByCodigo("VIG00001"))
                .thenReturn(Optional.of(vigilante));

        when(passwordEncoder.matches("actual123", "encoded"))
                .thenReturn(true);

        when(passwordEncoder.encode("nueva123"))
                .thenReturn("nuevaEncoded");

        CambioPasswordDTO dto = new CambioPasswordDTO();
        dto.setPasswordActual("actual123");
        dto.setPasswordNueva("nueva123");

        usuarioService.cambiarPassword(dto);

        assertEquals("nuevaEncoded", vigilante.getPassword());
        verify(usuarioRepository).save(vigilante);
    }
}
