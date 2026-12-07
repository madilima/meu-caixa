package br.com.meucaixa.repository;

import br.com.meucaixa.domain.Investimento;
import br.com.meucaixa.domain.StatusInvestimento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface InvestimentoRepository extends JpaRepository<Investimento, Long> {

    boolean existsByContaIdAndStatus(Long contaId, StatusInvestimento status);

    @Query("""
            SELECT i FROM Investimento i
            JOIN FETCH i.conta c
            WHERE (:clienteId IS NULL OR c.titular.id = :clienteId)
              AND (:status IS NULL OR i.status = :status)
            ORDER BY i.status, i.dataAplicacao DESC, i.id DESC
            """)
    List<Investimento> listar(@Param("clienteId") Long clienteId, @Param("status") StatusInvestimento status);
}
