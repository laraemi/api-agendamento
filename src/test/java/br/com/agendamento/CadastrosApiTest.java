package br.com.agendamento;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CadastrosApiTest extends BaseDeTeste {

    private ResultActions abrirHorario(String inicio) throws Exception {
        return enviar("/api/horarios",
                "{\"profissionalId\": %d, \"inicio\": \"%s\"}".formatted(clinica.getId(), inicio));
    }

    @Test
    void cadastraEBuscaPaciente() throws Exception {
        String local = enviar("/api/pacientes", "{\"nome\": \" Célia Teste \", \"email\": \"Celia@Example.com\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("Célia Teste"))
                .andExpect(jsonPath("$.email").value("celia@example.com"))
                .andReturn().getResponse().getHeader("Location");
        abrir(local).andExpect(status().isOk()).andExpect(jsonPath("$.nome").value("Célia Teste"));
    }

    @Test
    void recusaEmailRepetidoMesmoComMaiusculas() throws Exception {
        enviar("/api/pacientes", "{\"nome\": \"Outra Ana\", \"email\": \"ANA@example.com\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Já existe um paciente com este e-mail."));
    }

    @Test
    void explicaCadaCampoInvalidoDoPaciente() throws Exception {
        enviar("/api/pacientes", "{\"nome\": \"  \", \"email\": \"sem-arroba\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.nome").value("Informe o nome."))
                .andExpect(jsonPath("$.campos.email").value("Informe um e-mail válido."));
    }

    @Test
    void cadastraEListaProfissionais() throws Exception {
        enviar("/api/profissionais", "{\"nome\": \"Dra. Alice\", \"especialidade\": \"Pediatria\"}")
                .andExpect(status().isCreated());
        abrir("/api/profissionais")
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[1].nome").value("Dra. Alice"));
    }

    @Test
    void abreHorarioDeTrintaMinutos() throws Exception {
        abrirHorario("2027-03-01T10:30")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fim").value("2027-03-01T11:00:00"))
                .andExpect(jsonPath("$.livre").value(true));
    }

    @Test
    void recusaHorarioRepetidoDoMesmoProfissional() throws Exception {
        abrirHorario("2027-03-01T10:30").andExpect(status().isCreated());
        abrirHorario("2027-03-01T10:30").andExpect(status().isConflict());
    }

    @ParameterizedTest
    @ValueSource(strings = {"2027-03-01T10:15", "2027-03-01T10:30:01"})
    void recusaInicioQuebrado(String inicio) throws Exception {
        abrirHorario(inicio)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.inicioRedondo")
                        .value("O horário deve começar em ponto ou na meia hora."));
    }

    @Test
    void recusaAbrirHorarioNoPassado() throws Exception {
        abrirHorario("2027-02-28T10:00").andExpect(status().isConflict());
    }

    @Test
    void listaSoODiaPedidoEMostraOQueEstaLivre() throws Exception {
        agendamento.marcar(ana.getId(), horario(clinica, NOVE_HORAS).getId());
        horario(dentista, NOVE_HORAS);
        horario(clinica, NOVE_HORAS.plusDays(1));

        abrir("/api/horarios?data=2027-03-01")
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].livre").value(true))
                .andExpect(jsonPath("$[1].livre").value(false));
        abrir("/api/horarios?data=2027-03-01&apenasLivres=true")
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].profissional").value("Dr. Dentista"));
    }

    @Test
    void respondeEmPortuguesQuandoOFormatoEstaErrado() throws Exception {
        enviar("/api/pacientes", "{nome")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Dados inválidos"));
        abrir("/api/horarios?data=amanha")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("O valor \"amanha\" não está no formato esperado."));
        abrir("/api/horarios")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Informe \"data\" no endereço."));
    }
}
