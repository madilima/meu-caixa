# Meu Caixa

Banco digital com controle financeiro: abra contas corrente e poupança, faça depósitos, saques, pagamentos, Pix e transferências, invista com cálculo de rendimento e Imposto de Renda e acompanhe os gastos por categoria em gráficos.

Projeto feito para praticar **programação orientada a objetos**, **regras de negócio no domínio** e **persistência com banco de dados**, com uma API em Spring Boot e um front em Angular.

## Funcionalidades

- **Painel**: patrimônio (contas + investimentos), resultado do mês, gráfico de entradas × saídas dos últimos 6 meses, gastos do mês por categoria e últimas movimentações.
- **Contas e extrato**: abertura de conta corrente (com cheque especial) ou poupança, depósito, saque, pagamento de contas com categoria, alteração de limite, encerramento e extrato por período com o saldo após cada lançamento.
- **Pix e transferências**: Pix pela chave (com a confirmação de quem vai receber, nome e CPF mascarado), transferência por agência e número, comprovante e gestão das chaves Pix (CPF, e-mail, celular e aleatória).
- **Investimentos**: quatro produtos (CDB, Tesouro Selic, LCI e CDB prefixado), simulador, aplicação, carteira com rendimento e IR do dia e resgate.
- **Gastos**: relatório mensal por categoria, comparação com o mês anterior e os maiores gastos do mês.
- **Clientes**: cadastro (com validação de CPF) e troca do cliente acessado no menu lateral.

## Prints

Telas em tema claro, com os dados iniciais (cliente Ana Souza). O tema escuro fica no seletor do menu lateral.

### Painel

![Painel com patrimônio, gráfico de entradas e saídas dos últimos 6 meses, gastos do mês por categoria, contas e últimas movimentações](docs/prints/painel.png)

### Contas e extrato

![Cartões da conta corrente e da poupança, formulário de depósito e extrato dos últimos 7 dias com o saldo após cada lançamento](docs/prints/contas.png)

### Pix

| Confirmação do destinatário | Comprovante |
|---|---|
| ![Pix para Bruno Carvalho, com nome e CPF mascarado, valor, mensagem e categoria do gasto](docs/prints/pix.png) | ![Comprovante do Pix com valor, data, origem, destino, categoria, saldo depois e código da operação](docs/prints/comprovante.png) |

### Investimentos e gastos

| Investimentos | Gastos |
|---|---|
| ![Produtos de investimento, simulador do CDB com rendimento, IR de 17,5% e valor líquido, e a carteira com uma LCI em carência](docs/prints/investimentos.png) | ![Relatório de gastos de novembro por categoria, comparação com outubro e os maiores gastos do mês](docs/prints/gastos.png) |

### Clientes

![Lista de clientes com CPF, data de cadastro e o botão para acessar o banco como cada um](docs/prints/clientes.png)

## Tecnologias

| Camada | Tecnologias |
|---|---|
| API | Java 17, Spring Boot 4 (Web MVC, Data JPA, Validation), Lombok |
| Banco | PostgreSQL 17 (Docker), Flyway para versionar o schema, H2 para testes e para rodar sem Docker |
| Front | Angular 22 (componentes standalone, signals), gráficos em SVG feitos à mão (sem biblioteca), temas claro e escuro |
| Qualidade | JUnit 5 + AssertJ (domínio), Mockito (services e controller), MockMvc + H2 (integração), collection do Postman, GitHub Actions |

## Modelo de domínio

```mermaid
classDiagram
    direction LR
    class Conta {
        <<abstract>>
        -BigDecimal saldo
        -StatusConta status
        +getTipo()* TipoConta
        +getLimite() BigDecimal
        +saldoDisponivel() BigDecimal
        +depositar() Lancamento
        +sacar() Lancamento
        +pagar() Lancamento
        +transferirPara() Transferencia
        +aplicar() Aplicacao
        +encerrar()
        #validarPagamento()
    }
    class ContaCorrente {
        -BigDecimal limite
        +getLimite() BigDecimal
        +alterarLimite()
    }
    class ContaPoupanca {
        #validarPagamento()
    }
    class Lancamento {
        TipoLancamento tipo
        BigDecimal valor
        BigDecimal saldoApos
        Categoria categoria
    }
    class Investimento {
        ProdutoInvestimento produto
        +rendimentoBruto(hoje)
        +imposto(hoje)
        +resgatar() Lancamento
    }
    class ProdutoInvestimento {
        <<enum>>
        taxaAnual, carenciaDias
        +simular()
    }
    class RegimeTributario {
        <<enum>>
        REGRESSIVO
        ISENTO
        +aliquota(dias)*
    }
    class TipoChavePix {
        <<enum>>
        CPF, EMAIL, TELEFONE, ALEATORIA
        +normalizar()*
        +validar()*
    }
    Conta <|-- ContaCorrente
    Conta <|-- ContaPoupanca
    Cliente "1" --> "*" Conta : titular
    Conta "1" --> "*" Lancamento : extrato
    Conta "1" --> "*" ChavePix
    Conta "1" --> "*" Investimento
    ChavePix --> TipoChavePix
    Investimento --> ProdutoInvestimento
    ProdutoInvestimento --> RegimeTributario
```

### Onde está a orientação a objetos

| Conceito | Onde | Como |
|---|---|---|
| **Abstração** | `Conta` | Classe abstrata: não existe "conta genérica", só corrente ou poupança. Define o que toda conta faz (depositar, sacar, transferir, aplicar). |
| **Herança** | `ContaCorrente` e `ContaPoupanca` | Herdam as operações e mudam só o que é delas. No banco, ficam na mesma tabela (`@Inheritance(SINGLE_TABLE)`), separadas pela coluna `tipo`. |
| **Polimorfismo** | `getLimite()`, `validarPagamento()`, `alterarLimite()` | `saldoDisponivel()` é saldo + `getLimite()`: a corrente devolve o limite, a poupança devolve zero. A poupança sobrescreve `validarPagamento()` e recusa pagar contas. Nenhum `instanceof` no código. |
| **Polimorfismo com enum** | `TipoChavePix`, `RegimeTributario` | Cada constante implementa os métodos abstratos do enum do seu jeito: cada tipo de chave normaliza e valida diferente; o IR regressivo calcula a alíquota pela tabela e o isento devolve 0%. |
| **Encapsulamento** | todas as entidades | Sem setters públicos. O saldo só muda por métodos que devolvem o `Lancamento` gerado, e `debitar`/`creditar` têm visibilidade de pacote: é impossível mexer no saldo sem deixar rastro no extrato. |
| **Composição** | `Transferencia`, `Aplicacao` | Records que juntam o resultado de uma operação (débito + crédito; investimento + débito). |
| **Objetos imutáveis** | `Lancamento`, DTOs (records) | Um lançamento nunca é editado depois de criado. |

As regras ficam **dentro das entidades**, e não espalhadas pelos services. Os services só buscam os dados, travam as contas, chamam o domínio e gravam o resultado.

## Regras de negócio

### Contas

| | Corrente | Poupança |
|---|---|---|
| Cheque especial | Sim, de R$ 0 a R$ 10.000 | Não: nunca fica negativa |
| Pagar contas | Sim | Não |
| Pix e transferências | Sim | Sim |

- Cada cliente pode ter **uma conta ativa de cada tipo**.
- O número da conta vem de uma *sequence* do banco, com dígito verificador módulo 11 (ex.: `100001-2`). Agência fixa `0001`.
- O limite não pode baixar para menos do que já está em uso no cheque especial.
- Só encerra conta **zerada** e **sem investimentos ativos**. As chaves Pix dela são excluídas (e podem ir para outra conta).
- Valores sempre positivos e com no máximo 2 casas decimais.

### Pix

- Até **5 chaves por conta**. A chave é única no sistema. A chave CPF tem que ser o CPF do titular.
- Normalização: e-mail em minúsculas, celular no formato `+55DDNNNNNNNNN`, CPF só com dígitos, aleatória gerada pelo banco.
- Ao consultar a chave, a API devolve o nome e o CPF mascarado (`***.444.777-**`) para o usuário conferir antes de enviar.
- **Das 20h às 6h: até R$ 1.000 por Pix.** **Até R$ 5.000 em Pix por dia**, por conta.
- Os limites **não valem entre contas do mesmo titular**.

### Categorias e controle de gastos

Cada lançamento tem uma categoria, de um destes grupos:

| Grupo | Categorias | Entra nos gráficos como |
|---|---|---|
| Despesa | Alimentação, Moradia, Transporte, Saúde, Educação, Lazer, Compras, Contas e serviços, Outros | Saída |
| Receita | Receitas | Entrada |
| Interna | Entre minhas contas, Investimentos | Não entra (o dinheiro só mudou de lugar) |

- Pagamento e Pix/transferência para outra pessoa exigem uma categoria de **despesa** (padrão: Outros). Do outro lado, o crédito entra como **Receita**.
- Entre contas do mesmo titular a categoria é sempre **Entre minhas contas**, qualquer que seja a informada.
- Débito nunca é receita e crédito nunca é despesa (o `Lancamento` recusa).

### Investimentos

| Produto | Taxa a.a. | Carência | IR | Mínimo |
|---|---|---|---|---|
| CDB Liquidez Diária | 11,50% | — | regressivo | R$ 100 |
| Tesouro Selic | 10,75% | — | regressivo | R$ 50 |
| LCI 90 dias | 10,00% | 90 dias | isento | R$ 1.000 |
| CDB Prefixado 1 ano | 13,00% | 365 dias | regressivo | R$ 500 |

- Rendimento por **juros compostos por dia corrido**: `valor × ((1 + taxa)^(dias/365) − 1)`.
- **IR regressivo** sobre o rendimento: até 180 dias 22,5% · até 360 dias 20% · até 720 dias 17,5% · acima 15%.
- Enquanto ativo, rendimento e IR são calculados a cada consulta ("se resgatasse hoje"). No resgate, os valores ficam gravados.
- Resgate total, só depois da carência, e o valor líquido volta para a conta de onde saiu.
- As taxas são fixas (simuladas) para o projeto não depender de uma API de CDI/Selic.

### Outras regras

- **CPF** validado pelos dígitos verificadores (anotação própria `@CpfValido`), único e gravado só com dígitos. **E-mail** único, gravado em minúsculas.
- **Concorrência**: operações que mexem no saldo travam a conta (`SELECT ... FOR UPDATE`). Numa transferência, as duas contas são travadas sempre do menor id para o maior, o que evita *deadlock*. Há também `@Version` como segunda proteção.
- **"Agora"** é calculado no fuso `America/Sao_Paulo` (configurável em `app.fuso-horario`), por meio de um `Clock` injetado.

## Como executar

Pré-requisitos: **Java 17+** e **Node 22+**. O Docker é opcional.

### 1. API

**Opção A — com PostgreSQL (Docker)**

```bash
docker compose up -d
```

```bash
cd back
./mvnw spring-boot:run
```

**Opção B — sem Docker (H2 em memória)**

```bash
cd back
./mvnw spring-boot:run -Dspring-boot.run.profiles=h2
```

Nos dois casos o Flyway cria as tabelas e, se o banco estiver vazio, a aplicação cria os dados de exemplo. A API fica em `http://localhost:8080`.

O PostgreSQL do Docker usa a porta **5433**, para não conflitar com outro banco na 5432. A conexão pode ser trocada pelas variáveis `DB_URL`, `DB_USER` e `DB_PASSWORD`. Para zerar o banco do Docker:

```bash
docker compose down -v
```

### 2. Front

```bash
cd front
npm install
npm start
```

O front fica em `http://localhost:4200`.

### 3. Testes

```bash
cd back
./mvnw test
```

São **93 testes** em quatro níveis:

| Nível | Classes | O que cobre |
|---|---|---|
| **Unitário de domínio** (JUnit 5 + AssertJ, sem Spring) | `domain/ContaTest`, `PixTest`, `InvestimentoTest`, `CpfTest` | Saldo, cheque especial, poupança, transferências e categorias, chaves Pix, limites noturno e diário, juros compostos, tabela regressiva do IR, carência e resgate. Datas fixas e `@ParameterizedTest` para as tabelas. |
| **Unitário de service** (Mockito) | `service/*ServiceTest`, `CarregadorDeContasTest` | Orquestração com repositórios *mockados*: o que é buscado, travado e salvo (`verify`, `ArgumentCaptor`, `InOrder` para a ordem das travas, `never()` quando a regra barra a operação). |
| **Fatia web** (`@WebMvcTest` + `@MockitoBean`) | `controller/ContaControllerTest` | Validação (400), conversão de exceção em 422 e o contrato JSON, com o service como mock dentro do Spring. |
| **Integração** (`@SpringBootTest` + MockMvc + H2) | `api/MeuCaixaApiTest` | A API inteira com banco, migrations e dados iniciais: cadastro → conta → Pix → extrato, transferência entre contas do mesmo titular fora dos gastos, painel, investimento, formato dos erros e **10 saques simultâneos** numa conta com saldo para 5 (prova que a trava pessimista funciona). |

O relógio dos testes de integração é fixo (`RelogioDeTeste`), então o resultado não depende do dia nem da hora em que rodam.

### 4. Postman

Importe `docs/postman/meu-caixa.postman_collection.json`. As pastas **Clientes → Contas → Pix → Transferências → Investimentos → Relatórios** rodam em ordem; cada execução cadastra um cliente novo e cada requisição testa o status e o corpo esperados.

Pelo terminal, com o Postman CLI (com a API rodando):

```bash
postman collection run docs/postman/meu-caixa.postman_collection.json
```

## Dados iniciais

Criados na primeira subida (banco sem clientes) pela classe `DadosIniciais`, **passando pelos mesmos métodos do domínio** que a API usa. As datas são relativas ao dia em que o banco é criado, então sempre há seis meses de histórico para os gráficos.

| Cliente | Contas | Cenário |
|---|---|---|
| Ana Souza (`ana@email.com`) | Corrente (limite R$ 1.500) e poupança | Salário, aluguel, mercado, delivery, transporte...; reserva mensal para a poupança; Tesouro Selic já resgatado, CDB rendendo e **LCI ainda na carência** |
| Bruno Carvalho (`bruno@email.com`) | Corrente (limite R$ 800) | Termina o período **usando R$ 320 do cheque especial** depois de comprar um notebook |
| Carla Mendes (`carla@email.com`) | Poupança | Recebe a bolsa de estágio, envia Pix e saca |

Chaves Pix para testar: `ana@email.com`, `529.982.247-25` (CPF da Ana), `bruno@email.com`, `(51) 98888-7777` e `carla@email.com`.

## Rotas

| Método | Rota | Descrição | Sucesso |
|---|---|---|---|
| POST | `/clientes` | Cadastrar cliente | 201 |
| GET | `/clientes` | Listar clientes | 200 |
| GET | `/clientes/{id}` | Detalhar cliente | 200 |
| GET | `/clientes/{id}/resumo` | Painel: saldos, patrimônio, fluxo de 6 meses, gastos do mês, últimos lançamentos | 200 |
| GET | `/clientes/{id}/gastos?mes=2026-11` | Gastos do mês por categoria, comparação e maiores gastos | 200 |
| POST | `/contas` | Abrir conta (`{ "clienteId", "tipo", "limite" }`) | 201 |
| GET | `/contas?clienteId=` | Listar contas | 200 |
| GET | `/contas/{id}` | Detalhar conta | 200 |
| GET | `/contas/{id}/extrato?inicio=&fim=` | Extrato (padrão: últimos 30 dias; máximo 366) | 200 |
| POST | `/contas/{id}/depositos` | Depositar | 201 |
| POST | `/contas/{id}/saques` | Sacar | 201 |
| POST | `/contas/{id}/pagamentos` | Pagar conta (`{ "descricao", "valor", "categoria" }`) | 201 |
| PATCH | `/contas/{id}/limite` | Alterar o limite do cheque especial | 200 |
| PATCH | `/contas/{id}/encerrar` | Encerrar conta | 200 |
| POST | `/transferencias` | Transferir por agência e número | 201 |
| POST | `/pix` | Enviar Pix (`{ "contaOrigemId", "chave", "valor", "descricao", "categoria" }`) | 201 |
| GET | `/pix/chaves?clienteId=` | Listar chaves | 200 |
| POST | `/pix/chaves` | Cadastrar chave (`{ "contaId", "tipo", "valor" }`) | 201 |
| DELETE | `/pix/chaves/{id}` | Excluir chave | 204 |
| GET | `/pix/chaves/consulta?chave=` | Para quem vai o Pix (nome e CPF mascarado) | 200 |
| GET | `/investimentos/produtos` | Produtos disponíveis | 200 |
| GET | `/investimentos/simulacao?produto=&valor=&dias=` | Simular rendimento e IR | 200 |
| POST | `/investimentos` | Aplicar (`{ "contaId", "produto", "valor" }`) | 201 |
| GET | `/investimentos?clienteId=&status=` | Carteira | 200 |
| PATCH | `/investimentos/{id}/resgatar` | Resgatar | 200 |

Pix, transferências e pagamentos devolvem o lançamento ou o comprovante gerado.

### Erros

Todo erro devolve `{ "mensagem": "..." }`.

| Código | Quando |
|---|---|
| 400 | Campo obrigatório faltando ou valor inválido (CPF inválido, valor negativo, mais de 2 casas decimais, enum que não existe) |
| 404 | Cliente, conta, chave Pix ou investimento não encontrado |
| 409 | CPF, e-mail ou chave Pix já cadastrados, ou a mesma conta alterada por duas operações ao mesmo tempo |
| 422 | Regra de negócio não atendida (saldo insuficiente, limite do Pix, poupança pagando conta, carência...) |

## Estrutura

```text
meu-caixa/
├── back/                         # API Spring Boot
│   └── src/
│       ├── main/java/br/com/meucaixa/
│       │   ├── config/           # Clock, CORS e dados iniciais
│       │   ├── controller/       # Rotas + DTOs de entrada (request) e saída (response)
│       │   ├── domain/           # Entidades, enums e regras de negócio (POO)
│       │   ├── exception/        # Exceções da aplicação (404, 409, 422)
│       │   ├── handler/          # Converte exceções em respostas HTTP
│       │   ├── mapper/           # Entidade -> DTO
│       │   ├── repository/       # Spring Data JPA (consultas, travas, GROUP BY)
│       │   ├── service/          # Casos de uso (orquestram domínio e repositórios)
│       │   └── validation/       # @CpfValido
│       ├── main/resources/db/migration/  # Scripts do Flyway
│       └── test/                 # Domínio, Mockito, WebMvcTest e integração
├── front/                        # Angular
│   └── src/app/
│       ├── pages/                # painel, contas, transferir, investimentos, gastos, clientes
│       └── shared/               # API, gráficos SVG, tema, cliente atual, formatos
├── docs/postman/                 # Collection do Postman
├── .github/workflows/ci.yml      # Testes da API e build do front
└── docker-compose.yaml           # PostgreSQL
```

## Decisões de projeto

1. **Saldo guardado + extrato imutável**: a conta guarda o saldo atual (consulta rápida) e cada operação gera um `Lancamento` com o `saldoApos`. Como o saldo só muda pelos métodos que geram o lançamento, os dois nunca se desencontram.
2. **Herança em tabela única (`SINGLE_TABLE`)**: corrente e poupança diferem em uma coluna (`limite`), então uma tabela só é mais simples e não precisa de JOIN. Um `CHECK` no banco garante que o saldo nunca passe do limite.
3. **Trava pessimista nas operações de saldo**: com `SELECT ... FOR UPDATE`, dois Pix simultâneos na mesma conta acontecem um depois do outro, e o segundo já vê o saldo atualizado. A ordem fixa das travas evita *deadlock*. O teste de integração com 10 saques simultâneos prova isso.
4. **`BigDecimal` para dinheiro**: nada de `double` em valores. A única conta em `double` é a potência de expoente fracionário dos juros compostos, e o resultado volta para `BigDecimal` arredondado em centavos.
5. **Rendimento calculado, não gravado**: como a situação dos empréstimos no Lê+, o rendimento depende da data. Só no resgate os valores "congelam".
6. **Categorias com grupo**: separar despesa, receita e movimentação interna deixa os gráficos honestos: guardar dinheiro na poupança ou investir não aparece como gasto.
7. **Dados iniciais pelo domínio**: em vez de `INSERT`s com saldos calculados à mão, a classe `DadosIniciais` chama `depositar`, `pagar`, `transferirPara`, `aplicar` e `resgatar` em ordem cronológica. Os saldos sempre batem com o extrato.
8. **Datas como parâmetro no domínio**: os métodos recebem `agora`, o que deixa as regras (limite noturno, carência, IR) testáveis sem depender do relógio.
9. **422 para regras de negócio**: diferencia "requisição mal formada" (400) de "requisição válida que a regra não permite" (422).
10. **Gráficos sem biblioteca**: colunas e barras em SVG/HTML, com uma escala só, legenda, dica ao passar o mouse e a opção de ver em tabela. As cores (azul para entradas, laranja para saídas) foram validadas para daltonismo nos dois temas.
