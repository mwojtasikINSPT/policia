package prog2.policia_backend.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;

import lombok.Getter;
import lombok.NoArgsConstructor;

import prog2.policia_backend.exceptions.OperacionNoPermitidaException;
import prog2.policia_backend.exceptions.RolAbogadoInvalidoException;
import prog2.policia_backend.enums.MotivoBajaPersona;
import prog2.policia_backend.exceptions.AbogadoInactivoException;
import prog2.policia_backend.exceptions.MotivoBajaAsaltanteInvalidoException;
import prog2.policia_backend.exceptions.MotivoBajaObligatorioException;
import prog2.policia_backend.exceptions.PersonaInactivaException;
import prog2.policia_backend.exceptions.PersonaYaInactivaException;

@Entity
@Getter
@NoArgsConstructor
public class Asaltante extends EntidadAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nombre;

    @ManyToOne
    private Banda banda;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "abogado_defensor_id")
    private Usuario abogadoDefensor;
    @Column(unique = true)
    private String codigo;
    private boolean activo = true;

    @Enumerated(EnumType.STRING)
    private MotivoBajaPersona motivoBaja;

    public Asaltante(String nombre, Banda banda) {
        cambiarNombre(nombre);
        cambiarBanda(banda);
    }

    public void asignarCodigo(String codigo) {
        this.codigo = codigo;
    }

    public void cambiarNombre(String nombre) {
        this.nombre = nombre;
    }

    public void cambiarBanda(Banda banda) {
        this.banda = banda;
    }

    public void quitarDeBanda() {
        this.banda = null;
    }

    public void validarActivo() {
        if (!activo) {
            throw new PersonaInactivaException();
        }
    }

    public void validarPuedeDarseDeBaja(MotivoBajaPersona motivo) {
        if (!activo) {
            throw new PersonaYaInactivaException();
        }
        if (motivo == null) {
            throw new MotivoBajaObligatorioException();
        }
        if (motivo != MotivoBajaPersona.FALLECIMIENTO) {
            throw new MotivoBajaAsaltanteInvalidoException();
        }
    }

    public void darDeBaja(MotivoBajaPersona motivo) {
        validarPuedeDarseDeBaja(motivo);
        this.activo = false;
        this.motivoBaja = motivo;
    }

    public void asignarAbogadoDefensor(Usuario abogado) {
        if (abogado == null) {
            throw new OperacionNoPermitidaException("El abogado defensor es obligatorio para asignarlo.");
        }
        if (abogado.getRol() == null || !abogado.getRol().isHabilitadoParaDefensa()
                || !Boolean.TRUE.equals(abogado.getRol().getActivo())) {
            throw new RolAbogadoInvalidoException();
        }
        if (!abogado.isActivo()) {
            throw new AbogadoInactivoException();
        }
        this.abogadoDefensor = abogado;
    }

    public void desvincularAbogadoDefensor() {
        this.abogadoDefensor = null;
    }
}
