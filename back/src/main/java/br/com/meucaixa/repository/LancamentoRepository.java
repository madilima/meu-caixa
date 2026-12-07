package br.com.meucaixa.repository;

import br.com.meucaixa.domain.Categoria;
import br.com.meucaixa.domain.Lancamento;
import br.com.meucaixa.domain.TipoLancamento;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface LancamentoRepository extends JpaRepository<Lancamento, Long> {

    /** Extrato de uma conta no período [inicio, fim), do mais recente para o mais antigo. */
    @Query("""
            SELECT l FROM Lancamento l
            JOIN FETCH l.conta
            WHERE l.conta.id = :contaId AND l.dataHora >= :inicio AND l.dataHora < :fim
            ORDER BY l.dataHora DESC, l.id DESC
            """)
    List<Lancamento> extrato(@Param("contaId") Long contaId,
                             @Param("inicio") LocalDateTime inicio,
                             @Param("fim") LocalDateTime fim);

    /** Lançamentos de todas as contas do cliente no período. */
    @Query("""
            SELECT l FROM Lancamento l
            JOIN FETCH l.conta c
            WHERE c.titular.id = :clienteId AND l.dataHora >= :inicio AND l.dataHora < :fim
            ORDER BY l.dataHora DESC, l.id DESC
            """)
    List<Lancamento> doCliente(@Param("clienteId") Long clienteId,
                               @Param("inicio") LocalDateTime inicio,
                               @Param("fim") LocalDateTime fim);

    /** Os mais recentes do cliente. O Pageable só limita a quantidade (ex.: PageRequest.of(0, 8)). */
    @Query("""
            SELECT l FROM Lancamento l
            JOIN FETCH l.conta c
            WHERE c.titular.id = :clienteId
            ORDER BY l.dataHora DESC, l.id DESC
            """)
    List<Lancamento> ultimosDoCliente(@Param("clienteId") Long clienteId, Pageable quantidade);

    /** Soma por categoria feita no próprio banco (GROUP BY), já do maior para o menor. */
    @Query("""
            SELECT new br.com.meucaixa.repository.TotalPorCategoria(l.categoria, SUM(l.valor))
            FROM Lancamento l
            WHERE l.conta.titular.id = :clienteId
              AND l.dataHora >= :inicio AND l.dataHora < :fim
              AND l.categoria IN :categorias
            GROUP BY l.categoria
            ORDER BY SUM(l.valor) DESC
            """)
    List<TotalPorCategoria> totalPorCategoria(@Param("clienteId") Long clienteId,
                                              @Param("inicio") LocalDateTime inicio,
                                              @Param("fim") LocalDateTime fim,
                                              @Param("categorias") Collection<Categoria> categorias);

    /** Total já enviado por Pix pela conta no período, sem contar o que foi para contas do mesmo titular. */
    @Query("""
            SELECT COALESCE(SUM(l.valor), 0) FROM Lancamento l
            WHERE l.conta.id = :contaId AND l.tipo = :tipo AND l.categoria <> :interna
              AND l.dataHora >= :inicio AND l.dataHora < :fim
            """)
    BigDecimal somaEnviada(@Param("contaId") Long contaId,
                           @Param("tipo") TipoLancamento tipo,
                           @Param("interna") Categoria interna,
                           @Param("inicio") LocalDateTime inicio,
                           @Param("fim") LocalDateTime fim);

    boolean existsByContaId(Long contaId);
}
