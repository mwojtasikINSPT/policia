package prog2.policia_backend.integration;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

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

import prog2.policia_backend.enums.EstadoCasoJudicial;
import prog2.policia_backend.enums.MotivoBajaPersona;
import prog2.policia_backend.models.Asaltante;
import prog2.policia_backend.models.Asalto;
import prog2.policia_backend.models.CasoJudicial;
import prog2.policia_backend.models.EntidadBancaria;
import prog2.policia_backend.models.Juez;
import prog2.policia_backend.models.Sucursal;
import prog2.policia_backend.repositories.AsaltanteRepository;
import prog2.policia_backend.repositories.AsaltoRepository;
import prog2.policia_backend.repositories.CasoJudicialRepository;
import prog2.policia_backend.repositories.EntidadBancariaRepository;
import prog2.policia_backend.repositories.JuezRepository;
import prog2.policia_backend.repositories.SucursalRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@org.springframework.context.annotation.Import(prog2.policia_backend.ConfiguracionMockMvc.class)
@AutoConfigureMockMvc
@Transactional
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:casojudicialintegrationtest;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
class CasoJudicialIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CasoJudicialRepository casoJudicialRepository;

    @Autowired
    private AsaltoRepository asaltoRepository;

    @Autowired
    private AsaltanteRepository asaltanteRepository;

    @Autowired
    private JuezRepository juezRepository;

    @Autowired
    private SucursalRepository sucursalRepository;

    @Autowired
    private EntidadBancariaRepository entidadBancariaRepository;

    private Asalto asalto;
    private Juez juez;
    private Asaltante asaltante;

    @BeforeEach
    void setUp() {
        EntidadBancaria entidad = new EntidadBancaria("Banco Nacional", "Buenos Aires");
        entidad.asignarCodigo("EBA00001");
        entidad = entidadBancariaRepository.saveAndFlush(entidad);

        Sucursal sucursal = new Sucursal("Calle Principal 123", 10, entidad);
        sucursal.asignarCodigo("SUC00001");
        sucursal = sucursalRepository.saveAndFlush(sucursal);

        juez = new Juez("Carlos Gomez", LocalDate.of(2020, 1, 1));
        juez.asignarCodigo("JUE00001");
        juez = juezRepository.saveAndFlush(juez);

        asaltante = new Asaltante("Juan Perez", null);
        asaltante.asignarCodigo("ASS00001");
        asaltante = asaltanteRepository.saveAndFlush(asaltante);

        List<Asaltante> participantes = new ArrayList<>();
        participantes.add(asaltante);

        asalto = new Asalto(
                LocalDate.of(2024, 5, 10),
                sucursal,
                participantes
        );

        asalto = asaltoRepository.saveAndFlush(asalto);
        asalto.asignarCodigo("AST00001");
        asalto = asaltoRepository.saveAndFlush(asalto);
    }

    private CasoJudicial crearCaso() {
        CasoJudicial caso = new CasoJudicial(
                "CJU00001",
                asalto,
                juez
        );

        return casoJudicialRepository.saveAndFlush(caso);
    }

    private String jsonCaso() {
        return """
                {
                    "asaltoCodigo": "AST00001",
                    "juezCodigo": "JUE00001"
                }
                """;
    }

    @Test
    @WithMockUser(authorities = "LECTURA_CASO_JUDICIAL")
    void listarCasosJudicialesVacios() throws Exception {
        mockMvc.perform(get("/api/casos-judiciales"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @WithMockUser(authorities = "LECTURA_CASO_JUDICIAL")
    void listarCasosJudicialesCorrectamente() throws Exception {
        crearCaso();

        mockMvc.perform(get("/api/casos-judiciales"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigo").value("CJU00001"))
                .andExpect(jsonPath("$[0].asaltoCodigo").value("AST00001"))
                .andExpect(jsonPath("$[0].juezCodigo").value("JUE00001"));
    }

    @Test
    @WithMockUser(authorities = "LECTURA_CASO_JUDICIAL")
    void buscarCasoPorCodigo() throws Exception {
        crearCaso();

        mockMvc.perform(get("/api/casos-judiciales/CJU00001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value("CJU00001"))
                .andExpect(jsonPath("$.activo").value(true))
                .andExpect(jsonPath("$.sentenciado").value(false));
    }

    @Test
    @WithMockUser(authorities = "LECTURA_CASO_JUDICIAL")
    void buscarCasoInexistente() throws Exception {
        mockMvc.perform(get("/api/casos-judiciales/CJU99999"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(authorities = "LECTURA_CASO_JUDICIAL")
    void listarCasosPorJuez() throws Exception {
        crearCaso();

        mockMvc.perform(get("/api/casos-judiciales/juez/JUE00001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].codigo").value("CJU00001"));
    }

    @Test
    @WithMockUser(authorities = "LECTURA_CASO_JUDICIAL")
    void listarCasosPorJuezSinCasos() throws Exception {
        mockMvc.perform(get("/api/casos-judiciales/juez/JUE00001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @WithMockUser(authorities = "LECTURA_CASO_JUDICIAL")
    void buscarCasosDeJuezInexistente() throws Exception {
        mockMvc.perform(get("/api/casos-judiciales/juez/JUE99999"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(authorities = "LECTURA_CASO_JUDICIAL")
    void buscarCasosDeAsaltanteInexistente() throws Exception {
        mockMvc.perform(get("/api/casos-judiciales/asaltante/ASS99999"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(authorities = "LECTURA_CASO_JUDICIAL")
    void listarCasosDeAsaltanteSinCasos() throws Exception {
        mockMvc.perform(get("/api/casos-judiciales/asaltante/ASS00001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_CASO_JUDICIAL")
    void crearCasoJudicialCorrectamente() throws Exception {
        mockMvc.perform(post("/api/casos-judiciales")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonCaso()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").exists())
                .andExpect(jsonPath("$.asaltoCodigo").value("AST00001"))
                .andExpect(jsonPath("$.juezCodigo").value("JUE00001"))
                .andExpect(jsonPath("$.asaltanteCodigos[0]").value("ASS00001"))
                .andExpect(jsonPath("$.activo").value(true))
                .andExpect(jsonPath("$.sentenciado").value(false));

        assertEquals(1, casoJudicialRepository.count());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_CASO_JUDICIAL")
    void impedirCasoSinAsalto() throws Exception {
        String json = """
                {
                    "juezCodigo": "JUE00001"
                }
                """;

        mockMvc.perform(post("/api/casos-judiciales")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest());

        assertEquals(0, casoJudicialRepository.count());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_CASO_JUDICIAL")
    void impedirCasoSinJuez() throws Exception {
        String json = """
                {
                    "asaltoCodigo": "AST00001"
                }
                """;

        mockMvc.perform(post("/api/casos-judiciales")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest());

        assertEquals(0, casoJudicialRepository.count());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_CASO_JUDICIAL")
    void impedirCasoConAsaltoInexistente() throws Exception {
        String json = """
                {
                    "asaltoCodigo": "AST99999",
                    "juezCodigo": "JUE00001"
                }
                """;

        mockMvc.perform(post("/api/casos-judiciales")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_CASO_JUDICIAL")
    void impedirCasoConJuezInexistente() throws Exception {
        String json = """
                {
                    "asaltoCodigo": "AST00001",
                    "juezCodigo": "JUE99999"
                }
                """;

        mockMvc.perform(post("/api/casos-judiciales")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_CASO_JUDICIAL")
    void impedirCasoConJuezInactivo() throws Exception {
        juez.darDeBaja(MotivoBajaPersona.JUBILACION);
        juezRepository.saveAndFlush(juez);

        mockMvc.perform(post("/api/casos-judiciales")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonCaso()))
                .andExpect(status().isConflict());

        assertEquals(0, casoJudicialRepository.count());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_CASO_JUDICIAL")
    void impedirCasoConAsaltanteInactivo() throws Exception {
        asaltante.darDeBaja(
                prog2.policia_backend.enums.MotivoBajaPersona.FALLECIMIENTO);
        asaltanteRepository.saveAndFlush(asaltante);

        mockMvc.perform(post("/api/casos-judiciales")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonCaso()))
                .andExpect(status().isConflict());

        assertEquals(0, casoJudicialRepository.count());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_CASO_JUDICIAL")
    void impedirCasoSinAsaltantes() throws Exception {
        List<Asaltante> participantes = new ArrayList<>();

        Asalto otroAsalto = new Asalto(
                LocalDate.of(2024, 6, 10),
                asalto.getSucursal(),
                participantes
        );

        otroAsalto = asaltoRepository.saveAndFlush(otroAsalto);
        otroAsalto.asignarCodigo("AST00002");
        asaltoRepository.saveAndFlush(otroAsalto);

        String json = """
                {
                    "asaltoCodigo": "AST00002",
                    "juezCodigo": "JUE00001"
                }
                """;

        mockMvc.perform(post("/api/casos-judiciales")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_CASO_JUDICIAL")
    void impedirDosCasosParaUnMismoAsalto() throws Exception {
        mockMvc.perform(post("/api/casos-judiciales")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonCaso()))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/casos-judiciales")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonCaso()))
                .andExpect(status().isConflict());

        assertEquals(1, casoJudicialRepository.count());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_CASO_JUDICIAL")
    void cambiarJuezCorrectamente() throws Exception {
        crearCaso();

        Juez nuevoJuez = new Juez("Pedro Lopez", LocalDate.of(2021, 3, 15));
        nuevoJuez.asignarCodigo("JUE00002");
        juezRepository.saveAndFlush(nuevoJuez);

        String json = """
                {
                    "juezCodigo": "JUE00002"
                }
                """;

        mockMvc.perform(put("/api/casos-judiciales/CJU00001")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.juezCodigo").value("JUE00002"));

        CasoJudicial actualizado
                = casoJudicialRepository.findByCodigo("CJU00001").get();

        assertEquals("JUE00002", actualizado.getJuez().getCodigo());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_CASO_JUDICIAL")
    void impedirCambioAJuezInactivo() throws Exception {
        crearCaso();

        Juez nuevoJuez = new Juez("Pedro Lopez", LocalDate.of(2021, 3, 15));
        nuevoJuez.asignarCodigo("JUE00002");
        nuevoJuez.darDeBaja(MotivoBajaPersona.JUBILACION);
        juezRepository.saveAndFlush(nuevoJuez);

        String json = """
                {
                    "juezCodigo": "JUE00002"
                }
                """;

        mockMvc.perform(put("/api/casos-judiciales/CJU00001")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isConflict());

        assertEquals(
                "JUE00001",
                casoJudicialRepository.findByCodigo("CJU00001")
                        .get().getJuez().getCodigo()
        );
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_CASO_JUDICIAL")
    void cerrarCasoReabiertoPorApelacionCorrectamente() throws Exception {
        CasoJudicial caso = crearCaso();
        caso.cerrarAutomaticamente(true);
        caso.reabrirPorApelacion("Revision de sentencia");
        casoJudicialRepository.saveAndFlush(caso);

        mockMvc.perform(patch("/api/casos-judiciales/CJU00001/eliminar"))
                .andExpect(status().isNoContent());

        CasoJudicial resultado = casoJudicialRepository.findByCodigo("CJU00001").get();

        assertFalse(resultado.isActivo());
        assertEquals(EstadoCasoJudicial.CERRADO, resultado.getEstado());
        assertEquals(1, casoJudicialRepository.count());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_CASO_JUDICIAL")
    void impedirCierreManualDeCasoEnTramite() throws Exception {
        CasoJudicial caso = crearCaso();

        mockMvc.perform(patch("/api/casos-judiciales/CJU00001/eliminar"))
                .andExpect(status().isBadRequest());

        assertTrue(caso.isActivo());
        assertEquals(EstadoCasoJudicial.EN_TRAMITE, caso.getEstado());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_CASO_JUDICIAL")
    void impedirBajaDeCasoInactivo() throws Exception {
        CasoJudicial caso = crearCaso();
        caso.cerrarAutomaticamente(true);
        casoJudicialRepository.saveAndFlush(caso);

        mockMvc.perform(patch("/api/casos-judiciales/CJU00001/eliminar"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_CASO_JUDICIAL")
    void reactivarCasoCorrectamente() throws Exception {
        CasoJudicial caso = crearCaso();
        caso.cerrarAutomaticamente(true);
        casoJudicialRepository.saveAndFlush(caso);

        mockMvc.perform(patch("/api/casos-judiciales/CJU00001/reactivar")
                .param("motivo", "Revision de sentencia"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(true))
                .andExpect(jsonPath("$.estado").value("REABIERTO_POR_APELACION"))
                .andExpect(jsonPath("$.motivoReapertura").value("Revision de sentencia"));

        CasoJudicial resultado = casoJudicialRepository.findByCodigo("CJU00001").get();
        assertTrue(resultado.isActivo());
        assertEquals(EstadoCasoJudicial.REABIERTO_POR_APELACION, resultado.getEstado());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_CASO_JUDICIAL")
    void impedirReactivarCasoActivo() throws Exception {
        crearCaso();

        mockMvc.perform(patch("/api/casos-judiciales/CJU00001/reactivar")
                .param("motivo", "Revision de sentencia"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_CASO_JUDICIAL")
    void impedirActualizarCasoInactivo() throws Exception {
        CasoJudicial caso = crearCaso();
        caso.cerrarAutomaticamente(true);
        casoJudicialRepository.saveAndFlush(caso);

        String json = """
                {
                    "juezCodigo": "JUE00001"
                }
                """;

        mockMvc.perform(put("/api/casos-judiciales/CJU00001")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(authorities = "LECTURA_CASO_JUDICIAL")
    void impedirCreacionSinPermisoEscritura() throws Exception {
        mockMvc.perform(post("/api/casos-judiciales")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonCaso()))
                .andExpect(status().isForbidden());

        assertEquals(0, casoJudicialRepository.count());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_USUARIO")
    void impedirLecturaSinPermisoLectura() throws Exception {
        mockMvc.perform(get("/api/casos-judiciales"))
                .andExpect(status().isForbidden());
    }

    @Test
    void impedirAccesoSinAutenticacion() throws Exception {
        mockMvc.perform(get("/api/casos-judiciales"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_CASO_JUDICIAL")
    void impedirReaperturaSinMotivo() throws Exception {
        CasoJudicial caso = crearCaso();
        caso.cerrarAutomaticamente(true);
        casoJudicialRepository.saveAndFlush(caso);

        mockMvc.perform(patch("/api/casos-judiciales/CJU00001/reactivar"))
                .andExpect(status().isBadRequest());

        CasoJudicial resultado = casoJudicialRepository.findByCodigo("CJU00001").get();
        assertFalse(resultado.isActivo());
        assertEquals(EstadoCasoJudicial.CERRADO, resultado.getEstado());
    }

    @Test
    @WithMockUser(authorities = "ESCRITURA_CASO_JUDICIAL")
    void flujoCompletoReaperturaYCierrePorApelacion() throws Exception {
        CasoJudicial caso = crearCaso();
        caso.cerrarAutomaticamente(true);
        casoJudicialRepository.saveAndFlush(caso);

        mockMvc.perform(patch("/api/casos-judiciales/CJU00001/reactivar")
                .param("motivo", "Revision de sentencia"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("REABIERTO_POR_APELACION"))
                .andExpect(jsonPath("$.activo").value(true));

        mockMvc.perform(patch("/api/casos-judiciales/CJU00001/eliminar"))
                .andExpect(status().isNoContent());

        CasoJudicial resultado = casoJudicialRepository.findByCodigo("CJU00001").get();
        assertEquals(EstadoCasoJudicial.CERRADO, resultado.getEstado());
        assertFalse(resultado.isActivo());
        assertEquals("Revision de sentencia", resultado.getMotivoReapertura());
        assertEquals(1, casoJudicialRepository.count());
    }
}
