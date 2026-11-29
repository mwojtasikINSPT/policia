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
import lombok.NoArgsConstructor;

import prog2.policia_backend.enums.MotivoBajaEntidadBancaria;

//Cada EB tiene varias sucursales
@Entity
@Getter
@NoArgsConstructor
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
        this.nombre = nombre;
        this.domicilioCentral = domicilioCentral;
    }

    public List<Sucursal> getSucursales() {
        return Collections.unmodifiableList(sucursales);
    }

    public void darDeBaja(MotivoBajaEntidadBancaria motivo) {
        this.activo = false;
        this.motivoBaja = motivo;
    }

    public void reactivar() {
        this.activo = true;
        this.motivoBaja = null;
    }

    public void cambiarNombre(String nombre) {
        this.nombre = nombre;
    }

    public void cambiarDomicilioCentral(String domicilio) {
        this.domicilioCentral = domicilio;
    }

    public void asignarCodigo(String codigo) {
        this.codigo = codigo;
    }
}
