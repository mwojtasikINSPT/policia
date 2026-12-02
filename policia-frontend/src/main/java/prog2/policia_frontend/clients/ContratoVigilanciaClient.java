package prog2.policia_frontend.clients;

import com.vaadin.flow.spring.annotation.VaadinSessionScope;
import java.time.LocalDate;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import prog2.policia_frontend.dtos.ContratoVigilanciaDTO;
import prog2.policia_frontend.dtos.ProfesionalDisponibleDTO;
import prog2.policia_frontend.security.SesionUsuario;

// Se comunica con los endpoints de contratos de vigilancia.
@Service
@VaadinSessionScope
public class ContratoVigilanciaClient {

    private final RestClient restClient;
    private final SesionUsuario sesionUsuario;

    public ContratoVigilanciaClient(@Value("${backend.url}") String backendUrl, SesionUsuario sesionUsuario) {
        this.restClient = RestClient.builder().baseUrl(backendUrl).build();
        this.sesionUsuario = sesionUsuario;
    }

    // Consulta contratos autorizados; los filtros visuales se aplican en la vista.
    public List<ContratoVigilanciaDTO> listar() {
        String ruta = "/contratos-vigilancia";
        List<ContratoVigilanciaDTO> contratos = restClient.get().uri(ruta)
                .headers(sesionUsuario::aplicarAutenticacion).retrieve().body(new ParameterizedTypeReference<List<ContratoVigilanciaDTO>>() {});
        return contratos == null ? List.of() : contratos;
    }

    // Consulta vigilantes activos sin otro contrato en la fecha seleccionada.
    public List<ProfesionalDisponibleDTO> listarVigilantesDisponibles(LocalDate fecha, String contratoCodigo) {
        String ruta = "/contratos-vigilancia/vigilantes-disponibles?fecha=" + fecha;
        if (contratoCodigo != null) {
            ruta += "&contratoCodigo=" + contratoCodigo;
        }
        List<ProfesionalDisponibleDTO> usuarios = restClient.get().uri(ruta)
                .headers(sesionUsuario::aplicarAutenticacion)
                .retrieve().body(new ParameterizedTypeReference<List<ProfesionalDisponibleDTO>>() {});
        return usuarios == null ? List.of() : usuarios;
    }

    // Consulta los contratos asociados a un vigilante.
    public List<ContratoVigilanciaDTO> listarPorVigilante(String codigoVigilante) {
        return listarPorRuta("/contratos-vigilancia/vigilante/{codigo}", codigoVigilante, "vigilante");
    }

    // Ejecuta consultas de contratos mediante una ruta y un código.
    private List<ContratoVigilanciaDTO> listarPorRuta(String ruta, String codigo, String tipo) {
        validarCodigo(codigo, tipo);

        List<ContratoVigilanciaDTO> contratos = restClient.get()
                .uri(ruta, codigo.trim().toUpperCase())
                .headers(sesionUsuario::aplicarAutenticacion)
                .retrieve()
                .body(new ParameterizedTypeReference<List<ContratoVigilanciaDTO>>() {
                });

        return contratos != null ? contratos : List.of();
    }

    // Registra un contrato nuevo.
    public ContratoVigilanciaDTO crear(ContratoVigilanciaDTO datos) {
        validarCreacion(datos);

        return restClient.post()
                .uri("/contratos-vigilancia")
                .headers(sesionUsuario::aplicarAutenticacion)
                .body(datos)
                .retrieve()
                .body(ContratoVigilanciaDTO.class);
    }

    // Modifica un contrato existente respetando las validaciones de fecha.
    public ContratoVigilanciaDTO actualizar(String codigo, ContratoVigilanciaDTO datos) {
        validarCodigo(codigo, "contrato");
        validarActualizacion(datos);

        return restClient.put()
                .uri("/contratos-vigilancia/{codigo}", codigo.trim().toUpperCase())
                .headers(sesionUsuario::aplicarAutenticacion)
                .body(datos)
                .retrieve()
                .body(ContratoVigilanciaDTO.class);
    }

    public List<String> listarMotivosBaja() {
        String[] motivos = restClient.get().uri("/contratos-vigilancia/motivos-baja")
                .headers(sesionUsuario::aplicarAutenticacion).retrieve().body(String[].class);
        return motivos == null ? List.of() : List.of(motivos);
    }

    // Da de baja un contrato con el motivo seleccionado por el usuario.
    public void cancelar(String codigo, String motivo) {
        validarCodigo(codigo, "contrato");
        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("Debe seleccionar un motivo de baja.");
        }
        ContratoVigilanciaDTO datos = new ContratoVigilanciaDTO();
        datos.setMotivoBaja(motivo);

        restClient.patch()
                .uri("/contratos-vigilancia/{codigo}/baja", codigo.trim().toUpperCase())
                .headers(sesionUsuario::aplicarAutenticacion)
                .body(datos)
                .retrieve()
                .toBodilessEntity();
    }

    // Verifica los datos obligatorios para crear un contrato.
    private void validarCreacion(ContratoVigilanciaDTO datos) {
        validarDatos(datos);
        validarFecha(datos.getFecha());

        if (datos.getConArma() == null) {
            throw new IllegalArgumentException("Debe indicar si el contrato requiere arma.");
        }

        validarCodigo(datos.getVigilanteCodigo(), "vigilante");
        validarCodigo(datos.getSucursalCodigo(), "sucursal");
    }

    // Valida los datos enviados para modificar un contrato.
    private void validarActualizacion(ContratoVigilanciaDTO datos) {
        validarDatos(datos);
        if (datos.getFecha() != null) {
            validarFecha(datos.getFecha());
        }
    }

    // Verifica que se reciban los datos del contrato.
    private void validarDatos(ContratoVigilanciaDTO datos) {
        if (datos == null) {
            throw new IllegalArgumentException("Los datos del contrato son obligatorios.");
        }
    }

    // Verifica que la fecha sea de hoy o futura.
    private void validarFecha(LocalDate fecha) {
        if (fecha == null) {
            throw new IllegalArgumentException("La fecha es obligatoria.");
        }

        if (fecha.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha debe ser de hoy o futura.");
        }
    }

    // Evita realizar peticiones sin el código correspondiente.
    private void validarCodigo(String codigo, String tipo) {
        if (codigo == null || codigo.isBlank()) {
            throw new IllegalArgumentException("El código del " + tipo + " es obligatorio.");
        }
    }
}
