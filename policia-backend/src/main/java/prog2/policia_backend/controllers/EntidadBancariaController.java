package prog2.policia_backend.controllers;

import java.util.List;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.validation.annotation.Validated;

import prog2.policia_backend.DTOs.EntidadBancariaDTO;
import prog2.policia_backend.DTOs.SucursalDTO;
import prog2.policia_backend.enums.MotivoBajaEntidadBancaria;
import prog2.policia_backend.services.EntidadBancariaService;
import prog2.policia_backend.services.SucursalService;
import prog2.policia_backend.validations.OnCreate;
import prog2.policia_backend.validations.OnUpdate;
import jakarta.validation.groups.Default;

@RestController
@RequestMapping("/api/entidades-bancarias")
@RequiredArgsConstructor
public class EntidadBancariaController {

    private final EntidadBancariaService entidadBancariaService;
    private final SucursalService sucursalService;

    @GetMapping
    public ResponseEntity<List<EntidadBancariaDTO>> listar() {
        return ResponseEntity.ok(entidadBancariaService.listar(null));
    }

    @GetMapping("/{codigo}")
    public ResponseEntity<EntidadBancariaDTO> buscarPorCodigo(@PathVariable String codigo) {
        return ResponseEntity.ok(entidadBancariaService.buscarPorCodigo(codigo));
    }

    @GetMapping("/{codigo}/sucursales")
    public ResponseEntity<List<SucursalDTO>> listarSucursales(@PathVariable String codigo) {
        return ResponseEntity.ok(sucursalService.listarPorEntidadBancaria(codigo));
    }

    @PostMapping
    public ResponseEntity<EntidadBancariaDTO> guardar(@Validated(OnCreate.class) @RequestBody EntidadBancariaDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(entidadBancariaService.guardar(dto));
    }

    @PutMapping("/{codigo}")
    public ResponseEntity<EntidadBancariaDTO> actualizar(@PathVariable String codigo, @Validated({OnUpdate.class, Default.class}) @RequestBody EntidadBancariaDTO dto) {
        return ResponseEntity.ok(entidadBancariaService.actualizar(codigo, dto));
    }

    @PatchMapping("/{codigo}/baja")
    public ResponseEntity<Void> eliminar(@PathVariable String codigo, @RequestBody EntidadBancariaDTO dto) {
        entidadBancariaService.eliminar(codigo, dto);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{codigo}/reactivar")
    public ResponseEntity<EntidadBancariaDTO> reactivar(@PathVariable String codigo) {
        return ResponseEntity.ok(entidadBancariaService.reactivar(codigo));
    }

    @GetMapping("/motivos-baja")
    public ResponseEntity<List<MotivoBajaEntidadBancaria>> listarMotivosBaja() {
        return ResponseEntity.ok(List.of(MotivoBajaEntidadBancaria.values()));
    }
}
