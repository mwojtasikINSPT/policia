package prog2.policia_backend.models;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Column;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;

import lombok.Getter;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import prog2.policia_backend.enums.MotivoBajaEntidadBancaria;
import prog2.policia_backend.exceptions.EstadoEntidadInvalidoException;
import prog2.policia_backend.exceptions.MotivoBajaInvalidoException;
import prog2.policia_backend.exceptions.OperacionNoPermitidaException;

//Cada EB tiene varias sucursales
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EntidadBancaria extends EntidadAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false, unique = true)
    private String nombre;
    private String domicilioCentral;

    @OneToMany(mappedBy = "entidadBancaria")
    private List<Sucursal> sucursales = new ArrayList<>();
    private boolean activo = true;
    @Column(unique = true)
    private String codigo;

    @Enumerated(EnumType.STRING)
    private MotivoBajaEntidadBancaria motivoBaja;

    public EntidadBancaria(String nombre, String domicilioCentral) {
        cambiarNombre(nombre);
        cambiarDomicilioCentral(domicilioCentral);
    }

    public List<Sucursal> getSucursales() {
        return Collections.unmodifiableList(sucursales);
    }

    public void validarPuedeDarseDeBaja(MotivoBajaEntidadBancaria motivo) {
        if (!activo) {
            throw new EstadoEntidadInvalidoException(
                    "EntidadYaInactivaException",
                    "La entidad ya está inactiva");
        }
        if (motivo == null) {
            throw new MotivoBajaInvalidoException();
        }
    }

    public void darDeBaja(MotivoBajaEntidadBancaria motivo) {
        validarPuedeDarseDeBaja(motivo);
        this.activo = false;
        this.motivoBaja = motivo;
    }

    public void reactivar() {
        if (activo) {
            throw new EstadoEntidadInvalidoException(
                    "EntidadYaActivaException",
                    "La entidad bancaria ya está activa");
        }
        this.activo = true;
        this.motivoBaja = null;
    }

    public void cambiarNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new OperacionNoPermitidaException("El nombre de la entidad bancaria es obligatorio");
        }
        this.nombre = nombre;
    }

    public void cambiarDomicilioCentral(String domicilio) {
        if (domicilio == null || domicilio.isBlank()) {
            throw new OperacionNoPermitidaException("El domicilio central de la entidad bancaria es obligatorio");
        }
        this.domicilioCentral = domicilio;
    }

    public void asignarCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            throw new OperacionNoPermitidaException("El código de la entidad bancaria es obligatorio.");
        }
        if (this.codigo != null && !this.codigo.equals(codigo)) {
            throw new OperacionNoPermitidaException("El código definitivo no puede modificarse.");
        }
        this.codigo = codigo;
    }
}
