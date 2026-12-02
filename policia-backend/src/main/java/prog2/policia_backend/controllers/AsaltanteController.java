package prog2.policia_backend.controllers;

import jakarta.validation.Valid;
import prog2.policia_backend.DTOs.AsignacionAbogadoDTO;
import prog2.policia_backend.DTOs.ResultadoAsignacionAbogadoDTO;
import java.util.List;

import jakarta.validation.groups.Default;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import prog2.policia_backend.DTOs.AsaltanteDTO;
import prog2.policia_backend.DTOs.AsaltoDTO;
import prog2.policia_backend.services.AsaltanteService;
import prog2.policia_backend.DTOs.CasoJudicialDTO;
import prog2.policia_backend.services.AsaltoService;
import prog2.policia_backend.services.CasoJudicialService;
import prog2.policia_backend.validations.OnCreate;
import prog2.policia_backend.validations.OnUpdate;

@RestController
@RequestMapping("/api/asaltantes")
@RequiredArgsConstructor
public class AsaltanteController {

    private final AsaltanteService asaltanteService;
    private final CasoJudicialService casoJudicialService;
    private final AsaltoService asaltoService;

    @GetMapping
    public ResponseEntity<List<AsaltanteDTO>> listar() {
        return ResponseEntity.ok(asaltanteService.listar(null));
    }

    @GetMapping("/{codigo}")
    public ResponseEntity<AsaltanteDTO> buscarPorCodigo(@PathVariable String codigo) {
        return ResponseEntity.ok(asaltanteService.buscarPorCodigo(codigo));
    }

    @GetMapping("/{codigo}/casos-judiciales")
    public ResponseEntity<List<CasoJudicialDTO>> listarCasosJudiciales(@PathVariable String codigo) {
        return ResponseEntity.ok(casoJudicialService.listarPorAsaltante(codigo));
    }

    @GetMapping("/{codigo}/asaltos")
    public ResponseEntity<List<AsaltoDTO>> listarAsaltos(@PathVariable String codigo) {
        return ResponseEntity.ok(asaltoService.listarPorAsaltante(codigo));
    }

    @PostMapping
    public ResponseEntity<AsaltanteDTO> guardar(@Validated({OnCreate.class, Default.class}) @RequestBody AsaltanteDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(asaltanteService.guardar(dto));
    }

    @PutMapping("/{codigo}")
    public ResponseEntity<AsaltanteDTO> actualizar(@PathVariable String codigo, @Validated({OnUpdate.class, Default.class}) @RequestBody AsaltanteDTO dto) {
        return ResponseEntity.ok(asaltanteService.actualizar(codigo, dto));
    }

    @PatchMapping("/{codigo}/baja")
    public ResponseEntity<Void> eliminar(@PathVariable String codigo, @RequestBody AsaltanteDTO dto) {
        asaltanteService.eliminar(codigo, dto);
        return ResponseEntity.noContent().build();
    }


    @PutMapping("/{codigo}/abogado-defensor")
    public ResultadoAsignacionAbogadoDTO asignarAbogado(@PathVariable String codigo,
            @Valid @RequestBody AsignacionAbogadoDTO dto) {
        return asaltanteService.asignarAbogadoDefensor(codigo, dto.getAbogadoCodigo());
    }

    @DeleteMapping("/{codigo}/abogado-defensor")
    public ResultadoAsignacionAbogadoDTO desvincularAbogado(@PathVariable String codigo) {
        return asaltanteService.desvincularAbogadoDefensor(codigo);
    }
}
