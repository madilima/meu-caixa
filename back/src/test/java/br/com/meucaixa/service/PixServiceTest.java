package br.com.meucaixa.service;

import br.com.meucaixa.controller.request.CadastrarChaveRequest;
import br.com.meucaixa.controller.request.PixRequest;
import br.com.meucaixa.domain.Categoria;
import br.com.meucaixa.domain.ChavePix;
import br.com.meucaixa.domain.Cliente;
import br.com.meucaixa.domain.Conta;
import br.com.meucaixa.domain.TipoChavePix;
import br.com.meucaixa.domain.TipoLancamento;
import br.com.meucaixa.exception.ConflitoException;
import br.com.meucaixa.exception.RecursoNaoEncontradoException;
import br.com.meucaixa.exception.RegraNegocioException;
import br.com.meucaixa.repository.ChavePixRepository;
import br.com.meucaixa.repository.ContaRepository;
import br.com.meucaixa.repository.LancamentoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PixServiceTest {

    @Mock
    private ChavePixRepository chavePixRepository;
    @Mock
    private ContaRepository contaRepository;
    @Mock
    private LancamentoRepository lancamentoRepository;
    @Mock
    private CarregadorDeContas carregadorDeContas;

    private PixService pixService;

    private Conta contaDaAna;
    private Conta contaDoBruno;

    @BeforeEach
    void setUp() {
        pixService = new PixService(chavePixRepository, contaRepository, lancamentoRepository,
                carregadorDeContas, Dados.RELOGIO);
        contaDaAna = Dados.corrente(1L, Dados.ana(), "6000.00");
        contaDoBruno = Dados.corrente(3L, Dados.bruno(), "0");
    }

    @Test
    void enviaPixQuandoEstaDentroDoLimiteDiario() {
        prepararChaveDoBruno();
        when(lancamentoRepository.somaEnviada(eq(1L), eq(TipoLancamento.PIX_ENVIADO), eq(Categoria.TRANSFERENCIA),
                any(), any())).thenReturn(new BigDecimal("4000.00"));

        var comprovante = pixService.enviar(pix("1000.00"));

        assertThat(comprovante.destinoNome()).isEqualTo("Bruno Carvalho");
        assertThat(contaDoBruno.getSaldo()).isEqualByComparingTo("1000.00");
        verify(lancamentoRepository, times(2)).save(any());
    }

    @Test
    void recusaPixQueEstouraOLimiteDiarioSemMexerNosSaldos() {
        prepararChaveDoBruno();
        when(lancamentoRepository.somaEnviada(eq(1L), eq(TipoLancamento.PIX_ENVIADO), eq(Categoria.TRANSFERENCIA),
                any(), any())).thenReturn(new BigDecimal("4000.00"));

        assertThatThrownBy(() -> pixService.enviar(pix("1000.01")))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("Limite diário");
        assertThat(contaDaAna.getSaldo()).isEqualByComparingTo("6000.00");
        verify(lancamentoRepository, never()).save(any());
    }

    @Test
    void chaveInexistenteVira404() {
        when(chavePixRepository.buscarPorValores(anyCollection())).thenReturn(List.of());

        assertThatThrownBy(() -> pixService.consultar("ninguem@email.com"))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessage("Chave Pix não encontrada");
    }

    @Test
    void consultaMostraONomeEOCpfMascarado() {
        prepararChaveDoBruno();

        var consulta = pixService.consultar("Bruno@Email.com");

        assertThat(consulta.titularNome()).isEqualTo("Bruno Carvalho");
        assertThat(consulta.titularCpf()).isEqualTo("***.444.777-**");
    }

    @Test
    void geraAsFormasPossiveisDoTextoDigitado() {
        assertThat(PixService.formasPossiveis("(51) 98888-7777"))
                .contains("+5551988887777", "51988887777");
        assertThat(PixService.formasPossiveis(" Ana@Email.com "))
                .contains("ana@email.com")
                .doesNotContain("");
        assertThat(PixService.formasPossiveis("529.982.247-25")).contains("52998224725");
    }

    @Test
    void naoCadastraChaveRepetida() {
        when(contaRepository.findById(1L)).thenReturn(Optional.of(contaDaAna));
        when(chavePixRepository.countByContaId(1L)).thenReturn(1);
        when(chavePixRepository.existsByValor("ana@email.com")).thenReturn(true);

        assertThatThrownBy(() -> pixService.cadastrarChave(
                new CadastrarChaveRequest(1L, TipoChavePix.EMAIL, "ANA@email.com")))
                .isInstanceOf(ConflitoException.class);
        verify(chavePixRepository, never()).save(any());
    }

    @Test
    void naoCadastraSextaChave() {
        when(contaRepository.findById(1L)).thenReturn(Optional.of(contaDaAna));
        when(chavePixRepository.countByContaId(1L)).thenReturn(5);

        assertThatThrownBy(() -> pixService.cadastrarChave(
                new CadastrarChaveRequest(1L, TipoChavePix.ALEATORIA, null)))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("5 chaves");
    }

    private void prepararChaveDoBruno() {
        Cliente bruno = contaDoBruno.getTitular();
        ChavePix chave = new ChavePix(contaDoBruno, TipoChavePix.EMAIL, bruno.getEmail(), Dados.AGORA);
        when(chavePixRepository.buscarPorValores(anyCollection())).thenReturn(List.of(chave));
        lenient().when(carregadorDeContas.travarPar(1L, 3L))
                .thenReturn(new CarregadorDeContas.Par(contaDaAna, contaDoBruno));
    }

    private static PixRequest pix(String valor) {
        return new PixRequest(1L, "bruno@email.com", new BigDecimal(valor), "Aluguel", Categoria.MORADIA);
    }
}
