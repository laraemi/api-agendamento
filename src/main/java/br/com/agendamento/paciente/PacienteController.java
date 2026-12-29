package br.com.agendamento.paciente;

import br.com.agendamento.comum.NaoEncontradoException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pacientes")
class PacienteController {

    record NovoPaciente(
            @NotBlank(message = "Informe o nome.")
            @Size(max = 100, message = "Use até 100 caracteres.")
            String nome,
            @NotBlank(message = "Informe o e-mail.")
            @Email(message = "Informe um e-mail válido.")
            @Size(max = 150, message = "Use até 150 caracteres.")
            String email) {
    }

    record PacienteResposta(Long id, String nome, String email) {
        PacienteResposta(Paciente paciente) {
            this(paciente.getId(), paciente.getNome(), paciente.getEmail());
        }
    }

    private final PacienteRepository pacientes;

    PacienteController(PacienteRepository pacientes) {
        this.pacientes = pacientes;
    }

    @PostMapping
    ResponseEntity<PacienteResposta> cadastrar(@Valid @RequestBody NovoPaciente novo) {
        Paciente paciente = pacientes.save(new Paciente(novo.nome(), novo.email()));
        return ResponseEntity.created(URI.create("/api/pacientes/" + paciente.getId()))
                .body(new PacienteResposta(paciente));
    }

    @GetMapping
    List<PacienteResposta> listar() {
        return pacientes.findAllByOrderByNome().stream().map(PacienteResposta::new).toList();
    }

    @GetMapping("/{id}")
    PacienteResposta buscar(@PathVariable Long id) {
        return pacientes.findById(id).map(PacienteResposta::new)
                .orElseThrow(() -> new NaoEncontradoException("Não há paciente com o id " + id + "."));
    }
}
