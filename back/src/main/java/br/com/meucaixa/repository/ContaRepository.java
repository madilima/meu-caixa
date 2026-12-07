package br.com.meucaixa.repository;

import br.com.meucaixa.domain.Conta;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ContaRepository extends JpaRepository<Conta, Long> {

    /**
     * SELECT ... FOR UPDATE: trava a linha da conta até o fim da transação.
     * Duas operações na mesma conta (ex.: dois Pix ao mesmo tempo) passam a
     * acontecer uma depois da outra, e a segunda já enxerga o saldo atualizado.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Conta c WHERE c.id = :id")
    Optional<Conta> buscarParaAtualizar(@Param("id") Long id);

    /** JOIN FETCH traz o titular na mesma consulta (sem uma consulta extra por conta). */
    @Query("""
            SELECT c FROM Conta c
            JOIN FETCH c.titular t
            WHERE (:clienteId IS NULL OR t.id = :clienteId)
            ORDER BY t.nome, c.id
            """)
    List<Conta> listar(@Param("clienteId") Long clienteId);

    /** Só o id: a conta em si é carregada depois, já travada (ver buscarParaAtualizar). */
    @Query("SELECT c.id FROM Conta c WHERE c.agencia = :agencia AND c.numero = :numero")
    Optional<Long> buscarId(@Param("agencia") String agencia, @Param("numero") String numero);

    /** Próximo número de conta, vindo de uma sequence do banco (não repete nem com acessos simultâneos). */
    @Query(value = "SELECT nextval('conta_numero_seq')", nativeQuery = true)
    long proximoNumero();
}
