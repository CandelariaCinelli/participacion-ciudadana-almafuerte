package com.almavota.repository;

import com.almavota.AlmaVotaApplication;
import com.almavota.entity.Administrador;
import com.almavota.entity.Ciudadano;
import com.almavota.entity.Propuesta;
import com.almavota.entity.Participacion;
import com.almavota.enums.TipoCategoria;
import com.almavota.enums.TipoEstado;
import com.almavota.enums.TipoRol;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@ContextConfiguration(classes = AlmaVotaApplication.class)
class ConsultasRepositoryTest {
    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private CiudadanoRepository ciudadanoRepository;

    @Autowired
    private PropuestaRepository propuestaRepository;

    @Autowired
    private ParticipacionRepository participacionRepository;

    @Test
    void buscaUsuariosPorCorreoEnLaJerarquiaDeRoles() {
        Administrador admin = new Administrador();
        admin.setNombre("Admin QA");
        admin.setEmail("admin-repository@example.test");
        admin.setPassword("hash");
        admin.setRol(TipoRol.ADMINISTRADOR);
        usuarioRepository.saveAndFlush(admin);

        assertThat(usuarioRepository.findByEmail(admin.getEmail()))
                .isPresent()
                .get()
                .extracting(usuario -> usuario.getRol())
                .isEqualTo(TipoRol.ADMINISTRADOR);
    }

    @Test
    void detectaSiElCiudadanoYaRegistroUnaParticipacionEnLaPropuesta() {
        Ciudadano ciudadano = new Ciudadano();
        ciudadano.setNombre("Ciudadano QA");
        ciudadano.setEmail("ciudadano-repository@example.test");
        ciudadano.setDni("12345678");
        ciudadano.setPassword("hash");
        ciudadano.setRol(TipoRol.CIUDADANO);
        ciudadanoRepository.saveAndFlush(ciudadano);

        Propuesta propuesta = new Propuesta();
        propuesta.setTitulo("Propuesta de prueba");
        propuesta.setDescripcion("Descripción de prueba");
        propuesta.setFechaCreacion(LocalDate.now());
        propuesta.setEstado(TipoEstado.EN_PROGRESO);
        propuesta.setCategoria(TipoCategoria.GENERAL);
        propuestaRepository.saveAndFlush(propuesta);

        assertThat(participacionRepository.existsByCiudadano_IdUsuarioAndPropuesta_IdPropuesta(
                ciudadano.getIdUsuario(), propuesta.getIdPropuesta())).isFalse();

        Participacion participacion = new Participacion();
        participacion.setCiudadano(ciudadano);
        participacion.setPropuesta(propuesta);
        participacionRepository.saveAndFlush(participacion);

        assertThat(participacionRepository.existsByCiudadano_IdUsuarioAndPropuesta_IdPropuesta(
                ciudadano.getIdUsuario(), propuesta.getIdPropuesta())).isTrue();
    }
}
