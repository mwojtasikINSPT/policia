package prog2.policia_backend.controllers;

import prog2.policia_backend.DTOs.ProfesionalDisponibleDTO;
import prog2.policia_backend.services.AsaltanteService;
import prog2.policia_backend.services.CasoJudicialService;
import java.util.List;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import prog2.policia_backend.DTOs.CambioPasswordDTO;
import prog2.policia_backend.DTOs.RestablecerPasswordDTO;
import prog2.policia_backend.DTOs.UsuarioDTO;
import prog2.policia_backend.enums.MotivoBajaPersona;
import prog2.policia_backend.DTOs.ResultadoBajaUsuarioDTO;
import prog2.policia_backend.services.UsuarioService;
import prog2.policia_backend.validations.OnCreate;
import prog2.policia_backend.validations.OnUpdate;

@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final AsaltanteService asaltanteService;
    private final CasoJudicialService casoJudicialService;

    @GetMapping
    @PreAuthorize("hasAnyAuthority('LECTURA_USUARIO', 'LECTURA_DATOS_PROPIOS_USUARIO')")
    public ResponseEntity<List<UsuarioDTO>> listar(Authentication authentication) {
        return ResponseEntity.ok(usuarioService.listarAutorizados(null, authentication));
    }

    @GetMapping("/{codigo}")
    @PreAuthorize("hasAnyAuthority('LECTURA_USUARIO', 'LECTURA_DATOS_PROPIOS_USUARIO')")
    public ResponseEntity<UsuarioDTO> buscarPorCodigo(@PathVariable String codigo, Authentication authentication) {
        return ResponseEntity.ok(usuarioService.buscarPorCodigoAutorizado(codigo, authentication));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('ESCRITURA_USUARIO')")
    public ResponseEntity<UsuarioDTO> guardar(@Validated(OnCreate.class) @RequestBody UsuarioDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarioService.guardar(dto));
    }

    @PutMapping("/{codigo}")
    @PreAuthorize("hasAuthority('ESCRITURA_USUARIO')")
    public ResponseEntity<UsuarioDTO> actualizar(@PathVariable String codigo, @Validated(OnUpdate.class) @RequestBody UsuarioDTO dto) {
        return ResponseEntity.ok(usuarioService.actualizar(codigo, dto));
    }

    @PatchMapping("/{codigo}/baja")
    @PreAuthorize("hasAuthority('ESCRITURA_USUARIO')")
    public ResponseEntity<ResultadoBajaUsuarioDTO> eliminar(@PathVariable String codigo, @RequestBody UsuarioDTO dto) {
        return ResponseEntity.ok(usuarioService.eliminar(codigo, dto));
    }

    @PatchMapping("/password")
    public ResponseEntity<Void> cambiarPassword(@Valid @RequestBody CambioPasswordDTO dto) {
        usuarioService.cambiarPassword(dto);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{codigo}/password")
    @PreAuthorize("hasAuthority('ESCRITURA_USUARIO')")
    public ResponseEntity<Void> restablecerPassword(@PathVariable String codigo, @Valid @RequestBody RestablecerPasswordDTO dto) {
        usuarioService.restablecerPassword(codigo, dto);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{codigo}/reactivar")
    @PreAuthorize("hasAuthority('ESCRITURA_USUARIO')")
    public ResponseEntity<UsuarioDTO> reactivar(@PathVariable String codigo) {
        return ResponseEntity.ok(usuarioService.reactivar(codigo));
    }

    @GetMapping("/mis-permisos")
    public ResponseEntity<List<String>> obtenerMisPermisos(Authentication authentication) {
        List<String> permisos = new java.util.ArrayList<>();

        for (GrantedAuthority autoridad : authentication.getAuthorities()) {
            permisos.add(autoridad.getAuthority());
        }

        return ResponseEntity.ok(permisos);
    }

    @GetMapping("/mi-perfil")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<UsuarioDTO> obtenerMiPerfil(Authentication authentication) {
        return ResponseEntity.ok(usuarioService.buscarPorCodigo(authentication.getName()));
    }

    @GetMapping("/motivos-baja")
    public ResponseEntity<List<MotivoBajaPersona>> listarMotivosBaja() {
        return ResponseEntity.ok(List.of(MotivoBajaPersona.values()));
    }

    @GetMapping("/abogados-disponibles")
    public List<ProfesionalDisponibleDTO> listarAbogadosDisponibles() {
        return asaltanteService.listarAbogadosDisponibles();
    }

    @GetMapping("/fiscales-disponibles")
    public List<ProfesionalDisponibleDTO> listarFiscalesDisponibles() {
        return casoJudicialService.listarFiscalesDisponibles();
    }
}
