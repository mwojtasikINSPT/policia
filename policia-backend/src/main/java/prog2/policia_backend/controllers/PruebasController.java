package prog2.policia_backend.controllers;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartHttpServletRequest;

import prog2.policia_backend.DTOs.ArchivoPruebaDTO;
import prog2.policia_backend.DTOs.PresentacionPruebaCulpabilidadDTO;
import prog2.policia_backend.DTOs.PresentacionPruebaDefensaDTO;
import prog2.policia_backend.DTOs.PruebaCulpabilidadDTO;
import prog2.policia_backend.DTOs.PruebaDefensaDTO;
import prog2.policia_backend.services.PruebasService;

/** Mantiene las rutas de pruebas de Defensa y Culpabilidad, incluidos sus formatos y descargas. */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PruebasController {
    private final PruebasService pruebasService;

    @PostMapping(value = "/pruebas-defensa", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<PruebaDefensaDTO> presentarDefensa(@Valid @RequestBody PresentacionPruebaDefensaDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pruebasService.presentarDefensa(dto));
    }

    @PostMapping(value = "/pruebas-defensa", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PruebaDefensaDTO> presentarDefensaMultipart(@Valid @ModelAttribute PresentacionPruebaDefensaDTO dto,
            MultipartHttpServletRequest solicitud) {
        List<MultipartFile> archivos = new ArrayList<>();
        for (List<MultipartFile> parte : solicitud.getMultiFileMap().values()) {
            archivos.addAll(parte);
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(pruebasService.presentarDefensa(dto, archivos));
    }

    @GetMapping("/pruebas-defensa/{id}/archivo")
    public ResponseEntity<byte[]> descargarArchivoDefensa(@PathVariable Long id) {
        ArchivoPruebaDTO archivo = pruebasService.descargarArchivoDefensa(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(archivo.getTipoContenido()))
                .contentLength(archivo.getTamano())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(archivo.getNombreOriginal(), StandardCharsets.UTF_8).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .cacheControl(CacheControl.noStore())
                .body(archivo.getContenido());
    }

    @GetMapping("/pruebas-defensa")
    public List<PruebaDefensaDTO> consultarDefensa(
            @RequestParam(name = "asaltanteCodigo", required = false) @NotBlank String asaltanteCodigo,
            @RequestParam(name = "casoCodigo", required = false) @NotBlank String casoCodigo) {
        return pruebasService.consultarDefensa(asaltanteCodigo, casoCodigo);
    }

    @PostMapping(value = "/pruebas-culpabilidad", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<PruebaCulpabilidadDTO> presentarCulpabilidad(@Valid @RequestBody PresentacionPruebaCulpabilidadDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pruebasService.presentarCulpabilidad(dto));
    }

    @GetMapping("/pruebas-culpabilidad")
    public List<PruebaCulpabilidadDTO> consultarCulpabilidad(
            @RequestParam(name = "casoCodigo", required = false) @NotBlank String casoCodigo) {
        return pruebasService.consultarCulpabilidad(casoCodigo);
    }

    @GetMapping("/pruebas-culpabilidad/{id}")
    public PruebaCulpabilidadDTO consultarCulpabilidadPorId(@PathVariable Long id) {
        return pruebasService.consultarCulpabilidadPorId(id);
    }
}
