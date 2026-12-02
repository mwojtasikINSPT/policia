package prog2.policia_frontend.clients;

import com.vaadin.flow.spring.annotation.VaadinSessionScope;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import prog2.policia_frontend.dtos.CasoJudicialDTO;
import prog2.policia_frontend.dtos.SentenciaAsaltanteDTO;
import prog2.policia_frontend.dtos.AsaltanteDTO;
import prog2.policia_frontend.dtos.ProfesionalDisponibleDTO;
import prog2.policia_frontend.dtos.CasoDefensaDTO;
import prog2.policia_frontend.dtos.DefendidoDTO;
import prog2.policia_frontend.dtos.AsignacionFiscalDTO;
import prog2.policia_frontend.security.SesionUsuario;

// Se comunica con los endpoints de casos judiciales.
@Service
@VaadinSessionScope
public class CasoJudicialClient {

    private final RestClient restClient;
    private final SesionUsuario sesionUsuario;

    public CasoJudicialClient(@Value("${backend.url}") String backendUrl, SesionUsuario sesionUsuario) {
        this.restClient = RestClient.builder().baseUrl(backendUrl).build();
        this.sesionUsuario = sesionUsuario;
    }

    // Consulta casos judiciales; los filtros visuales se aplican en la vista.
    public List<CasoJudicialDTO> listar() {
        List<CasoJudicialDTO> casos = restClient.get()
                .uri("/casos-judiciales")
                .headers(sesionUsuario::aplicarAutenticacion)
                .retrieve()
                .body(new ParameterizedTypeReference<List<CasoJudicialDTO>>() {
                });

        return casos != null ? casos : List.of();
    }

    // Busca un caso judicial por su código.
    public CasoJudicialDTO buscarPorCodigo(String codigo) {
        validarCodigo(codigo, "caso judicial");

        return restClient.get()
                .uri("/casos-judiciales/{codigo}", codigo.trim().toUpperCase())
                .headers(sesionUsuario::aplicarAutenticacion)
                .retrieve()
                .body(CasoJudicialDTO.class);
    }

    // Registra un nuevo caso judicial.
    public CasoJudicialDTO crear(CasoJudicialDTO datos) {
        validarCreacion(datos);

        return restClient.post()
                .uri("/casos-judiciales")
                .headers(sesionUsuario::aplicarAutenticacion)
                .body(datos)
                .retrieve()
                .body(CasoJudicialDTO.class);
    }

    // Modifica los datos de un caso judicial existente.
    public CasoJudicialDTO actualizar(String codigo, CasoJudicialDTO datos) {
        validarCodigo(codigo, "caso judicial");

        if (datos == null) {
            throw new IllegalArgumentException("Debe ingresar algún dato para modificar.");
        }

        return restClient.put()
                .uri("/casos-judiciales/{codigo}", codigo.trim().toUpperCase())
                .headers(sesionUsuario::aplicarAutenticacion)
                .body(datos)
                .retrieve()
                .body(CasoJudicialDTO.class);
    }

    // Cierra un caso judicial mediante baja lógica.
    public void cerrar(String codigo) {
        validarCodigo(codigo, "caso judicial");

        restClient.patch()
                .uri("/casos-judiciales/{codigo}/eliminar", codigo.trim().toUpperCase())
                .headers(sesionUsuario::aplicarAutenticacion)
                .retrieve()
                .toBodilessEntity();
    }

    // Reactiva un caso judicial indicando el motivo de apelación.
    public CasoJudicialDTO reactivar(String codigo, String motivo) {
        validarCodigo(codigo, "caso judicial");

        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("Debe indicar el motivo de la apelación.");
        }

        return restClient.patch()
                .uri(constructor -> constructor.path("/casos-judiciales/{codigo}/reactivar").queryParam("motivo", motivo.trim()).build(codigo.trim().toUpperCase()))
                .headers(sesionUsuario::aplicarAutenticacion)
                .retrieve()
                .body(CasoJudicialDTO.class);
    }

    // Consulta las sentencias registradas en un caso judicial.
    public List<SentenciaAsaltanteDTO> listarSentencias(String casoCodigo) {
        validarCodigo(casoCodigo, "caso judicial");

        List<SentenciaAsaltanteDTO> sentencias = restClient.get()
                .uri("/casos-judiciales/{codigo}/sentencias", casoCodigo.trim().toUpperCase())
                .headers(sesionUsuario::aplicarAutenticacion)
                .retrieve()
                .body(new ParameterizedTypeReference<List<SentenciaAsaltanteDTO>>() {
                });

        return sentencias != null ? sentencias : List.of();
    }

    // Registra la sentencia de un asaltante en un caso judicial.
    public void registrarSentencia(String casoCodigo, SentenciaAsaltanteDTO sentencia) {
        validarCodigo(casoCodigo, "caso judicial");
        validarSentencia(sentencia);

        restClient.post()
                .uri("/casos-judiciales/{codigo}/sentencias", casoCodigo.trim().toUpperCase())
                .headers(sesionUsuario::aplicarAutenticacion)
                .body(sentencia)
                .retrieve()
                .toBodilessEntity();
    }

    // Modifica una sentencia existente de un asaltante.
    public void modificarSentencia(String casoCodigo, SentenciaAsaltanteDTO sentencia) {
        validarCodigo(casoCodigo, "caso judicial");
        validarSentencia(sentencia);

        restClient.put()
                .uri("/casos-judiciales/{codigo}/sentencias/{asaltante}", casoCodigo.trim().toUpperCase(), sentencia.getAsaltanteCodigo().trim().toUpperCase())
                .headers(sesionUsuario::aplicarAutenticacion)
                .body(sentencia)
                .retrieve()
                .toBodilessEntity();
    }

    public List<ProfesionalDisponibleDTO> listarFiscalesDisponibles() {
        List<ProfesionalDisponibleDTO> resultado = restClient.get().uri("/usuarios/fiscales-disponibles")
                .headers(sesionUsuario::aplicarAutenticacion).retrieve()
                .body(new ParameterizedTypeReference<List<ProfesionalDisponibleDTO>>() {});
        return resultado == null ? List.of() : resultado;
    }

    public void asignarFiscal(String caso, String fiscal) {
        validarCodigo(caso, "caso judicial");
        validarCodigo(fiscal, "fiscal");
        restClient.put().uri("/casos-judiciales/{codigo}/fiscal", caso)
                .headers(sesionUsuario::aplicarAutenticacion).body(new AsignacionFiscalDTO(fiscal))
                .retrieve().toBodilessEntity();
    }

    public void desvincularFiscal(String caso) {
        validarCodigo(caso, "caso judicial");
        restClient.delete().uri("/casos-judiciales/{codigo}/fiscal", caso)
                .headers(sesionUsuario::aplicarAutenticacion).retrieve().toBodilessEntity();
    }

    public List<CasoJudicialDTO> listarMisCasosFiscalia() {
        List<CasoJudicialDTO> resultado = restClient.get().uri("/fiscalia/casos")
                .headers(sesionUsuario::aplicarAutenticacion).retrieve()
                .body(new ParameterizedTypeReference<List<CasoJudicialDTO>>() {});
        return resultado == null ? List.of() : resultado;
    }

    public CasoJudicialDTO consultarCasoFiscalia(String codigo) {
        return restClient.get().uri("/fiscalia/casos/{codigo}", codigo)
                .headers(sesionUsuario::aplicarAutenticacion).retrieve().body(CasoJudicialDTO.class);
    }

    public List<AsaltanteDTO> listarAsaltantesFiscalia(String caso) {
        List<AsaltanteDTO> resultado = restClient.get().uri("/fiscalia/casos/{codigo}/asaltantes", caso)
                .headers(sesionUsuario::aplicarAutenticacion).retrieve()
                .body(new ParameterizedTypeReference<List<AsaltanteDTO>>() {});
        return resultado == null ? List.of() : resultado;
    }

    public List<SentenciaAsaltanteDTO> listarSentenciasFiscalia(String caso) {
        List<SentenciaAsaltanteDTO> resultado = restClient.get().uri("/fiscalia/casos/{codigo}/sentencias", caso)
                .headers(sesionUsuario::aplicarAutenticacion).retrieve()
                .body(new ParameterizedTypeReference<List<SentenciaAsaltanteDTO>>() {});
        return resultado == null ? List.of() : resultado;
    }

    public List<DefendidoDTO> listarDefendidos() {
        List<DefendidoDTO> resultado = restClient.get().uri("/defensa/defendidos")
                .headers(sesionUsuario::aplicarAutenticacion).retrieve()
                .body(new ParameterizedTypeReference<List<DefendidoDTO>>() {});
        return resultado == null ? List.of() : resultado;
    }

    public DefendidoDTO consultarDefendido(String codigo) {
        return restClient.get().uri("/defensa/defendidos/{codigo}", codigo)
                .headers(sesionUsuario::aplicarAutenticacion).retrieve().body(DefendidoDTO.class);
    }

    public List<CasoDefensaDTO> listarCasosDefensa(String codigo) {
        List<CasoDefensaDTO> resultado = restClient.get()
                .uri("/defensa/defendidos/{codigo}/casos-judiciales", codigo)
                .headers(sesionUsuario::aplicarAutenticacion).retrieve()
                .body(new ParameterizedTypeReference<List<CasoDefensaDTO>>() {});
        return resultado == null ? List.of() : resultado;
    }

    public CasoDefensaDTO consultarCasoDefensa(String codigo, String caso) {
        return restClient.get().uri("/defensa/defendidos/{codigo}/casos-judiciales/{caso}", codigo, caso)
                .headers(sesionUsuario::aplicarAutenticacion).retrieve().body(CasoDefensaDTO.class);
    }

    // Verifica los datos obligatorios para crear un caso judicial.
    private void validarCreacion(CasoJudicialDTO datos) {
        if (datos == null) {
            throw new IllegalArgumentException("Los datos del caso son obligatorios.");
        }

        if (datos.getAsaltoCodigo() == null || datos.getAsaltoCodigo().isBlank()) {
            throw new IllegalArgumentException("Debe seleccionar un asalto.");
        }

        if (datos.getJuezCodigo() == null || datos.getJuezCodigo().isBlank()) {
            throw new IllegalArgumentException("Debe seleccionar un juez.");
        }
    }

    // Verifica el asaltante, la condena y el tiempo de cárcel.
    private void validarSentencia(SentenciaAsaltanteDTO sentencia) {
        if (sentencia == null || sentencia.getAsaltanteCodigo() == null || sentencia.getAsaltanteCodigo().isBlank()) {
            throw new IllegalArgumentException("Debe seleccionar un asaltante.");
        }

        if (sentencia.getCondenado() == null || sentencia.getTiempoCarcel() == null || sentencia.getTiempoCarcel() < 0) {
            throw new IllegalArgumentException("Los datos de la sentencia no son válidos.");
        }
    }

    // Evita realizar peticiones sin el código correspondiente.
    private void validarCodigo(String codigo, String tipo) {
        if (codigo == null || codigo.isBlank()) {
            throw new IllegalArgumentException("El código del " + tipo + " es obligatorio.");
        }
    }
}
