package prog2.policia_backend.repositories;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.context.TestPropertySource;

import jakarta.persistence.EntityManager;
import prog2.policia_backend.enums.MotivoBajaContrato;
import prog2.policia_backend.models.ContratoVigilancia;
import prog2.policia_backend.models.EntidadBancaria;
import prog2.policia_backend.models.Rol;
import prog2.policia_backend.models.Sucursal;
import prog2.policia_backend.models.Usuario;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:contratotest;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
class ContratoVigilanciaRepositoryTest {

    @Autowired
    private ContratoVigilanciaRepository contratoRepository;

    @Autowired
    private UsuarioRepository vigilanteRepository;

    @Autowired
    private RolRepository rolRepository;

    @Autowired
    private EntidadBancariaRepository entidadBancariaRepository;

    @Autowired
    private SucursalRepository sucursalRepository;

    @Autowired
    private EntityManager entityManager;

    private Usuario vigilante;
    private Sucursal sucursal;
    private ContratoVigilancia contrato;

    @BeforeEach
    void setUp() {
        Rol rol = new Rol("Vigilante", "VIG", "Personal de vigilancia", java.util.Set.of());
        rol.asignarCodigo("ROL00001");
        rol = rolRepository.saveAndFlush(rol);

        vigilante = new Usuario(
                "Juan Perez", LocalDate.now().minusYears(30), rol);
        vigilante.cambiarPassword("password123");
        vigilante.asignarCodigo("VIG00001");
        vigilante = vigilanteRepository.saveAndFlush(vigilante);

        EntidadBancaria entidad = new EntidadBancaria("Banco Central", "Buenos Aires");
        entidad.asignarCodigo("BAN00001");
        entidad = entidadBancariaRepository.saveAndFlush(entidad);

        sucursal = new Sucursal("Calle Principal 123", 20, entidad);
        sucursal.asignarCodigo("SUC00001");
        sucursal = sucursalRepository.saveAndFlush(sucursal);

        contrato = crearContrato(
                "CON00001",
                LocalDate.of(2026, 11, 15),
                true
        );
    }

    private ContratoVigilancia crearContrato(
            String codigo, LocalDate fecha, boolean activo) {

        LocalDate fechaValida = fecha.isBefore(LocalDate.now()) ? LocalDate.now() : fecha;
        ContratoVigilancia nuevo = new ContratoVigilancia(fechaValida, true, vigilante, sucursal);
        if (fecha.isBefore(LocalDate.now())) {
            ReflectionTestUtils.setField(nuevo, "fecha", fecha);
        }
        nuevo.asignarCodigo(codigo);
        if (!activo) {
            if (fecha.isBefore(LocalDate.now())) {
                ReflectionTestUtils.setField(nuevo, "activo", false);
            } else {
                nuevo.darDeBaja(MotivoBajaContrato.CANCELACION);
            }
        }

        return contratoRepository.saveAndFlush(nuevo);
    }

    @Test
    void guardarContratoCorrectamente() {
        assertNotNull(contrato.getId());
        assertEquals("CON00001", contrato.getCodigo());
        assertTrue(contrato.getActivo());
    }

    @Test
    void buscarPorIdCorrectamente() {
        Optional<ContratoVigilancia> resultado
                = contratoRepository.findById(contrato.getId());

        assertTrue(resultado.isPresent());
        assertEquals("CON00001", resultado.get().getCodigo());
    }

    @Test
    void buscarPorIdInexistente() {
        assertTrue(contratoRepository.findById(99999L).isEmpty());
    }

    @Test
    void buscarPorCodigoCorrectamente() {
        Optional<ContratoVigilancia> resultado
                = contratoRepository.findByCodigo("CON00001");

        assertTrue(resultado.isPresent());
        assertEquals(contrato.getId(), resultado.get().getId());
    }

    @Test
    void buscarPorCodigoInexistente() {
        assertTrue(contratoRepository.findByCodigo("CON99999").isEmpty());
    }

    @Test
    void verificarContratoActivoEnMismaFecha() {
        boolean existe
                = contratoRepository.existsByVigilante_IdAndFechaAndActivoTrue(
                        vigilante.getId(),
                        contrato.getFecha()
                );

        assertTrue(existe);
    }

    @Test
    void verificarContratoEnFechaDiferente() {
        boolean existe
                = contratoRepository.existsByVigilante_IdAndFechaAndActivoTrue(
                        vigilante.getId(),
                        LocalDate.of(2026, 12, 20)
                );

        assertFalse(existe);
    }

    @Test
    void verificarContratoExcluyendoSuPropioId() {
        boolean existe
                = contratoRepository.existsByVigilante_IdAndFechaAndActivoTrueAndIdNot(
                        vigilante.getId(),
                        contrato.getFecha(),
                        contrato.getId()
                );

        assertFalse(existe);
    }

    @Test
    void verificarContratoExcluyendoOtroId() {
        boolean existe
                = contratoRepository.existsByVigilante_IdAndFechaAndActivoTrueAndIdNot(
                        vigilante.getId(),
                        contrato.getFecha(),
                        99999L
                );

        assertTrue(existe);
    }

    @Test
    void verificarContratoActivoFuturo() {
        boolean existe
                = contratoRepository.existsByVigilante_IdAndFechaGreaterThanEqualAndActivoTrue(
                        vigilante.getId(),
                        LocalDate.of(2026, 11, 1)
                );

        assertTrue(existe);
    }

    @Test
    void verificarContratoSinFechasFuturas() {
        boolean existe
                = contratoRepository.existsByVigilante_IdAndFechaGreaterThanEqualAndActivoTrue(
                        vigilante.getId(),
                        LocalDate.of(2027, 1, 1)
                );

        assertFalse(existe);
    }

    @Test
    void listarContratosPorVigilante() {
        List<ContratoVigilancia> resultado
                = contratoRepository.findByVigilante_Id(vigilante.getId());

        assertEquals(1, resultado.size());
        assertEquals("CON00001", resultado.get(0).getCodigo());
    }

    @Test
    void listarContratosPorSucursal() {
        List<ContratoVigilancia> resultado
                = contratoRepository.findBySucursal_Id(sucursal.getId());

        assertEquals(1, resultado.size());
    }

    @Test
    void listarContratosFuturosActivosPorSucursal() {
        List<ContratoVigilancia> resultado
                = contratoRepository.findBySucursal_IdAndFechaAfterAndActivoTrue(
                        sucursal.getId(),
                        LocalDate.of(2026, 11, 1)
                );

        assertEquals(1, resultado.size());
    }

    @Test
    void noListarContratosVencidosPorSucursal() {
        List<ContratoVigilancia> resultado
                = contratoRepository.findBySucursal_IdAndFechaAfterAndActivoTrue(
                        sucursal.getId(),
                        LocalDate.of(2026, 12, 1)
                );

        assertTrue(resultado.isEmpty());
    }

    @Test
    void actualizarContratoCorrectamente() {
        contrato.actualizarConArma(false);
        contratoRepository.saveAndFlush(contrato);

        ContratoVigilancia resultado
                = contratoRepository.findById(contrato.getId()).get();

        assertFalse(resultado.getConArma());
    }

    @Test
    void desactivarContratoCorrectamente() {
        contrato.cambiarFecha(LocalDate.now().plusDays(1));
        contrato.darDeBaja(MotivoBajaContrato.CANCELACION);
        contratoRepository.saveAndFlush(contrato);

        ContratoVigilancia resultado = contratoRepository.findById(contrato.getId()).get();
        assertFalse(resultado.getActivo());
    }

    @Test
    void desactivarContratosVencidos() {
        ReflectionTestUtils.setField(contrato, "fecha", LocalDate.of(2026, 10, 1));
        contratoRepository.saveAndFlush(contrato);

        int modificados
                = contratoRepository.desactivarContratosVencidos(
                        LocalDate.of(2026, 10, 31)
                );

        entityManager.clear();

        ContratoVigilancia resultado
                = contratoRepository.findByCodigo("CON00001").get();

        assertEquals(1, modificados);
        assertFalse(resultado.getActivo());
    }

    @Test
    void noDesactivarContratosFuturos() {
        int modificados
                = contratoRepository.desactivarContratosVencidos(
                        LocalDate.of(2026, 10, 31)
                );

        entityManager.clear();

        ContratoVigilancia resultado
                = contratoRepository.findByCodigo("CON00001").get();

        assertEquals(0, modificados);
        assertTrue(resultado.getActivo());
    }

    @Test
    void noDesactivarContratosDelDiaActual() {
        ReflectionTestUtils.setField(contrato, "fecha", LocalDate.of(2026, 10, 31));
        contratoRepository.saveAndFlush(contrato);

        int modificados
                = contratoRepository.desactivarContratosVencidos(
                        LocalDate.of(2026, 10, 31)
                );

        entityManager.clear();

        ContratoVigilancia resultado
                = contratoRepository.findByCodigo("CON00001").get();

        assertEquals(0, modificados);
        assertTrue(resultado.getActivo());
    }

    @Test
    void noContarContratosInactivosComoDisponibles() {
        contrato.cambiarFecha(LocalDate.now().plusDays(1));
        contrato.darDeBaja(MotivoBajaContrato.CANCELACION);
        contratoRepository.saveAndFlush(contrato);

        boolean existe
                = contratoRepository.existsByVigilante_IdAndFechaAndActivoTrue(
                        vigilante.getId(),
                        contrato.getFecha()
                );

        assertFalse(existe);
    }

}
