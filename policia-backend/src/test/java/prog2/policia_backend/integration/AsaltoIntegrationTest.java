package prog2.policia_backend.integration;

import java.time.LocalDate;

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

import prog2.policia_backend.enums.MotivoCierreSucursal;
import prog2.policia_backend.models.Asaltante;
import prog2.policia_backend.models.Asalto;
import prog2.policia_backend.models.EntidadBancaria;
import prog2.policia_backend.models.Sucursal;
import prog2.policia_backend.repositories.AsaltanteRepository;
import prog2.policia_backend.repositories.AsaltoRepository;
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
    "spring.datasource.url=jdbc:h2:mem:asaltointegrationtest;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
class AsaltoIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AsaltoRepository asaltoRepository;

    @Autowired
    private AsaltanteRepository asaltanteRepository;

    @Autowired
    private SucursalRepository sucursalRepository;

    @Autowired
    private EntidadBancariaRepository entidadBancariaRepository;

    private Sucursal sucursal;
    private Asaltante asaltante;

    @BeforeEach
    void setUp() {
        EntidadBancaria entidad = new EntidadBancaria("Banco Nacional", "Buenos Aires");
        entidad.asignarCodigo("EBA00001");
        entidad = entidadBancariaRepository.saveAndFlush(entidad);

        sucursal = new Sucursal("Calle Principal 123", 10, entidad);
        sucursal.asignarCodigo("SUC00001");
        sucursal = sucursalRepository.saveAndFlush(sucursal);

        asaltante = new Asaltante();
        asaltante.setCodigo("ASS00001");
        asaltante.setNombre("Juan Perez");
        asaltante.setActivo(true);
        asaltante = asaltanteRepository.saveAndFlush(asaltante);
    }

    private Asalto crearAsalto() {
        java.util.List<Asaltante> participantes = new java.util.ArrayList<>();
        participantes.add(asaltante);

        Asalto asalto = new Asalto(
                LocalDate.of(2024, 5, 10),
                sucursal,
                participantes
        );

        asalto = asaltoRepository.saveAndFlush(asalto);
        asalto.asignarCodigo("AST00001");

        return asaltoRepository.saveAndFlush(asalto);
    }

    @Test
    @WithMockUser(authorities = "LECTURA_ASALTO")
    void listarAsaltosCorrectamente() throws Exception {
        crearAsalto();

        mockMvc.perform(get("/api/asaltos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigo").value("AST00001"))
                .andExpect(jsonPath("$[0].sucursalCodigo").value("SUC00001"));
    }

    @Test
    @WithMockUser(authorities = "LECTURA_ASALTO")
    void listarAsaltosVacios() throws Exception {
        mockMvc.perform(get("/api/asaltos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @WithMockUser(authorities = "LECTURA_ASALTO")
    void buscarAsaltoPorCodigo() throws Exception {
        crearAsalto();

        mockMvc.perform(get("/api/asaltos/AST00001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value("AST00001"))
                .andExpect(jsonPath("$.fecha").value("2024-05-10"))
                .andExpect(jsonPath("$.activo").value(true));
    }

    @Test
    @WithMockUser(authorities = "LECTURA_ASALTO")
    void buscarAsaltoInexistente() throws Exception {
        mockMvc.perform(get("/api/asaltos/AST99999"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(authorities = "LECTURA_ASALTO")
    void listarAsaltosPorAsaltante() throws Exception {
        crearAsalto();

        mockMvc.perform(get("/api/asaltos/asaltante/ASS00001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].codigo").value("AST00001"));
    }

    @Test
    @WithMockUser(authorities = "LECTURA_ASALTO")
    void buscarAsaltosDeAsaltanteInexistente() throws Exception {
        mockMvc.perform(get("/api/asaltos/asaltante/ASS99999"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(authorities = "LECTURA_ASALTO")
    void listarAsaltosPorSucursal() throws Exception {
        crearAsalto();

        mockMvc.perform(get("/api/asaltos/sucursal/SUC00001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].codigo").value("AST00001"));
    }

    @Test
    @WithMockUser(authorities = "LECTURA_ASALTO")
    void buscarAsaltosDeSucursalInexistente() throws Exception {
        mockMvc.perform(get("/api/asaltos/sucursal/SUC99999"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_ASALTO")
    void crearAsaltoCorrectamente() throws Exception {
        String json = """
                {
                    "fecha": "2024-05-10",
                    "sucursalCodigo": "SUC00001",
                    "asaltantesCodigos": ["ASS00001"]
                }
                """;

        mockMvc.perform(post("/api/asaltos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").exists())
                .andExpect(jsonPath("$.fecha").value("2024-05-10"))
                .andExpect(jsonPath("$.sucursalCodigo").value("SUC00001"))
                .andExpect(jsonPath("$.asaltantesCodigos[0]").value("ASS00001"));

        assertEquals(1, asaltoRepository.count());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_ASALTO")
    void crearAsaltoSinAsaltantes() throws Exception {
        String json = """
                {
                    "fecha": "2024-05-10",
                    "sucursalCodigo": "SUC00001",
                    "asaltantesCodigos": []
                }
                """;

        mockMvc.perform(post("/api/asaltos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.asaltantesCodigos.length()").value(0));

        assertEquals(1, asaltoRepository.count());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_ASALTO")
    void impedirAsaltoSinFecha() throws Exception {
        String json = """
                {
                    "sucursalCodigo": "SUC00001",
                    "asaltantesCodigos": ["ASS00001"]
                }
                """;

        mockMvc.perform(post("/api/asaltos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest());

        assertEquals(0, asaltoRepository.count());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_ASALTO")
    void impedirAsaltoConFechaFutura() throws Exception {
        String json = """
                {
                    "fecha": "%s",
                    "sucursalCodigo": "SUC00001",
                    "asaltantesCodigos": ["ASS00001"]
                }
                """.formatted(LocalDate.now().plusDays(10));

        mockMvc.perform(post("/api/asaltos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest());

        assertEquals(0, asaltoRepository.count());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_ASALTO")
    void impedirAsaltoSinSucursal() throws Exception {
        String json = """
                {
                    "fecha": "2024-05-10",
                    "asaltantesCodigos": ["ASS00001"]
                }
                """;

        mockMvc.perform(post("/api/asaltos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_ASALTO")
    void impedirAsaltoConSucursalInexistente() throws Exception {
        String json = """
                {
                    "fecha": "2024-05-10",
                    "sucursalCodigo": "SUC99999",
                    "asaltantesCodigos": ["ASS00001"]
                }
                """;

        mockMvc.perform(post("/api/asaltos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_ASALTO")
    void impedirAsaltoConAsaltanteInexistente() throws Exception {
        String json = """
                {
                    "fecha": "2024-05-10",
                    "sucursalCodigo": "SUC00001",
                    "asaltantesCodigos": ["ASS99999"]
                }
                """;

        mockMvc.perform(post("/api/asaltos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_ASALTO")
    void impedirAsaltoConAsaltanteInactivo() throws Exception {
        asaltante.setActivo(false);
        asaltanteRepository.saveAndFlush(asaltante);

        String json = """
                {
                    "fecha": "2024-05-10",
                    "sucursalCodigo": "SUC00001",
                    "asaltantesCodigos": ["ASS00001"]
                }
                """;

        mockMvc.perform(post("/api/asaltos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_ASALTO")
    void impedirAsaltoConSucursalCerrada() throws Exception {
        sucursal.cerrar(MotivoCierreSucursal.CIERRE_TEMPORAL);
        sucursalRepository.saveAndFlush(sucursal);

        String json = """
                {
                    "fecha": "2024-05-10",
                    "sucursalCodigo": "SUC00001",
                    "asaltantesCodigos": ["ASS00001"]
                }
                """;

        mockMvc.perform(post("/api/asaltos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_ASALTO")
    void impedirAsaltantesDuplicados() throws Exception {
        String json = """
                {
                    "fecha": "2024-05-10",
                    "sucursalCodigo": "SUC00001",
                    "asaltantesCodigos": ["ASS00001", "ASS00001"]
                }
                """;

        mockMvc.perform(post("/api/asaltos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_ASALTO")
    void actualizarSucursalDelAsalto() throws Exception {
        crearAsalto();

        Sucursal nuevaSucursal = new Sucursal(
                "Calle Secundaria 456",
                5,
                sucursal.getEntidadBancaria());
        nuevaSucursal.asignarCodigo("SUC00002");
        sucursalRepository.saveAndFlush(nuevaSucursal);

        String json = """
                {
                    "sucursalCodigo": "SUC00002",
                    "asaltantesCodigos": ["ASS00001"]
                }
                """;

        mockMvc.perform(put("/api/asaltos/AST00001")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sucursalCodigo").value("SUC00002"));

        Asalto actualizado = asaltoRepository.findByCodigo("AST00001").get();

        assertEquals("SUC00002", actualizado.getSucursal().getCodigo());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_ASALTO")
    void agregarAsaltanteAlAsalto() throws Exception {
        crearAsalto();

        Asaltante segundo = new Asaltante();
        segundo.setCodigo("ASS00002");
        segundo.setNombre("Pedro Gomez");
        segundo.setActivo(true);
        asaltanteRepository.saveAndFlush(segundo);

        String json = """
                {
                    "asaltantesCodigos": ["ASS00001", "ASS00002"]
                }
                """;

        mockMvc.perform(put("/api/asaltos/AST00001")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.asaltantesCodigos.length()").value(2));

        Asalto actualizado = asaltoRepository.findByCodigo("AST00001").get();

        assertEquals(2, actualizado.getAsaltantes().size());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_ASALTO")
    void quitarAsaltanteDelAsalto() throws Exception {
        crearAsalto();

        String json = """
                {
                    "asaltantesCodigos": []
                }
                """;

        mockMvc.perform(put("/api/asaltos/AST00001")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.asaltantesCodigos.length()").value(0));

        Asalto actualizado = asaltoRepository.findByCodigo("AST00001").get();

        assertEquals(0, actualizado.getAsaltantes().size());
    }

    @Test
    @WithMockUser(authorities = "LECTURA_ASALTO")
    void impedirCreacionSinPermisoEscritura() throws Exception {
        String json = """
                {
                    "fecha": "2024-05-10",
                    "sucursalCodigo": "SUC00001",
                    "asaltantesCodigos": ["ASS00001"]
                }
                """;

        mockMvc.perform(post("/api/asaltos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isForbidden());

        assertEquals(0, asaltoRepository.count());
    }

    @Test
    void impedirAccesoSinAutenticacion() throws Exception {
        mockMvc.perform(get("/api/asaltos"))
                .andExpect(status().isUnauthorized());
    }
}
