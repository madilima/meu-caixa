package br.com.meucaixa.service;

import br.com.meucaixa.controller.request.CadastrarChaveRequest;
import br.com.meucaixa.controller.request.PixRequest;
import br.com.meucaixa.controller.response.ChavePixResponse;
import br.com.meucaixa.controller.response.ComprovanteResponse;
import br.com.meucaixa.controller.response.ConsultaChaveResponse;
import br.com.meucaixa.domain.Categoria;
import br.com.meucaixa.domain.ChavePix;
import br.com.meucaixa.domain.Conta;
import br.com.meucaixa.domain.MeioTransferencia;
import br.com.meucaixa.domain.RegrasPix;
import br.com.meucaixa.domain.TipoChavePix;
import br.com.meucaixa.domain.TipoLancamento;
import br.com.meucaixa.domain.Transferencia;
import br.com.meucaixa.exception.ConflitoException;
import br.com.meucaixa.exception.RecursoNaoEncontradoException;
import br.com.meucaixa.mapper.ChavePixMapper;
import br.com.meucaixa.mapper.LancamentoMapper;
import br.com.meucaixa.repository.ChavePixRepository;
import br.com.meucaixa.repository.ContaRepository;
import br.com.meucaixa.repository.LancamentoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class PixService {

    private final ChavePixRepository chavePixRepository;
    private final ContaRepository contaRepository;
    private final LancamentoRepository lancamentoRepository;
    private final CarregadorDeContas carregadorDeContas;
    private final Clock clock;

    @Transactional
    public ChavePixResponse cadastrarChave(CadastrarChaveRequest request) {
        Conta conta = contaRepository.findById(request.contaId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Conta não encontrada"));

        RegrasPix.validarNovaChave(chavePixRepository.countByContaId(conta.getId()));

        // O construtor normaliza e valida conforme o tipo (CPF do titular, e-mail, telefone...).
        ChavePix chave = new ChavePix(conta, request.tipo(), request.valor(), LocalDateTime.now(clock));
        if (chavePixRepository.existsByValor(chave.getValor())) {
            throw new ConflitoException("A chave " + chave.getValor() + " já está cadastrada");
        }

        return ChavePixMapper.toResponse(chavePixRepository.save(chave));
    }

    @Transactional(readOnly = true)
    public List<ChavePixResponse> listarChaves(Long clienteId) {
        return chavePixRepository.listar(clienteId).stream()
                .map(ChavePixMapper::toResponse)
                .toList();
    }

    @Transactional
    public void excluirChave(Long id) {
        ChavePix chave = chavePixRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Chave Pix não encontrada"));
        chavePixRepository.delete(chave);
    }

    /** Antes de enviar, o app mostra para quem vai o dinheiro (nome e CPF mascarado). */
    @Transactional(readOnly = true)
    public ConsultaChaveResponse consultar(String chave) {
        return ChavePixMapper.toConsulta(buscarChave(chave));
    }

    /**
     * Envia o Pix: confere os limites (noturno e diário), debita a origem e
     * credita o destino na mesma transação, com as duas contas travadas.
     */
    @Transactional
    public ComprovanteResponse enviar(PixRequest request) {
        Long destinoId = buscarChave(request.chave()).getConta().getId();
        CarregadorDeContas.Par contas = carregadorDeContas.travarPar(request.contaOrigemId(), destinoId);
        LocalDateTime agora = LocalDateTime.now(clock);

        LocalDate hoje = agora.toLocalDate();
        BigDecimal enviadoHoje = lancamentoRepository.somaEnviada(request.contaOrigemId(),
                TipoLancamento.PIX_ENVIADO, Categoria.TRANSFERENCIA,
                hoje.atStartOfDay(), hoje.plusDays(1).atStartOfDay());
        RegrasPix.validarEnvio(contas.origem(), contas.destino(), request.valor(), enviadoHoje, agora);

        Transferencia pix = contas.origem().transferirPara(contas.destino(), request.valor(),
                MeioTransferencia.PIX, request.descricao(), request.categoria(), agora);

        lancamentoRepository.save(pix.debito());
        lancamentoRepository.save(pix.credito());
        return LancamentoMapper.toComprovante(pix);
    }

    private ChavePix buscarChave(String texto) {
        return chavePixRepository.buscarPorValores(formasPossiveis(texto)).stream()
                .findFirst()
                .orElseThrow(() -> new RecursoNaoEncontradoException("Chave Pix não encontrada"));
    }

    /**
     * Quem digita a chave não diz o tipo: "(51) 99999-8888", "Ana@Email.com" ou
     * "529.982.247-25". Geramos a forma normalizada de cada tipo e procuramos
     * todas de uma vez.
     */
    static Set<String> formasPossiveis(String texto) {
        String digitado = texto.trim();
        Set<String> formas = new LinkedHashSet<>();
        formas.add(digitado);
        formas.add(digitado.toLowerCase());
        formas.add(TipoChavePix.CPF.normalizar(digitado));
        formas.add(TipoChavePix.EMAIL.normalizar(digitado));
        formas.add(TipoChavePix.TELEFONE.normalizar(digitado));
        formas.remove("");
        return formas;
    }
}
