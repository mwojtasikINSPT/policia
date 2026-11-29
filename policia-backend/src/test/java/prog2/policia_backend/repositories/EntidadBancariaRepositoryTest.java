package prog2.policia_backend.repositories;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.TestPropertySource;

import prog2.policia_backend.enums.MotivoBajaEntidadBancaria;
import prog2.policia_backend.models.EntidadBancaria;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:entidadbancariatest;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
class EntidadBancariaRepositoryTest {

    @Autowired
    private EntidadBancariaRepository entidadBancariaRepository;

    private EntidadBancaria entidad;

    @BeforeEach
    void setUp() {
        entidad = new EntidadBancaria("Banco Nacional", "Buenos Aires");
        entidad.asignarCodigo("EB00001");

        entidad = entidadBancariaRepository.saveAndFlush(entidad);
    }

    @Test
    void guardarEntidadCorrectamente() {
        assertNotNull(entidad.getId());
        assertEquals("EB00001", entidad.getCodigo());
        assertEquals("Banco Nacional", entidad.getNombre());
        assertTrue(entidad.isActivo());
    }

    @Test
    void buscarPorIdCorrectamente() {
        Optional<EntidadBancaria> resultado
                = entidadBancariaRepository.findById(entidad.getId());

        assertTrue(resultado.isPresent());
        assertEquals("Banco Nacional", resultado.get().getNombre());
    }

    @Test
    void buscarPorIdInexistente() {
        Optional<EntidadBancaria> resultado
                = entidadBancariaRepository.findById(99999L);

        assertTrue(resultado.isEmpty());
    }

    @Test
    void buscarPorCodigoCorrectamente() {
        Optional<EntidadBancaria> resultado
                = entidadBancariaRepository.findByCodigo("EB00001");

        assertTrue(resultado.isPresent());
        assertEquals("Banco Nacional", resultado.get().getNombre());
    }

    @Test
    void buscarPorCodigoInexistente() {
        Optional<EntidadBancaria> resultado
                = entidadBancariaRepository.findByCodigo("EB99999");

        assertTrue(resultado.isEmpty());
    }

    @Test
    void listarEntidadesActivas() {
        List<EntidadBancaria> resultado
                = entidadBancariaRepository.findByActivo(true);

        assertEquals(1, resultado.size());
        assertEquals("EB00001", resultado.get(0).getCodigo());
    }

    @Test
    void listarEntidadesInactivas() {
        List<EntidadBancaria> resultado
                = entidadBancariaRepository.findByActivo(false);

        assertTrue(resultado.isEmpty());
    }

    @Test
    void actualizarNombreCorrectamente() {
        entidad.cambiarNombre("Banco Federal");
        entidadBancariaRepository.saveAndFlush(entidad);

        EntidadBancaria resultado
                = entidadBancariaRepository.findById(entidad.getId()).get();

        assertEquals("Banco Federal", resultado.getNombre());
    }

    @Test
    void actualizarDomicilioCorrectamente() {
        entidad.cambiarDomicilioCentral("Cordoba");
        entidadBancariaRepository.saveAndFlush(entidad);

        EntidadBancaria resultado
                = entidadBancariaRepository.findById(entidad.getId()).get();

        assertEquals("Cordoba", resultado.getDomicilioCentral());
    }

    @Test
    void desactivarEntidadCorrectamente() {
        entidad.darDeBaja(MotivoBajaEntidadBancaria.QUIEBRA);
        entidadBancariaRepository.saveAndFlush(entidad);

        List<EntidadBancaria> resultado
                = entidadBancariaRepository.findByActivo(false);

        assertEquals(1, resultado.size());
        assertFalse(resultado.get(0).isActivo());
    }

    @Test
    void reactivarEntidadCorrectamente() {
        entidad.darDeBaja(MotivoBajaEntidadBancaria.QUIEBRA);
        entidadBancariaRepository.saveAndFlush(entidad);

        entidad.reactivar();
        entidadBancariaRepository.saveAndFlush(entidad);

        EntidadBancaria resultado
                = entidadBancariaRepository.findById(entidad.getId()).get();

        assertTrue(resultado.isActivo());
        assertEquals(1, entidadBancariaRepository.findByActivo(true).size());
    }

    @Test
    void eliminarEntidadCorrectamente() {
        Long id = entidad.getId();

        entidadBancariaRepository.delete(entidad);
        entidadBancariaRepository.flush();

        assertFalse(entidadBancariaRepository.findById(id).isPresent());
    }

    @Test
    void buscarPorEstadoActivo() {
        List<EntidadBancaria> resultado = entidadBancariaRepository.findByActivo(true);

        assertEquals(1, resultado.size());
    }

    @Test
    void buscarPorEstadoInactivo() {
        List<EntidadBancaria> resultado = entidadBancariaRepository.findByActivo(false);

        assertTrue(resultado.isEmpty());
    }

    @Test
    void existeEntidadConNombreIgnorandoMayusculas() {
        boolean existe = entidadBancariaRepository.existsByNombreIgnoreCase("banco nacional");

        assertTrue(existe);
    }

    @Test
    void noExisteEntidadConNombreDiferente() {
        boolean existe = entidadBancariaRepository.existsByNombreIgnoreCase("Banco Provincial");

        assertFalse(existe);
    }

    @Test
    void detectarNombreDuplicadoExcluyendoEntidadActual() {
        EntidadBancaria otra = new EntidadBancaria("Banco Provincial", "Cordoba");
        otra.asignarCodigo("EB00002");

        otra = entidadBancariaRepository.saveAndFlush(otra);

        boolean existe = entidadBancariaRepository.existsByNombreIgnoreCaseAndIdNot("Banco Nacional", otra.getId());

        assertTrue(existe);
    }

    @Test
    void permitirConservarNombrePropio() {
        boolean existe = entidadBancariaRepository.existsByNombreIgnoreCaseAndIdNot("Banco Nacional", entidad.getId());

        assertFalse(existe);
    }
}
