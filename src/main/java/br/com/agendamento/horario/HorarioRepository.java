package br.com.agendamento.horario;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface HorarioRepository extends JpaRepository<Horario, Long> {

    /** Horários com início a partir de {@code de} e antes de {@code ate}. */
    @Query("""
            select h from Horario h join fetch h.profissional p
            where h.inicio >= :de and h.inicio < :ate
            order by h.inicio, p.nome""")
    List<Horario> doPeriodo(LocalDateTime de, LocalDateTime ate);
}
