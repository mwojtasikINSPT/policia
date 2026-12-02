package prog2.policia_backend.services;

import prog2.policia_backend.exceptions.ConflictoNegocioException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.springframework.test.util.ReflectionTestUtils;

import prog2.policia_backend.DTOs.SucursalDTO;
import prog2.policia_backend.enums.MotivoBajaContrato;
import prog2.policia_backend.enums.MotivoBajaEntidadBancaria;
import prog2.policia_backend.enums.MotivoCierreSucursal;
import prog2.policia_backend.exceptions.*;
import prog2.policia_backend.models.*;
import prog2.policia_backend.repositories.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SucursalServiceTest {

    private SucursalRepository sucursalRepository;
    private EntidadBancariaRepository entidadBancariaRepository;
    private ContratoVigilanciaRepository contratoRepository;
    private SucursalService sucursalService;

    @BeforeEach
    void setUp() {
        sucursalRepository = mock(SucursalRepository.class);
        entidadBancariaRepository = mock(EntidadBancariaRepository.class);
        contratoRepository = mock(ContratoVigilanciaRepository.class);

        sucursalService = new SucursalService(
                sucursalRepository,
                entidadBancariaRepository,
                contratoRepository
        );
    }

    private EntidadBancaria crearEntidad() {
        EntidadBancaria entidad = new EntidadBancaria("Banco Nacional", "Buenos Aires");
        ReflectionTestUtils.setField(entidad, "id", 1L);
        entidad.asignarCodigo("ENB00001");
        return entidad;
    }

    private Sucursal crearSucursal() {
        Sucursal sucursal = new Sucursal("Av. Siempre Viva 123", 10, crearEntidad());
        ReflectionTestUtils.setField(sucursal, "id", 1L);
        sucursal.asignarCodigo("SUC00001");
        return sucursal;
    }

    private SucursalDTO crearDTO() {
        SucursalDTO dto = new SucursalDTO();
        dto.setDomicilio("Av. Siempre Viva 123");
        dto.setCantEmpleados(10);
        dto.setEntidadBancariaCodigo("ENB00001");
        return dto;
    }

    private ContratoVigilancia crearContrato(Sucursal sucursal) {
        Rol rol = new Rol("VIGILANTE", "VIG", null,
                prog2.policia_backend.enums.Habilitacion.VIGILANCIA);
        Usuario vigilante = new Usuario("Juan Perez", LocalDate.now().minusYears(30), rol);
        ContratoVigilancia contrato = new ContratoVigilancia(
                LocalDate.now().plusDays(10), true, vigilante, sucursal);
        ReflectionTestUtils.setField(contrato, "id", 1L);
        contrato.asignarCodigo("CDV00001");
        return contrato;
    }

    private void configurarEntidadActiva() {
        when(entidadBancariaRepository.findByCodigo("ENB00001"))
                .thenReturn(Optional.of(crearEntidad()));
    }

    // LISTAR
    @Test
    void listarTodasLasSucursales() {
        List<Sucursal> sucursales = new ArrayList<>();
        sucursales.add(crearSucursal());

        when(sucursalRepository.findAll()).thenReturn(sucursales);

        List<SucursalDTO> resultado = sucursalService.listar(null);

        assertEquals(1, resultado.size());
        assertEquals("SUC00001", resultado.get(0).getCodigo());
        assertEquals("ENB00001", resultado.get(0).getEntidadBancariaCodigo());
    }

    @Test
    void listarSucursalesActivas() {
        List<Sucursal> sucursales = new ArrayList<>();
        sucursales.add(crearSucursal());

        when(sucursalRepository.findAll()).thenReturn(sucursales);

        List<SucursalDTO> resultado = sucursalService.listar(true);

        assertEquals(1, resultado.size());
        assertTrue(resultado.get(0).getActivo());
    }

    @Test
    void listarSucursalesInactivas() {
        Sucursal inactiva = crearSucursal();
        inactiva.cerrar(MotivoCierreSucursal.CIERRE_TEMPORAL);
        List<Sucursal> sucursales = new ArrayList<>();
        sucursales.add(inactiva);
        when(sucursalRepository.findAll()).thenReturn(sucursales);

        List<SucursalDTO> resultado = sucursalService.listar(false);

        assertEquals(1, resultado.size());
        assertFalse(resultado.get(0).getActivo());
    }

    // BUSCAR
    @Test
    void buscarPorCodigoCorrectamente() {
        when(sucursalRepository.findByCodigo("SUC00001"))
                .thenReturn(Optional.of(crearSucursal()));

        SucursalDTO resultado
                = sucursalService.buscarPorCodigo("SUC00001");

        assertEquals("SUC00001", resultado.getCodigo());
        assertEquals("Av. Siempre Viva 123", resultado.getDomicilio());
        assertEquals(10, resultado.getCantEmpleados());
    }

    @Test
    void buscarPorCodigoInexistente() {
        when(sucursalRepository.findByCodigo("SUC00001"))
                .thenReturn(Optional.empty());

        assertThrows(
                RecursoNoEncontradoException.class,
                new Executable() {
                    @Override
                    public void execute() throws Throwable {
                        sucursalService.buscarPorCodigo("SUC00001");
                    }
                }
        );
    }

    // LISTAR POR ENTIDAD BANCARIA
    @Test
    void listarPorEntidadBancariaCorrectamente() {
        List<Sucursal> sucursales = new ArrayList<>();
        sucursales.add(crearSucursal());

        when(entidadBancariaRepository.findByCodigo("ENB00001"))
                .thenReturn(Optional.of(crearEntidad()));

        when(sucursalRepository.findByEntidadBancaria_Id(1L))
                .thenReturn(sucursales);

        List<SucursalDTO> resultado
                = sucursalService.listarPorEntidadBancaria("ENB00001");

        assertEquals(1, resultado.size());
        assertEquals("SUC00001", resultado.get(0).getCodigo());
    }

    @Test
    void listarPorEntidadBancariaInexistente() {
        when(entidadBancariaRepository.findByCodigo("ENB00001"))
                .thenReturn(Optional.empty());

        assertThrows(
                RecursoNoEncontradoException.class,
                new Executable() {
                    @Override
                    public void execute() throws Throwable {
                        sucursalService.listarPorEntidadBancaria("ENB00001");
                    }
                }
        );
    }

    // GUARDAR
    @Test
    void guardarSucursalCorrectamente() {
        configurarEntidadActiva();

        when(sucursalRepository.save(any(Sucursal.class)))
                .thenAnswer(new org.mockito.stubbing.Answer<Sucursal>() {
                    @Override
                    public Sucursal answer(
                            org.mockito.invocation.InvocationOnMock invocation) {

                        Sucursal sucursal = invocation.getArgument(0);

                        if (sucursal.getId() == null) {
                            ReflectionTestUtils.setField(sucursal, "id", 1L);
                        }

                        return sucursal;
                    }
                });

        SucursalDTO resultado = sucursalService.guardar(crearDTO());

        assertNotNull(resultado);
        assertNotNull(resultado.getCodigo());
        assertTrue(resultado.getActivo());
        assertEquals("ENB00001", resultado.getEntidadBancariaCodigo());

        verify(sucursalRepository, times(2))
                .save(any(Sucursal.class));
    }

    @Test
    void guardarSucursalConEntidadInexistente() {
        when(entidadBancariaRepository.findByCodigo("ENB00001"))
                .thenReturn(Optional.empty());

        assertThrows(
                RecursoNoEncontradoException.class,
                new Executable() {
                    @Override
                    public void execute() throws Throwable {
                        sucursalService.guardar(crearDTO());
                    }
                }
        );

        verify(sucursalRepository, never()).save(any(Sucursal.class));
    }

    @Test
    void guardarSucursalConEntidadInactiva() {
        EntidadBancaria entidad = crearEntidad();
        entidad.darDeBaja(MotivoBajaEntidadBancaria.QUIEBRA);

        when(entidadBancariaRepository.findByCodigo("ENB00001"))
                .thenReturn(Optional.of(entidad));

        assertThrows(
                ConflictoNegocioException.class,
                new Executable() {
                    @Override
                    public void execute() throws Throwable {
                        sucursalService.guardar(crearDTO());
                    }
                }
        );
    }

    // ACTUALIZAR
    @Test
    void actualizarSucursalCorrectamente() {
        Sucursal sucursal = crearSucursal();

        when(sucursalRepository.findByCodigo("SUC00001"))
                .thenReturn(Optional.of(sucursal));

        when(sucursalRepository.save(any(Sucursal.class)))
                .thenReturn(sucursal);

        SucursalDTO dto = new SucursalDTO();
        dto.setDomicilio("Nueva Direccion 456");
        dto.setCantEmpleados(20);

        SucursalDTO resultado
                = sucursalService.actualizar("SUC00001", dto);

        assertEquals(20, resultado.getCantEmpleados());
        assertEquals("Nueva Direccion 456", resultado.getDomicilio());
        verify(sucursalRepository).save(sucursal);
    }

    @Test
    void actualizarSucursalInexistente() {
        when(sucursalRepository.findByCodigo("SUC00001"))
                .thenReturn(Optional.empty());

        assertThrows(
                RecursoNoEncontradoException.class,
                new Executable() {
                    @Override
                    public void execute() throws Throwable {
                        sucursalService.actualizar("SUC00001", new SucursalDTO());
                    }
                }
        );
    }

    @Test
    void actualizarSucursalCerrada() {
        Sucursal sucursal = crearSucursal();
        sucursal.cerrar(MotivoCierreSucursal.CIERRE_TEMPORAL);

        when(sucursalRepository.findByCodigo("SUC00001"))
                .thenReturn(Optional.of(sucursal));

        assertThrows(
                ConflictoNegocioException.class,
                new Executable() {
                    @Override
                    public void execute() throws Throwable {
                        sucursalService.actualizar("SUC00001", new SucursalDTO());
                    }
                }
        );

        verify(sucursalRepository, never()).save(any(Sucursal.class));
    }

    @Test
    void actualizarConEntidadInactiva() {
        Sucursal sucursal = crearSucursal();
        EntidadBancaria entidad = crearEntidad();
        entidad.darDeBaja(MotivoBajaEntidadBancaria.QUIEBRA);

        when(sucursalRepository.findByCodigo("SUC00001"))
                .thenReturn(Optional.of(sucursal));

        when(entidadBancariaRepository.findByCodigo("ENB00001"))
                .thenReturn(Optional.of(entidad));

        SucursalDTO dto = new SucursalDTO();
        dto.setEntidadBancariaCodigo("ENB00001");

        assertThrows(
                ConflictoNegocioException.class,
                new Executable() {
                    @Override
                    public void execute() throws Throwable {
                        sucursalService.actualizar("SUC00001", dto);
                    }
                }
        );
    }

    // ELIMINAR
    @Test
    void eliminarSucursalCorrectamente() {
        Sucursal sucursal = crearSucursal();

        ContratoVigilancia contrato = crearContrato(sucursal);

        List<ContratoVigilancia> contratos = new ArrayList<>();
        contratos.add(contrato);

        when(sucursalRepository.findByCodigo("SUC00001"))
                .thenReturn(Optional.of(sucursal));

        when(contratoRepository
                .findBySucursal_IdAndFechaGreaterThanEqualAndActivoTrue(
                        1L, LocalDate.now()))
                .thenReturn(contratos);

        SucursalDTO dto = new SucursalDTO();
        dto.setMotivoCierre(MotivoCierreSucursal.CIERRE_TEMPORAL);

        sucursalService.eliminar("SUC00001", dto);

        assertFalse(sucursal.isActivo());
        assertEquals(
                MotivoCierreSucursal.CIERRE_TEMPORAL,
                sucursal.getMotivoCierre()
        );

        assertFalse(contrato.getActivo());
        assertEquals(
                MotivoBajaContrato.CIERRE_SUCURSAL,
                contrato.getMotivoBaja()
        );

        verify(contratoRepository).saveAll(contratos);
        verify(sucursalRepository).save(sucursal);
    }

    @Test
    void eliminarSucursalSinMotivoDeCierre() {
        Sucursal sucursal = crearSucursal();

        when(sucursalRepository.findByCodigo("SUC00001"))
                .thenReturn(Optional.of(sucursal));

        assertThrows(
                ConflictoNegocioException.class,
                new Executable() {
                    @Override
                    public void execute() throws Throwable {
                        sucursalService.eliminar("SUC00001", new SucursalDTO());
                    }
                }
        );

        verify(contratoRepository, never()).saveAll(any());
        verify(sucursalRepository, never()).save(any(Sucursal.class));
    }

    @Test
    void eliminarSucursalYaCerrada() {
        Sucursal sucursal = crearSucursal();
        sucursal.cerrar(MotivoCierreSucursal.CIERRE_TEMPORAL);

        when(sucursalRepository.findByCodigo("SUC00001"))
                .thenReturn(Optional.of(sucursal));

        SucursalDTO dto = new SucursalDTO();
        dto.setMotivoCierre(MotivoCierreSucursal.MUDANZA);

        assertThrows(
                ConflictoNegocioException.class,
                new Executable() {
                    @Override
                    public void execute() throws Throwable {
                        sucursalService.eliminar("SUC00001", dto);
                    }
                }
        );
    }

    @Test
    void eliminarSucursalInexistente() {
        when(sucursalRepository.findByCodigo("SUC00001"))
                .thenReturn(Optional.empty());

        assertThrows(
                RecursoNoEncontradoException.class,
                new Executable() {
                    @Override
                    public void execute() throws Throwable {
                        sucursalService.eliminar("SUC00001", new SucursalDTO());
                    }
                }
        );
    }

    // REACTIVAR
    @Test
    void reactivarSucursalCorrectamente() {
        Sucursal sucursal = crearSucursal();
        sucursal.cerrar(MotivoCierreSucursal.CIERRE_TEMPORAL);

        when(sucursalRepository.findByCodigo("SUC00001"))
                .thenReturn(Optional.of(sucursal));

        when(sucursalRepository.save(any(Sucursal.class)))
                .thenReturn(sucursal);

        SucursalDTO resultado
                = sucursalService.reactivar("SUC00001");

        assertTrue(resultado.getActivo());
        assertNull(resultado.getMotivoCierre());
        verify(sucursalRepository).save(sucursal);
    }

    @Test
    void reactivarSucursalYaActiva() {
        when(sucursalRepository.findByCodigo("SUC00001"))
                .thenReturn(Optional.of(crearSucursal()));

        assertThrows(
                ConflictoNegocioException.class,
                new Executable() {
                    @Override
                    public void execute() throws Throwable {
                        sucursalService.reactivar("SUC00001");
                    }
                }
        );
    }

    @Test
    void reactivarSucursalConCierreDefinitivo() {
        Sucursal sucursal = crearSucursal();
        sucursal.cerrar(MotivoCierreSucursal.CIERRE_DEFINITIVO);

        when(sucursalRepository.findByCodigo("SUC00001"))
                .thenReturn(Optional.of(sucursal));

        assertThrows(
                ConflictoNegocioException.class,
                new Executable() {
                    @Override
                    public void execute() throws Throwable {
                        sucursalService.reactivar("SUC00001");
                    }
                }
        );

        verify(sucursalRepository, never()).save(any(Sucursal.class));
    }

    @Test
    void reactivarSucursalInexistente() {
        when(sucursalRepository.findByCodigo("SUC00001"))
                .thenReturn(Optional.empty());

        assertThrows(
                RecursoNoEncontradoException.class,
                new Executable() {
                    @Override
                    public void execute() throws Throwable {
                        sucursalService.reactivar("SUC00001");
                    }
                }
        );
    }
}
