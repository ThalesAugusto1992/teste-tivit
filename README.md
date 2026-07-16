# API de Votacao - Cooperativismo

API REST para cadastro de pautas, abertura de sessoes de votacao e apuracao
de resultados em assembleias de cooperativa, onde cada associado tem um
voto (SIM/NAO) por pauta.

## Stack e principais decisoes

- **Java 21 + Spring Boot 3.5** (Web, Data JPA, Validation, AMQP) - ecossistema
  maduro para REST + persistencia + mensageria com pouco boilerplate.
- **H2 em arquivo** (`./data/votacao.mv.db`) como banco de persistencia -
  atende ao requisito de sobreviver a restarts sem exigir infraestrutura
  externa para rodar a aplicacao (zero dependencia obrigatoria alem do
  Java/Maven). O schema e criado/atualizado automaticamente
  (`ddl-auto: update`); em um cenario real de producao a troca seria por
  Postgres + Flyway, mas isso foi deliberadamente deixado de fora para nao
  adicionar complexidade que o exercicio nao pede.
- **RabbitMQ** (via `docker-compose.yml`) para a Tarefa Bonus 2 - unico
  componente externo necessario, e apenas para publicar o resultado da
  votacao quando a sessao fecha. Sem o RabbitMQ rodando, a aplicacao
  continua funcionando normalmente: a publicacao falha de forma isolada e
  fica registrada em log (ver `ResultadoVotacaoPublisher`), sem impactar o
  fechamento da sessao nem as respostas da API.
- **`associadoId` = CPF do associado**: para permitir a integracao da
  Tarefa Bonus 1 sem introduzir dois identificadores para a mesma pessoa,
  o campo usado para garantir "um voto por associado por pauta" e o mesmo
  CPF consultado no servico externo.
- **Fechamento de sessao por scheduler**: um job (`FechamentoSessaoScheduler`)
  roda a cada poucos segundos (configuravel), fecha sessoes cujo prazo
  expirou, apura o resultado (`COUNT` indexado, sem carregar votos em
  memoria) e publica a mensagem de resultado. O voto tambem verifica o
  prazo no momento da escrita (`sessao.isExpirada`), entao nenhum voto e
  aceito apos o prazo mesmo na janela entre a expiracao e a proxima
  execucao do scheduler.
- **Bloqueio otimista** (`@Version` em `SessaoVotacao`) protege o
  fechamento contra execucao concorrente do scheduler em multiplas
  instancias da aplicacao.
- **Versionamento de API por path** (`/api/v1/...`) - Tarefa Bonus 4, ver
  secao dedicada abaixo.

## Como rodar

Pre-requisitos: **Java 21**. Maven **nao** precisa estar instalado - o
projeto inclui o Maven Wrapper (`mvnw` / `mvnw.cmd`).

```bash
# 1. (Opcional, mas necessario para a Tarefa Bonus 2) suba o RabbitMQ:
docker-compose up -d

# 2. Rode a aplicacao:
./mvnw spring-boot:run
# no Windows: mvnw.cmd spring-boot:run
```

A API sobe em `http://localhost:8080`. Documentacao interativa (Swagger UI):
`http://localhost:8080/swagger-ui.html`. Console do H2 (para inspecionar o
banco em disco): `http://localhost:8080/h2-console`
(JDBC URL: `jdbc:h2:file:./data/votacao`, usuario `sa`, sem senha).

### Rodar os testes

```bash
./mvnw test
```

Sao 30 testes: unitarios de servico (Mockito), unitarios da integracao HTTP
com o servico de CPF (`MockRestServiceServer`, sem rede) e de integracao
ponta-a-ponta via `MockMvc` cobrindo o fluxo completo de votacao (incluindo
voto duplicado, sessao encerrada, sessao unica por pauta e duracao padrao).

## Endpoints principais

Todos sob o prefixo `/api/v1`.

| Metodo | Rota | Descricao |
|---|---|---|
| POST | `/pautas` | Cadastra uma pauta |
| GET | `/pautas/{id}` | Consulta uma pauta |
| GET | `/pautas` | Lista pautas (paginado) |
| POST | `/pautas/{id}/sessoes` | Abre sessao de votacao (corpo opcional `{"duracaoSegundos": N}`, default 60s) |
| GET | `/sessoes/{id}` | Consulta uma sessao |
| POST | `/sessoes/{id}/votos` | Registra o voto de um associado (`{"associadoId": "<CPF 11 digitos>", "voto": "SIM|NAO"}`) |
| GET | `/sessoes/{id}/resultado` | Contabiliza e retorna o resultado (parcial se a sessao ainda estiver aberta) |

Exemplo de fluxo completo via curl:

```bash
curl -X POST localhost:8080/api/v1/pautas \
  -H "Content-Type: application/json" \
  -d '{"titulo":"Distribuicao de sobras","descricao":"Assembleia anual"}'
# -> {"id":1, ...}

curl -X POST localhost:8080/api/v1/pautas/1/sessoes \
  -H "Content-Type: application/json" -d '{"duracaoSegundos":60}'
# -> {"id":1, "status":"ABERTA", ...}

curl -X POST localhost:8080/api/v1/sessoes/1/votos \
  -H "Content-Type: application/json" \
  -d '{"associadoId":"52998224725","voto":"SIM"}'

curl localhost:8080/api/v1/sessoes/1/resultado
```

Erros seguem um corpo padronizado (`GlobalExceptionHandler`):
`{"timestamp", "status", "error", "message", "path", "detalhes"}`, com o
status HTTP correspondente (404 pauta/sessao inexistente, 409 sessao ou
voto duplicado, 422 sessao encerrada / CPF invalido, 403 associado sem
permissao para votar, 400 payload invalido).

## Tarefa Bonus 1 - Integracao com sistema externo (CPF)

`HttpAssociadoValidacaoService` consulta
`GET {votacao.associado-validacao.base-url}/users/{cpf}` antes de aceitar
um voto, tratando os tres casos do enunciado (404 -> CPF invalido -> HTTP
422; `UNABLE_TO_VOTE` -> HTTP 403; `ABLE_TO_VOTE` -> voto prossegue). O
comportamento em caso de indisponibilidade do servico externo (timeout,
5xx) e configuravel via `votacao.associado-validacao.permitir-em-caso-de-falha`
(default `false`, ou seja, fail-closed: bloqueia o voto).

> **Atencao ao avaliar**: em testes manuais durante o desenvolvimento, o
> servico publico do enunciado (`https://user-info.herokuapp.com`) esta
> retornando 404 ("No such app") para **qualquer** rota - o app parece ter
> sido descontinuado no Heroku. Isso e uma limitacao do servico de
> terceiro, fora do nosso controle, e faz com que, com a integracao
> habilitada, todo voto seja recusado como "CPF invalido" (o codigo esta
> seguindo corretamente o contrato documentado: 404 = CPF invalido). A
> logica de integracao em si e validada de forma isolada e determinística
> em `HttpAssociadoValidacaoServiceTest` (via `MockRestServiceServer`,
> sem depender do servico real estar no ar).
>
> Para exercitar o fluxo de votacao sem essa dependencia externa, desative
> a validacao:
> ```bash
> ./mvnw spring-boot:run -Dspring-boot.run.arguments=--votacao.associado-validacao.habilitado=false
> ```
> (os perfis `test` e `perf` ja fazem isso automaticamente).

## Tarefa Bonus 2 - Mensageria

Ao fechar uma sessao (pelo scheduler), `ResultadoVotacaoPublisher` publica
uma mensagem JSON na exchange `votacao.exchange` (routing key
`votacao.resultado`, fila `votacao.resultado.queue`, todas declaradas em
`RabbitMQConfig`) com o formato:

```json
{
  "sessaoId": 1,
  "pautaId": 1,
  "pautaTitulo": "Distribuicao de sobras",
  "totalVotosSim": 12,
  "totalVotosNao": 3,
  "resultado": "APROVADA",
  "fechadaEm": "2026-07-16T20:30:11.818Z"
}
```

Suba `docker-compose up -d` e acompanhe em
`http://localhost:15672` (guest/guest) -> fila `votacao.resultado.queue`.

## Tarefa Bonus 3 - Performance

Ver [`performance/README.md`](performance/README.md) para o script de
carga (k6) e as decisoes de design voltadas a suportar centenas de
milhares de votos (contagem via `COUNT` indexado, indice unico
`(sessao_id, associado_id)` reaproveitado para checagem de duplicidade,
fechamento amortizado da sessao).

## Tarefa Bonus 4 - Versionamento da API

Estrategia adotada: **versionamento por path** (`/api/v1/...`). E explicita
na URL (facil de testar, cachear e rotear), nao exige negociacao de
cabecalhos e permite que uma futura `/api/v2/...` conviva com a v1 durante
a migracao dos clientes, bastando isolar os novos controllers/DTOs sob o
novo prefixo. Para uma API publica com muitos consumidores versionamento
por header (`Accept-Version`) seria uma alternativa mais "REST-pura", mas
tem pior descobribilidade e depuracao manual (curl/browser) - trade-off que
nao se paga para o escopo deste exercicio.

## Estrutura do projeto

```
src/main/java/com/tivit/votacao/
  config/       properties (@ConfigurationProperties) e beans de infra (RestClient, RabbitMQ, OpenAPI)
  controller/   endpoints REST (/api/v1)
  domain/       entidades JPA e enums
  dto/          request/response (records)
  exception/    excecoes de negocio + handler global
  messaging/    publisher e payload da fila de resultado
  repository/   Spring Data JPA
  scheduler/    fechamento automatico de sessoes expiradas
  service/      regras de negocio
```
