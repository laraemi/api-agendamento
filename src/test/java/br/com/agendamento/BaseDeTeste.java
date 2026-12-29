package br.com.agendamento;

import br.com.agendamento.consulta.AgendamentoService;
import br.com.agendamento.consulta.ConsultaRepository;
import br.com.agendamento.horario.Horario;
import br.com.agendamento.horario.HorarioRepository;
import br.com.agendamento.paciente.Paciente;
import br.com.agendamento.paciente.PacienteRepository;
import br.com.agendamento.profissional.Profissional;
import br.com.agendamento.profissional.ProfissionalRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** Sobe a aplicação com um banco limpo por teste e com o relógio parado em 01/03/2027, 8h. */
@SpringBootTest(properties = {
        "app.dados-ficticios=false",
        "spring.datasource.url=jdbc:h2:mem:testes;DB_CLOSE_DELAY=-1"})
@AutoConfigureMockMvc
@Import(BaseDeTeste.RelogioParado.class)
abstract class BaseDeTeste {

    static final LocalDateTime NOVE_HORAS = LocalDateTime.parse("2027-03-01T09:00");

    @TestConfiguration
    static class RelogioParado {
        @Bean
        @Primary
        Clock relogioDeTeste() {
            return Clock.fixed(Instant.parse("2027-03-01T11:00:00Z"), ZoneId.of("America/Sao_Paulo"));
        }
    }

    @Autowired MockMvc http;
    @Autowired PacienteRepository pacientes;
    @Autowired ProfissionalRepository profissionais;
    @Autowired HorarioRepository horarios;
    @Autowired ConsultaRepository consultas;
    @Autowired AgendamentoService agendamento;

    Paciente ana;
    Paciente bruno;
    Profissional clinica;
    Profissional dentista;

    @BeforeEach
    void prepararBanco() {
        consultas.deleteAll();
        horarios.deleteAll();
        profissionais.deleteAll();
        pacientes.deleteAll();
        ana = pacientes.save(new Paciente("Ana Teste", "ana@example.com"));
        bruno = pacientes.save(new Paciente("Bruno Teste", "bruno@example.com"));
        clinica = profissionais.save(new Profissional("Dra. Clínica", "Clínica geral"));
        dentista = profissionais.save(new Profissional("Dr. Dentista", "Odontologia"));
    }

    Horario horario(Profissional profissional, LocalDateTime inicio) {
        return horarios.save(new Horario(profissional, inicio));
    }

    ResultActions enviar(String caminho, String json) throws Exception {
        return http.perform(post(caminho).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    ResultActions abrir(String caminho) throws Exception {
        return http.perform(get(caminho));
    }

    ResultActions marcar(Paciente paciente, Horario horario) throws Exception {
        return enviar("/api/consultas",
                "{\"pacienteId\": %d, \"horarioId\": %d}".formatted(paciente.getId(), horario.getId()));
    }
}
