package prog2.policia_frontend.clients;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import prog2.policia_frontend.dtos.UsuarioDTO;
import prog2.policia_frontend.security.ResultadoAutenticacion;

// Consulta la disponibilidad del sistema y autentica el ingreso sin conservar credenciales.
@Service
public class IngresoClient {

    private final RestClient restClient;
    private final String backendUrl;
    private final HttpClient clienteEstado;

    public IngresoClient(@Value("${backend.url}") String backendUrl) {
        this.restClient = RestClient.builder().baseUrl(backendUrl).build();
        this.backendUrl = backendUrl;
        this.clienteEstado = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    public boolean estaDisponible() {
        HttpRequest solicitud = HttpRequest.newBuilder()
                .uri(URI.create(getUrlEstado()))
                .timeout(Duration.ofSeconds(30))
                .GET()
                .build();
        try {
            HttpResponse<String> respuesta = clienteEstado.send(solicitud, HttpResponse.BodyHandlers.ofString());
            return respuesta.statusCode() == 200 && "OK".equals(respuesta.body());
        } catch (InterruptedException excepcion) {
            Thread.currentThread().interrupt();
            return false;
        } catch (IOException excepcion) {
            return false;
        }
    }

    public String getUrlEstado() {
        return backendUrl + "/estado";
    }

    // Autentica al usuario y recupera su perfil y permisos.
    public ResultadoAutenticacion autenticar(String codigo, String password) {
        if (codigo == null || codigo.isBlank()) {
            throw new IllegalArgumentException("Debe ingresar su código.");
        }

        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("Debe ingresar su contraseña.");
        }

        String codigoNormalizado = codigo.trim().toUpperCase();

        UsuarioDTO usuario = restClient.get()
                .uri("/usuarios/mi-perfil")
                .headers(headers -> headers.setBasicAuth(codigoNormalizado, password))
                .retrieve()
                .body(UsuarioDTO.class);

        List<String> permisosRecibidos = restClient.get()
                .uri("/usuarios/mis-permisos")
                .headers(headers -> headers.setBasicAuth(codigoNormalizado, password))
                .retrieve()
                .body(new ParameterizedTypeReference<List<String>>() {});

        Set<String> permisos = new HashSet<>();
        if (permisosRecibidos != null) permisos.addAll(permisosRecibidos);

        return new ResultadoAutenticacion(usuario, permisos);
    }
}
