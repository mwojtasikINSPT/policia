package prog2.policia_backend.integration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import prog2.policia_backend.models.EntidadBancaria;
import prog2.policia_backend.models.Sucursal;
import prog2.policia_backend.enums.MotivoBajaEntidadBancaria;
import prog2.policia_backend.enums.MotivoCierreSucursal;
import prog2.policia_backend.models.ContratoVigilancia;
import prog2.policia_backend.models.Rol;
import prog2.policia_backend.models.Usuario;
import prog2.policia_backend.repositories.ContratoVigilanciaRepository;
import prog2.policia_backend.repositories.RolRepository;
import prog2.policia_backend.repositories.UsuarioRepository;
import java.time.LocalDate;
import prog2.policia_backend.repositories.EntidadBancariaRepository;
import prog2.policia_backend.repositories.SucursalRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@org.springframework.context.annotation.Import(prog2.policia_backend.ConfiguracionMockMvc.class)
@AutoConfigureMockMvc
@Transactional
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:sucursalintegrationtest;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
class SucursalIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SucursalRepository sucursalRepository;

    @Autowired
    private EntidadBancariaRepository entidadRepository;

    @Autowired
    private ContratoVigilanciaRepository contratoRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private RolRepository rolRepository;

    private Sucursal sucursal;
    private EntidadBancaria entidad;

    @BeforeEach
    void setUp() {
        entidad = new EntidadBancaria("Banco Nacional", "Buenos Aires");
        entidad.asignarCodigo("EB00001");
        entidad = entidadRepository.saveAndFlush(entidad);

        sucursal = new Sucursal("Avenida Corrientes 1234", 20, entidad);
        sucursal.asignarCodigo("SUC00001");
        sucursal = sucursalRepository.saveAndFlush(sucursal);
    }

    @Test
    @WithMockUser(authorities = "LECTURA_SUCURSAL")
    void listarSucursalesCorrectamente() throws Exception {
        mockMvc.perform(get("/api/sucursales"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigo").value("SUC00001"))
                .andExpect(jsonPath("$[0].cantEmpleados").value(20));
    }

    @Test
    @WithMockUser(authorities = "LECTURA_SUCURSAL")
    void buscarSucursalPorCodigo() throws Exception {
        mockMvc.perform(get("/api/sucursales/SUC00001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.domicilio")
                        .value("Avenida Corrientes 1234"))
                .andExpect(jsonPath("$.entidadBancariaCodigo")
                        .value("EB00001"));
    }

    @Test
    @WithMockUser(authorities = "LECTURA_SUCURSAL")
    void buscarSucursalInexistente() throws Exception {
        mockMvc.perform(get("/api/sucursales/SUC99999"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(authorities = "LECTURA_SUCURSAL")
    void filtrarSucursalesActivas() throws Exception {
        mockMvc.perform(get("/api/sucursales")
                .param("activo", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].activo").value(true));
    }

    @Test
    @WithMockUser(authorities = "LECTURA_CONTRATO_VIGILANCIA")
    void listarContratosDeSucursalSinContratos() throws Exception {
        mockMvc.perform(get("/api/sucursales/SUC00001/contratos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @WithMockUser(authorities = "LECTURA_ASALTO")
    void listarAsaltosDeSucursalSinAsaltos() throws Exception {
        mockMvc.perform(get("/api/sucursales/SUC00001/asaltos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @WithMockUser(authorities = "LECTURA_SUCURSAL")
    void lecturaDeSucursalesNoPermiteConsultarContratos() throws Exception {
        mockMvc.perform(get("/api/sucursales/SUC00001/contratos"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "VIG00001", authorities = "LECTURA_DATOS_PROPIOS_CONTRATO_VIGILANCIA")
    void lecturaPropiaEnSucursalSoloDevuelveContratosDelUsuario() throws Exception {
        Rol rol = new Rol("VIGILANTE", "VIG", null, java.util.Set.of());
        rol = rolRepository.saveAndFlush(rol);

        Usuario propio = new Usuario("Uno", LocalDate.now().minusYears(30), rol);
        propio.asignarCodigo("VIG00001");
        propio = usuarioRepository.saveAndFlush(propio);

        Usuario otro = new Usuario("Dos", LocalDate.now().minusYears(30), rol);
        otro.asignarCodigo("VIG00002");
        otro = usuarioRepository.saveAndFlush(otro);

        ContratoVigilancia contratoPropio = new ContratoVigilancia(
                LocalDate.now(), false, propio, sucursal);
        contratoPropio.asignarCodigo("CDV00001");
        contratoRepository.saveAndFlush(contratoPropio);

        ContratoVigilancia contratoAjeno = new ContratoVigilancia(
                LocalDate.now(), false, otro, sucursal);
        contratoAjeno.asignarCodigo("CDV00002");
        contratoRepository.saveAndFlush(contratoAjeno);

        mockMvc.perform(get("/api/sucursales/SUC00001/contratos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].codigo").value("CDV00001"));
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_SUCURSAL")
    void crearSucursalCorrectamente() throws Exception {
        String json = """
                {
                    "domicilio": "avenida santa fe 2000",
                    "cantEmpleados": 15,
                    "entidadBancariaCodigo": "EB00001"
                }
                """;

        mockMvc.perform(post("/api/sucursales")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").exists())
                .andExpect(jsonPath("$.domicilio")
                        .value("Avenida Santa Fe 2000"))
                .andExpect(jsonPath("$.activo").value(true));

        assertEquals(2, sucursalRepository.count());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_SUCURSAL")
    void impedirSucursalConEntidadInactiva() throws Exception {
        entidad.darDeBaja(MotivoBajaEntidadBancaria.QUIEBRA);
        entidadRepository.saveAndFlush(entidad);

        String json = """
                {
                    "domicilio": "Avenida Santa Fe 2000",
                    "cantEmpleados": 15,
                    "entidadBancariaCodigo": "EB00001"
                }
                """;

        mockMvc.perform(post("/api/sucursales")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isConflict());

        assertEquals(1, sucursalRepository.count());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_SUCURSAL")
    void actualizarSucursalCorrectamente() throws Exception {
        String json = """
                {
                    "domicilio": "avenida cordoba 1500",
                    "cantEmpleados": 35
                }
                """;

        mockMvc.perform(put("/api/sucursales/SUC00001")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.domicilio")
                        .value("Avenida Cordoba 1500"))
                .andExpect(jsonPath("$.cantEmpleados").value(35));

        Sucursal actualizada
                = sucursalRepository.findByCodigo("SUC00001").get();

        assertEquals("Avenida Cordoba 1500", actualizada.getDomicilio());
        assertEquals(35, actualizada.getCantEmpleados());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_SUCURSAL")
    void darDeBajaSucursalCorrectamente() throws Exception {
        String json = """
                {
                    "motivoCierre": "CIERRE_TEMPORAL"
                }
                """;

        mockMvc.perform(patch("/api/sucursales/SUC00001/baja")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isNoContent());

        Sucursal resultado
                = sucursalRepository.findByCodigo("SUC00001").get();

        assertFalse(resultado.isActivo());
        assertEquals(MotivoCierreSucursal.CIERRE_TEMPORAL,
                resultado.getMotivoCierre());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_SUCURSAL")
    void impedirBajaSinMotivo() throws Exception {
        mockMvc.perform(patch("/api/sucursales/SUC00001/baja")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
                .andExpect(status().isConflict());

        assertTrue(sucursalRepository
                .findByCodigo("SUC00001").get().isActivo());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_SUCURSAL")
    void reactivarSucursalCorrectamente() throws Exception {
        sucursal.cerrar(MotivoCierreSucursal.CIERRE_TEMPORAL);
        sucursalRepository.saveAndFlush(sucursal);

        mockMvc.perform(patch("/api/sucursales/SUC00001/reactivar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(true));

        Sucursal resultado
                = sucursalRepository.findByCodigo("SUC00001").get();

        assertTrue(resultado.isActivo());
        assertNull(resultado.getMotivoCierre());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_SUCURSAL")
    void impedirReactivacionDeCierreDefinitivo() throws Exception {
        sucursal.cerrar(MotivoCierreSucursal.CIERRE_DEFINITIVO);
        sucursalRepository.saveAndFlush(sucursal);

        mockMvc.perform(patch("/api/sucursales/SUC00001/reactivar"))
                .andExpect(status().isConflict());

        assertFalse(sucursalRepository
                .findByCodigo("SUC00001").get().isActivo());
    }

    @Test
    @WithMockUser(authorities = "LECTURA_SUCURSAL")
    void impedirCreacionSinPermisoEscritura() throws Exception {
        String json = """
                {
                    "domicilio": "Avenida Santa Fe 2000",
                    "cantEmpleados": 15,
                    "entidadBancariaCodigo": "EB00001"
                }
                """;

        mockMvc.perform(post("/api/sucursales")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isForbidden());

        assertEquals(1, sucursalRepository.count());
    }
}
