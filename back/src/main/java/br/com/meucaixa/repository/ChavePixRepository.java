package br.com.meucaixa.repository;

import br.com.meucaixa.domain.ChavePix;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface ChavePixRepository extends JpaRepository<ChavePix, Long> {

    boolean existsByValor(String valor);

    // "ContaId" navega pelo relacionamento: WHERE conta.id = ?
    int countByContaId(Long contaId);

    List<ChavePix> findByContaId(Long contaId);

    /** Procura a chave entre as formas possíveis do texto digitado (ver PixService.consultar). */
    @Query("""
            SELECT ch FROM ChavePix ch
            JOIN FETCH ch.conta c
            JOIN FETCH c.titular
            WHERE ch.valor IN :candidatos
            """)
    List<ChavePix> buscarPorValores(@Param("candidatos") Collection<String> candidatos);

    @Query("""
            SELECT ch FROM ChavePix ch
            JOIN FETCH ch.conta c
            WHERE (:clienteId IS NULL OR c.titular.id = :clienteId)
            ORDER BY c.id, ch.dataCriacao
            """)
    List<ChavePix> listar(@Param("clienteId") Long clienteId);
}
