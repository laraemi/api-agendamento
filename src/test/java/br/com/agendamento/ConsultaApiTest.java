package br.com.agendamento;

import br.com.agendamento.horario.Horario;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ConsultaApiTest extends BaseDeTeste {

    @Test
    void marcaConsultaEmHorarioLivre() throws Exception {
        marcar(ana, horario(clinica, NOVE_HORAS))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.situacao").value("AGENDADA"))
                .andExpect(jsonPath("$.paciente").value("Ana Teste"))
                .andExpect(jsonPath("$.profissional").value("Dra. Clínica"))
                .andExpect(jsonPath("$.inicio").value("2027-03-01T09:00:00"))
                .andExpect(jsonPath("$.fim").value("2027-03-01T09:30:00"));
    }

    @Test
    void recusaSegundaConsultaNoMesmoHorario() throws Exception {
        Horario nove = horario(clinica, NOVE_HORAS);
        marcar(ana, nove).andExpect(status().isCreated());

        marcar(bruno, nove)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Este horário já está ocupado por outra consulta."));
        assertThat(consultas.count()).isEqualTo(1);
    }

    @Test
    void recusaPacienteEmDoisProfissionaisAoMesmoTempo() throws Exception {
        marcar(ana, horario(clinica, NOVE_HORAS)).andExpect(status().isCreated());

        marcar(ana, horario(dentista, NOVE_HORAS))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail")
                        .value("Este paciente já tem uma consulta marcada neste mesmo horário."));
    }

    @Test
    void aceitaPacientesDiferentesComProfissionaisDiferentesNoMesmoInicio() throws Exception {
        marcar(ana, horario(clinica, NOVE_HORAS)).andExpect(status().isCreated());
        marcar(bruno, horario(dentista, NOVE_HORAS)).andExpect(status().isCreated());
    }

    @Test
    void aceitaHorariosSeguidosParaOMesmoPaciente() throws Exception {
        marcar(ana, horario(clinica, NOVE_HORAS)).andExpect(status().isCreated());
        marcar(ana, horario(clinica, NOVE_HORAS.plusMinutes(30))).andExpect(status().isCreated());
    }

    @Test
    void cancelamentoLiberaOHorarioEGuardaOHistorico() throws Exception {
        Horario nove = horario(clinica, NOVE_HORAS);
        Long id = agendamento.marcar(ana.getId(), nove.getId());

        enviar("/api/consultas/" + id + "/cancelamento", "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("CANCELADA"));
        marcar(bruno, nove).andExpect(status().isCreated());

        abrir("/api/consultas?data=2027-03-01")
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].situacao").value("CANCELADA"))
                .andExpect(jsonPath("$[1].situacao").value("AGENDADA"));
    }

    @Test
    void mesmoHorarioPodeSerCanceladoMaisDeUmaVez() throws Exception {
        Horario nove = horario(clinica, NOVE_HORAS);
        for (int vez = 0; vez < 2; vez++) {
            Long id = agendamento.marcar(ana.getId(), nove.getId());
            enviar("/api/consultas/" + id + "/cancelamento", "").andExpect(status().isOk());
        }
        assertThat(consultas.count()).isEqualTo(2);
    }

    @Test
    void recusaCancelarDuasVezesAMesmaConsulta() throws Exception {
        Long id = agendamento.marcar(ana.getId(), horario(clinica, NOVE_HORAS).getId());
        enviar("/api/consultas/" + id + "/cancelamento", "").andExpect(status().isOk());

        enviar("/api/consultas/" + id + "/cancelamento", "")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Esta consulta já foi cancelada."));
    }

    @Test
    void recusaHorarioQueJaPassouOuEstaComecandoAgora() throws Exception {
        marcar(ana, horario(clinica, NOVE_HORAS.minusHours(2))).andExpect(status().isConflict());
        marcar(ana, horario(clinica, NOVE_HORAS.minusHours(1)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Este horário já passou."));
    }

    @Test
    void avisaQuandoPacienteHorarioOuConsultaNaoExistem() throws Exception {
        Horario nove = horario(clinica, NOVE_HORAS);
        enviar("/api/consultas", "{\"pacienteId\": 999999, \"horarioId\": %d}".formatted(nove.getId()))
                .andExpect(status().isNotFound());
        enviar("/api/consultas", "{\"pacienteId\": %d, \"horarioId\": 999999}".formatted(ana.getId()))
                .andExpect(status().isNotFound());
        abrir("/api/consultas/999999").andExpect(status().isNotFound());
        enviar("/api/consultas/999999/cancelamento", "").andExpect(status().isNotFound());
    }

    @Test
    void exigePacienteEHorario() throws Exception {
        enviar("/api/consultas", "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.pacienteId").value("Informe o paciente."))
                .andExpect(jsonPath("$.campos.horarioId").value("Informe o horário."));
    }
}
