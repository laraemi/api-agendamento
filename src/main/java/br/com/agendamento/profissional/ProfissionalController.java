package br.com.agendamento.profissional;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/profissionais")
class ProfissionalController {

    record NovoProfissional(
            @NotBlank(message = "Informe o nome.")
            @Size(max = 100, message = "Use até 100 caracteres.")
            String nome,
            @NotBlank(message = "Informe a especialidade.")
            @Size(max = 60, message = "Use até 60 caracteres.")
            String especialidade) {
    }

    record ProfissionalResposta(Long id, String nome, String especialidade) {
        ProfissionalResposta(Profissional profissional) {
            this(profissional.getId(), profissional.getNome(), profissional.getEspecialidade());
        }
    }

    private final ProfissionalRepository profissionais;

    ProfissionalController(ProfissionalRepository profissionais) {
        this.profissionais = profissionais;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ProfissionalResposta cadastrar(@Valid @RequestBody NovoProfissional novo) {
        return new ProfissionalResposta(
                profissionais.save(new Profissional(novo.nome(), novo.especialidade())));
    }

    @GetMapping
    List<ProfissionalResposta> listar() {
        return profissionais.findAllByOrderByNome().stream().map(ProfissionalResposta::new).toList();
    }
}
