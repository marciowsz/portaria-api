# Portaria API

[![CI](https://github.com/marciowsz/portaria-api/actions/workflows/ci.yml/badge.svg)](https://github.com/marciowsz/portaria-api/actions/workflows/ci.yml)

Back-end da portaria que recebe o resultado de um **leitor de placas por visão computacional** e decide, para cada veículo, se a cancela abre, se fica fechada ou se um operador precisa conferir.

Nasceu do meu estágio na Granorte, onde construí o pipeline que lê as placas (detector YOLO + OCR + votação entre quadros). Lá o modelo emite um evento por passagem. Aqui está o outro lado: o serviço que recebe esse evento, aplica as regras do negócio e guarda o histórico de quem decidiu o quê.

## Demo online

**Swagger:** https://portaria-api-a4qf.onrender.com/swagger-ui.html (no plano gratuito, o primeiro acesso pode levar até 2 minutos)

1. Em `POST /auth/login`, entre com usuário `demo` (OPERADOR) ou `demoadmin` (ADMIN, pode cadastrar e bloquear veículos), senha `demo12345`, e copie o token.
2. Clique em **Authorize**: cole o token em `operador` e use a chave `demo-camera-key` em `camera`.
3. Veja a fila em `GET /conferencias`, resolva uma passagem ou envie um evento novo em `POST /eventos`.

A demo usa banco em memória com dados de exemplo, recriados a cada hora. Para não ser abusada, ela limita envios de eventos e tentativas de login por IP.

**Stack:** Java 21 · Spring Boot 4 · Spring Security (JWT + chave de API) · Spring Data JPA · PostgreSQL · Flyway · springdoc/Swagger · JUnit 5 · GitHub Actions · Docker

## Como funciona

```mermaid
flowchart LR
    CAM[Leitor de placas<br/>YOLO + OCR] -- "POST /eventos<br/>X-API-Key" --> API
    subgraph API[Portaria API]
        R{Regra de decisão}
    end
    R -- leitura confiável + cadastrado --> L[LIBERADO]
    R -- veículo bloqueado --> N[NEGADO]
    R -- leitura duvidosa ou<br/>veículo desconhecido --> C[CONFERÊNCIA]
    C --> OP[Operador<br/>aprovar · corrigir · negar]
    API --> DB[(PostgreSQL<br/>passagens · veículos · auditoria)]
```

### A regra de decisão

A ordem é proposital: primeiro se a leitura é confiável, depois o que o cadastro diz.

| Situação | Decisão |
|---|---|
| Placa fora do padrão brasileiro (inclui menos de 7 caracteres) | `CONFERENCIA` |
| Confiança abaixo de 0,70 | `CONFERENCIA` |
| O leitor marcou a leitura como instável (`status: conferencia`) | `CONFERENCIA` |
| Veículo não cadastrado | `CONFERENCIA` |
| Veículo bloqueado | `NEGADO` |
| Cadastrado, ativo e leitura confiável | `LIBERADO` |

Uma leitura duvidosa de um veículo bloqueado vai para conferência, e não para "negado": ainda não se sabe se é mesmo aquele veículo. A regra fica numa classe sem Spring nem banco ([`RegraDeDecisao`](src/main/java/dev/marciowsz/portaria/passagem/RegraDeDecisao.java)), testada isoladamente.

### Decisões de projeto

- **Evento idempotente.** A câmera pode reenviar o mesmo evento depois de um timeout. Uma restrição única em `(camera, placa_lida, horario)` garante uma única gravação: o reenvio devolve `200` com a passagem existente em vez de `201`. Se dois envios iguais chegarem ao mesmo tempo, o perdedor da corrida busca o registro do vencedor.
- **Duas formas de autenticação.** A câmera é uma máquina: usa uma chave de API no cabeçalho `X-API-Key`, comparada em tempo constante. Operadores são pessoas: fazem login e recebem um JWT com o papel (`OPERADOR` ou `ADMIN`). Cada um tem a sua cadeia de filtros e um não serve no lugar do outro.
- **Trava otimista na conferência.** Dois operadores resolvendo a mesma passagem ao mesmo tempo: o segundo recebe `409` em vez de sobrescrever o primeiro (`@Version`).
- **Auditoria na mesma transação.** Cada decisão, automática ou humana, gera um registro com usuário e horário. O registro usa `Propagation.MANDATORY`: não existe sem a operação, e a operação não é confirmada sem ele.
- **Segredos só por variável de ambiente.** Sem `JWT_SEGREDO` (32+ bytes) ou `CAMERA_API_KEY`, a aplicação não sobe. Valores de exemplo existem apenas no perfil `dev`.
- **Erros no formato Problem Details (RFC 9457)**, com a lista dos campos inválidos quando é erro de validação.
- **Testes nos dois bancos.** Localmente os testes usam H2 no modo PostgreSQL. No CI rodam duas vezes: com H2 e com um PostgreSQL de verdade.

## Endpoints

| Método | Caminho | Quem | O que faz |
|---|---|---|---|
| `POST` | `/eventos` | câmera | Recebe o evento e devolve a decisão |
| `POST` | `/auth/login` | público | Usuário e senha → JWT |
| `GET` | `/passagens` | operador | Pesquisa por placa, decisão ou pendência |
| `GET` | `/passagens/{id}/historico` | operador | Linha do tempo da passagem |
| `GET` | `/conferencias` | operador | Fila de pendentes, da mais antiga para a mais nova |
| `POST` | `/conferencias/{id}/aprovacao` | operador | Libera (não vale para veículo bloqueado) |
| `POST` | `/conferencias/{id}/correcao` | operador | Corrige a placa e decide pelo cadastro |
| `POST` | `/conferencias/{id}/negativa` | operador | Nega com motivo |
| `GET` | `/veiculos` | operador | Lista veículos |
| `POST` | `/veiculos` | admin | Cadastra veículo |
| `POST` | `/veiculos/{placa}/bloqueio` | admin | Bloqueia (as próximas passagens são negadas) |
| `POST` | `/veiculos/{placa}/desbloqueio` | admin | Remove o bloqueio |

Documentação interativa em `/swagger-ui.html`. Exemplos prontos para rodar em [`api.http`](api.http).

### O evento

É o mesmo contrato que o pipeline do estágio emite (placa fictícia):

```json
{
  "placa": "ABC1D23",
  "confianca": 0.91,
  "horario": "2026-10-27T08:14:03-03:00",
  "caminho_frame": "frames/p0042_q213.jpg",
  "caminho_recorte": "recortes/p0042_q213.jpg",
  "status": "auto",
  "camera": "portaria-1"
}
```

## Rodando

**Na máquina, sem instalar banco** (H2 em memória e segredos de exemplo do perfil `dev`):

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

Abra http://localhost:8080/swagger-ui.html. Usuário `admin`, senha `admin123`; chave da câmera `dev-camera-key`.

**Com Docker e PostgreSQL:**

```bash
docker compose up --build
```

**Testes:**

```bash
./mvnw test
```

### Variáveis de ambiente (produção)

| Variável | Para quê |
|---|---|
| `DATABASE_URL`, `DATABASE_USER`, `DATABASE_PASSWORD` | Conexão JDBC com o PostgreSQL |
| `JWT_SEGREDO` | Chave HMAC dos tokens, 32 bytes ou mais |
| `JWT_VALIDADE` | Duração do token (padrão `PT8H`) |
| `CAMERA_API_KEY` | Chave que o leitor de placas envia |
| `ADMIN_USUARIO`, `ADMIN_SENHA` | Primeiro administrador, criado só se não houver nenhum operador |

## Estrutura

```
src/main/java/dev/marciowsz/portaria/
├── passagem/     evento recebido, regra de decisão, consultas
├── conferencia/  fila de pendentes e ações do operador
├── veiculo/      cadastro e bloqueio
├── auditoria/    histórico de decisões
├── seguranca/    chave de API, login JWT, papéis
└── comum/        placa, erros, configuração
```

## Próximos passos

- Notificar a cancela (webhook ou fila) quando a decisão sair.
- Painel web para a fila de conferência, mostrando o recorte da placa.
- Métricas: tempo médio na fila e taxa de conferência por câmera.
