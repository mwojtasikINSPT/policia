package prog2.policia_backend.services;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import prog2.policia_backend.DTOs.ContratoVigilanciaDTO;
import prog2.policia_backend.enums.Entidad;
import prog2.policia_backend.enums.Habilitacion;
import prog2.policia_backend.enums.MotivoBajaContrato;
import prog2.policia_backend.enums.MotivoBajaPersona;
import prog2.policia_backend.enums.MotivoCierreSucursal;
import prog2.policia_backend.exceptions.*;
import prog2.policia_backend.models.*;
import prog2.policia_backend.repositories.*;
import prog2.policia_backend.security.AutorizadorPermisos;

import org.springframework.security.core.Authentication;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class ContratoVigilanciaServiceTest {

    private ContratoVigilanciaRepository contratoRepository;
    private UsuarioRepository usuarioRepository;
    private SucursalRepository sucursalRepository;
    private AutorizadorPermisos autorizadorPermisos;
    private RolRepository rolRepository;
    private ContratoVigilanciaService contratoService;

    @BeforeEach
    void setUp() {
        contratoRepository = mock(ContratoVigilanciaRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        sucursalRepository = mock(SucursalRepository.class);
        autorizadorPermisos = mock(AutorizadorPermisos.class);
        rolRepository = mock(RolRepository.class);
        when(rolRepository.findConBloqueoParaHabilitacionByUsuarioCodigo(
                anyString(), eq(Habilitacion.VIGILANCIA)))
                .thenReturn(Optional.of(new Rol("VIGILANTE", "VIG", null,
                        java.util.Set.of(Habilitacion.VIGILANCIA))));

        contratoService = new ContratoVigilanciaService(contratoRepository, usuarioRepository, sucursalRepository, autorizadorPermisos, rolRepository);
    }

    private Usuario crearVigilante() {
        return crearVigilante(1L, "VIG00001");
    }

    private Usuario crearVigilante(Long id, String codigo) {
        Rol rol = new Rol("VIGILANTE", "VIG", null,
                java.util.Set.of(Habilitacion.VIGILANCIA));
        Usuario vigilante = new Usuario(
                "Juan Perez", LocalDate.now().minusYears(30), rol);
        vigilante.cambiarPassword("encoded");
        ReflectionTestUtils.setField(vigilante, "id", id);
        vigilante.asignarCodigo(codigo);

        return vigilante;
    }

    private Sucursal crearSucursal() {
        return crearSucursal(1L, "SUC00001");
    }

    private Sucursal crearSucursal(Long id, String codigo) {
        EntidadBancaria entidad = new EntidadBancaria("Banco Nacional", "Buenos Aires");
        Sucursal sucursal = new Sucursal("Av. Siempre Viva 123", 10, entidad);
        ReflectionTestUtils.setField(sucursal, "id", id);
        sucursal.asignarCodigo(codigo);

        return sucursal;
    }

    private ContratoVigilancia crearContrato(
            String codigo,
            LocalDate fecha,
            boolean activo) {

        LocalDate fechaValida = fecha.isBefore(LocalDate.now()) ? LocalDate.now() : fecha;
        ContratoVigilancia contrato = new ContratoVigilancia(
                fechaValida, true, crearVigilante(), crearSucursal());
        if (fecha.isBefore(LocalDate.now())) {
            ReflectionTestUtils.setField(contrato, "fecha", fecha);
        }
        ReflectionTestUtils.setField(contrato, "id", 1L);
        contrato.asignarCodigo(codigo);
        if (!activo) {
            contrato.darDeBaja(MotivoBajaContrato.CANCELACION);
        }

        return contrato;
    }

    private ContratoVigilanciaDTO crearDTO(LocalDate fecha) {
        ContratoVigilanciaDTO dto = new ContratoVigilanciaDTO();

        dto.setFecha(fecha);
        dto.setConArma(true);
        dto.setVigilanteCodigo("VIG00001");
        dto.setSucursalCodigo("SUC00001");

        return dto;
    }

    private void configurarGuardado() {
        when(contratoRepository.save(any(ContratoVigilancia.class)))
                .thenAnswer(new org.mockito.stubbing.Answer<ContratoVigilancia>() {
                    @Override
                    public ContratoVigilancia answer(
                            org.mockito.invocation.InvocationOnMock invocation) {

                        ContratoVigilancia contrato
                                = invocation.getArgument(0);

                        if (contrato.getId() == null) {
                            ReflectionTestUtils.setField(contrato, "id", 1L);
                        }

                        return contrato;
                    }
                });
    }

    // LISTAR
    @Test
    void listarTodosLosContratos() {
        List<ContratoVigilancia> contratos = new ArrayList<>();
        contratos.add(crearContrato(
                "CDV00001", LocalDate.now().plusDays(5), true
        ));

        when(contratoRepository.findAll())
                .thenReturn(contratos);

        Authentication auth = mock(Authentication.class);
        when(autorizadorPermisos.puedeLeerTodo(eq(auth), eq(Entidad.CONTRATO_VIGILANCIA)))
                .thenReturn(true);

        List<ContratoVigilanciaDTO> resultado
                = contratoService.listar(auth);

        assertEquals(1, resultado.size());
        assertEquals("CDV00001", resultado.get(0).getCodigo());
    }

    // BUSCAR
    @Test
    void buscarPorCodigoEncuentraContrato() {
        ContratoVigilancia contrato = crearContrato(
                "CDV00001", LocalDate.now().plusDays(5), true
        );

        when(contratoRepository.findByCodigo("CDV00001"))
                .thenReturn(Optional.of(contrato));

        ContratoVigilanciaDTO resultado
                = contratoService.buscarPorCodigo("CDV00001");

        assertEquals("CDV00001", resultado.getCodigo());
        assertEquals("VIG00001", resultado.getVigilanteCodigo());
        assertEquals("SUC00001", resultado.getSucursalCodigo());
    }

    @Test
    void buscarPorCodigoInexistenteLanzaExcepcion() {
        when(contratoRepository.findByCodigo("CDV00001"))
                .thenReturn(Optional.empty());

        try {
            contratoService.buscarPorCodigo("CDV00001");
            fail("Debía lanzar RecursoNoEncontradoException");
        } catch (RecursoNoEncontradoException e) {
            assertNotNull(e);
        }
    }

    // GUARDAR
    @Test
    void guardarContratoCorrectamente() {
        Usuario vigilante = crearVigilante();
        Sucursal sucursal = crearSucursal();

        when(usuarioRepository.findByCodigo("VIG00001"))
                .thenReturn(Optional.of(vigilante));

        when(sucursalRepository.findByCodigo("SUC00001"))
                .thenReturn(Optional.of(sucursal));

        when(contratoRepository
                .existsByVigilante_IdAndFechaAndActivoTrue(
                        1L, LocalDate.now().plusDays(5)))
                .thenReturn(false);

        configurarGuardado();

        ContratoVigilanciaDTO resultado
                = contratoService.guardar(
                        crearDTO(LocalDate.now().plusDays(5))
                );

        assertNotNull(resultado);
        assertNotNull(resultado.getCodigo());
        assertTrue(resultado.getActivo());
        assertEquals("VIG00001", resultado.getVigilanteCodigo());
        assertEquals("SUC00001", resultado.getSucursalCodigo());

        verify(contratoRepository, times(2))
                .save(any(ContratoVigilancia.class));
    }

    @Test
    void guardarRechazaVigilanteInexistente() {
        when(usuarioRepository.findByCodigo("VIG00001"))
                .thenReturn(Optional.empty());

        try {
            contratoService.guardar(
                    crearDTO(LocalDate.now().plusDays(5))
            );
            fail("Debía lanzar RecursoNoEncontradoException");
        } catch (RecursoNoEncontradoException e) {
            assertNotNull(e);
        }
    }

    @Test
    void guardarRechazaVigilanteInactivo() {
        Usuario vigilante = crearVigilante();
        vigilante.darDeBaja(MotivoBajaPersona.RENUNCIA);

        when(usuarioRepository.findByCodigo("VIG00001"))
                .thenReturn(Optional.of(vigilante));

        try {
            contratoService.guardar(
                    crearDTO(LocalDate.now().plusDays(5))
            );
            fail("Debía lanzar EstadoEntidadInvalidoException");
        } catch (EstadoEntidadInvalidoException e) {
            assertNotNull(e);
        }
    }

    @Test
    void guardarRechazaSucursalInexistente() {
        when(usuarioRepository.findByCodigo("VIG00001"))
                .thenReturn(Optional.of(crearVigilante()));

        when(sucursalRepository.findByCodigo("SUC00001"))
                .thenReturn(Optional.empty());

        try {
            contratoService.guardar(
                    crearDTO(LocalDate.now().plusDays(5))
            );
            fail("Debía lanzar RecursoNoEncontradoException");
        } catch (RecursoNoEncontradoException e) {
            assertNotNull(e);
        }
    }

    @Test
    void guardarRechazaSucursalCerrada() {
        Sucursal sucursal = crearSucursal();
        sucursal.cerrar(MotivoCierreSucursal.CIERRE_TEMPORAL);

        when(usuarioRepository.findByCodigo("VIG00001"))
                .thenReturn(Optional.of(crearVigilante()));

        when(sucursalRepository.findByCodigo("SUC00001"))
                .thenReturn(Optional.of(sucursal));

        try {
            contratoService.guardar(
                    crearDTO(LocalDate.now().plusDays(5))
            );
            fail("Debía lanzar EstadoEntidadInvalidoException");
        } catch (EstadoEntidadInvalidoException e) {
            assertNotNull(e);
        }
    }

    @Test
    void guardarRechazaContratoDuplicado() {
        when(usuarioRepository.findByCodigo("VIG00001"))
                .thenReturn(Optional.of(crearVigilante()));

        when(sucursalRepository.findByCodigo("SUC00001"))
                .thenReturn(Optional.of(crearSucursal()));

        when(contratoRepository
                .existsByVigilante_IdAndFechaAndActivoTrue(
                        1L, LocalDate.now().plusDays(5)))
                .thenReturn(true);

        try {
            contratoService.guardar(
                    crearDTO(LocalDate.now().plusDays(5))
            );
            fail("Debía lanzar ContratoVigilanciaDuplicadoException");
        } catch (ContratoVigilanciaDuplicadoException e) {
            assertNotNull(e);
        }

        verify(contratoRepository, never())
                .save(any(ContratoVigilancia.class));
    }

    // ACTUALIZAR
    @Test
    void actualizarContratoCorrectamente() {
        ContratoVigilancia contrato = crearContrato(
                "CDV00001", LocalDate.now().plusDays(5), true
        );

        when(usuarioRepository.findByCodigo("VIG00001")).thenReturn(Optional.of(contrato.getVigilante()));

        when(contratoRepository.findByCodigo("CDV00001"))
                .thenReturn(Optional.of(contrato));

        when(contratoRepository
                .existsByVigilante_IdAndFechaAndActivoTrueAndIdNot(
                        1L, contrato.getFecha(), 1L))
                .thenReturn(false);

        when(contratoRepository.save(any(ContratoVigilancia.class)))
                .thenReturn(contrato);

        ContratoVigilanciaDTO dto = new ContratoVigilanciaDTO();
        dto.setConArma(false);

        ContratoVigilanciaDTO resultado
                = contratoService.actualizar("CDV00001", dto);

        assertFalse(resultado.getConArma());
        verify(contratoRepository).save(contrato);
    }

    @Test
    void actualizarRechazaContratoInactivo() {
        ContratoVigilancia contrato = crearContrato(
                "CDV00001", LocalDate.now().plusDays(5), false
        );

        when(contratoRepository.findByCodigo("CDV00001"))
                .thenReturn(Optional.of(contrato));

        try {
            contratoService.actualizar(
                    "CDV00001", new ContratoVigilanciaDTO()
            );
            fail("Debía lanzar ContratoVigilanciaCumplidoException");
        } catch (ContratoVigilanciaCumplidoException e) {
            assertNotNull(e);
        }
    }

    @Test
    void actualizarRechazaFechaPasada() {
        ContratoVigilancia contrato = crearContrato(
                "CDV00001", LocalDate.now().plusDays(5), true
        );

        when(contratoRepository.findByCodigo("CDV00001"))
                .thenReturn(Optional.of(contrato));

        ContratoVigilanciaDTO dto = new ContratoVigilanciaDTO();
        dto.setFecha(LocalDate.now().minusDays(1));

        try {
            contratoService.actualizar("CDV00001", dto);
            fail("Debía lanzar FechaInvalidaException");
        } catch (FechaInvalidaException e) {
            assertNotNull(e);
        }
    }

    @Test
    void actualizarRechazaContratoDuplicado() {
        ContratoVigilancia contrato = crearContrato(
                "CDV00001", LocalDate.now().plusDays(5), true
        );

        when(usuarioRepository.findByCodigo("VIG00001")).thenReturn(Optional.of(contrato.getVigilante()));

        when(contratoRepository.findByCodigo("CDV00001"))
                .thenReturn(Optional.of(contrato));

        when(contratoRepository
                .existsByVigilante_IdAndFechaAndActivoTrueAndIdNot(
                        1L, contrato.getFecha(), 1L))
                .thenReturn(true);

        try {
            contratoService.actualizar(
                    "CDV00001", new ContratoVigilanciaDTO()
            );
            fail("Debía lanzar ContratoVigilanciaDuplicadoException");
        } catch (ContratoVigilanciaDuplicadoException e) {
            assertNotNull(e);
        }
    }

    @Test
    void actualizarPermiteCambiarVigilante() {
        ContratoVigilancia contrato = crearContrato(
                "CDV00001", LocalDate.now().plusDays(5), true
        );

        Usuario nuevoUsuario = crearVigilante(2L, "VIG00002");

        when(usuarioRepository.findByCodigo("VIG00001")).thenReturn(Optional.of(contrato.getVigilante()));

        when(contratoRepository.findByCodigo("CDV00001"))
                .thenReturn(Optional.of(contrato));

        when(usuarioRepository.findByCodigo("VIG00002"))
                .thenReturn(Optional.of(nuevoUsuario));

        when(contratoRepository
                .existsByVigilante_IdAndFechaAndActivoTrueAndIdNot(
                        2L, contrato.getFecha(), 1L))
                .thenReturn(false);

        when(contratoRepository.save(any(ContratoVigilancia.class)))
                .thenReturn(contrato);

        ContratoVigilanciaDTO dto = new ContratoVigilanciaDTO();
        dto.setVigilanteCodigo("VIG00002");

        contratoService.actualizar("CDV00001", dto);

        assertEquals("VIG00002", contrato.getVigilante().getCodigo());
    }

    @Test
    void actualizarPermiteCambiarSucursal() {
        ContratoVigilancia contrato = crearContrato(
                "CDV00001", LocalDate.now().plusDays(5), true
        );

        Sucursal nuevaSucursal = crearSucursal(2L, "SUC00002");

        when(usuarioRepository.findByCodigo("VIG00001")).thenReturn(Optional.of(contrato.getVigilante()));

        when(contratoRepository.findByCodigo("CDV00001"))
                .thenReturn(Optional.of(contrato));

        when(contratoRepository
                .existsByVigilante_IdAndFechaAndActivoTrueAndIdNot(
                        1L, contrato.getFecha(), 1L))
                .thenReturn(false);

        when(sucursalRepository.findByCodigo("SUC00002"))
                .thenReturn(Optional.of(nuevaSucursal));

        when(contratoRepository.save(any(ContratoVigilancia.class)))
                .thenReturn(contrato);

        ContratoVigilanciaDTO dto = new ContratoVigilanciaDTO();
        dto.setSucursalCodigo("SUC00002");

        contratoService.actualizar("CDV00001", dto);

        assertEquals("SUC00002", contrato.getSucursal().getCodigo());
    }

    // ELIMINAR
    @Test
    void eliminarContratoCorrectamente() {
        ContratoVigilancia contrato = crearContrato(
                "CDV00001", LocalDate.now().plusDays(5), true
        );

        when(contratoRepository.findByCodigo("CDV00001"))
                .thenReturn(Optional.of(contrato));

        ContratoVigilanciaDTO baja = new ContratoVigilanciaDTO();
        baja.setMotivoBaja(MotivoBajaContrato.CIERRE_SUCURSAL);
        contratoService.eliminar("CDV00001", baja);

        assertFalse(contrato.getActivo());
        assertEquals(
                MotivoBajaContrato.CIERRE_SUCURSAL,
                contrato.getMotivoBaja()
        );

        verify(contratoRepository).save(contrato);
    }

    @Test
    void eliminarRechazaContratoInactivo() {
        ContratoVigilancia contrato = crearContrato(
                "CDV00001", LocalDate.now().plusDays(5), false
        );

        when(contratoRepository.findByCodigo("CDV00001"))
                .thenReturn(Optional.of(contrato));

        try {
            ContratoVigilanciaDTO baja = new ContratoVigilanciaDTO();
            baja.setMotivoBaja(MotivoBajaContrato.CIERRE_SUCURSAL);
            contratoService.eliminar("CDV00001", baja);
            fail("Debía lanzar ContratoVigilanciaCumplidoException");
        } catch (ContratoVigilanciaCumplidoException e) {
            assertNotNull(e);
        }
    }

    @Test
    void eliminarRechazaContratoVencido() {
        ContratoVigilancia contrato = crearContrato(
                "CDV00001", LocalDate.now().minusDays(1), true
        );

        when(contratoRepository.findByCodigo("CDV00001"))
                .thenReturn(Optional.of(contrato));

        try {
            ContratoVigilanciaDTO baja = new ContratoVigilanciaDTO();
            baja.setMotivoBaja(MotivoBajaContrato.CIERRE_SUCURSAL);
            contratoService.eliminar("CDV00001", baja);
            fail("Debía lanzar ContratoVigilanciaCumplidoException");
        } catch (ContratoVigilanciaCumplidoException e) {
            assertNotNull(e);
        }
    }

    // LISTAR POR VIGILANTE
    @Test
    void listarContratosPorVigilante() {
        Usuario vigilante = crearVigilante();

        List<ContratoVigilancia> contratos = new ArrayList<>();
        contratos.add(crearContrato(
                "CDV00001", LocalDate.now().plusDays(5), true
        ));

        when(usuarioRepository.findByCodigo("VIG00001"))
                .thenReturn(Optional.of(vigilante));

        when(contratoRepository.findByVigilante_Id(1L))
                .thenReturn(contratos);

        List<ContratoVigilanciaDTO> resultado
                = contratoService.listarPorVigilante("VIG00001");

        assertEquals(1, resultado.size());
        assertEquals("CDV00001", resultado.get(0).getCodigo());
    }

    @Test
    void listarContratosRechazaVigilanteInexistente() {
        when(usuarioRepository.findByCodigo("VIG00001"))
                .thenReturn(Optional.empty());

        try {
            contratoService.listarPorVigilante("VIG00001");
            fail("Debía lanzar RecursoNoEncontradoException");
        } catch (RecursoNoEncontradoException e) {
            assertNotNull(e);
        }
    }

    // LISTAR POR SUCURSAL
    @Test
    void listarContratosPorSucursal() {
        Sucursal sucursal = crearSucursal();

        List<ContratoVigilancia> contratos = new ArrayList<>();
        contratos.add(crearContrato(
                "CDV00001", LocalDate.now().plusDays(5), true
        ));

        when(sucursalRepository.findByCodigo("SUC00001"))
                .thenReturn(Optional.of(sucursal));

        when(contratoRepository.findBySucursal_Id(1L))
                .thenReturn(contratos);

        List<ContratoVigilanciaDTO> resultado
                = contratoService.listarPorSucursal("SUC00001");

        assertEquals(1, resultado.size());
        assertEquals("CDV00001", resultado.get(0).getCodigo());
    }

    @Test
    void listarContratosRechazaSucursalInexistente() {
        when(sucursalRepository.findByCodigo("SUC00001"))
                .thenReturn(Optional.empty());

        try {
            contratoService.listarPorSucursal("SUC00001");
            fail("Debía lanzar RecursoNoEncontradoException");
        } catch (RecursoNoEncontradoException e) {
            assertNotNull(e);
        }
    }
}
