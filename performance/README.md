# Teste de performance (Tarefa Bonus 3)

Script k6 (`k6-votacao.js`) que exercita o endpoint `POST /api/v1/sessoes/{id}/votos`
com um grande volume de votos concorrentes e unicos, que e o caminho quente em
um cenario de centenas de milhares de associados votando.

## Como rodar

```bash
# 1. Suba a aplicacao com o perfil "perf" (desativa a chamada ao servico
#    externo de CPF - nao devemos gerar carga contra um servico de terceiros):
./mvnw spring-boot:run -Dspring-boot.run.profiles=perf

# 2. Instale o k6: https://k6.io/docs/get-started/installation/

# 3. Execute o teste (exemplo com 50 VUs x 2000 iteracoes = 100k votos):
k6 run --vus 50 --iterations 100000 performance/k6-votacao.js

# Para simular centenas de milhares de votos, aumente os parametros:
k6 run --vus 200 --iterations 300000 performance/k6-votacao.js
```

## O que garante performance sob esse volume

- **Contagem por `COUNT` indexado, nao por carregamento de entidades**: o
  resultado da votacao (`SessaoVotacaoService.calcularResultado`) usa
  `COUNT(*) ... WHERE sessao_id = ? AND opcao = ?`, apoiado no indice unico
  `(sessao_id, associado_id)` — o custo nao cresce ao carregar milhares de
  linhas em memoria.
- **Unicidade e busca por associado via indice composto**: o mesmo indice
  unico serve tanto para a verificacao rapida de voto duplicado
  (`existsBySessaoIdAndAssociadoId`) quanto como guarda final contra corrida
  (constraint no banco), sem exigir uma segunda tabela/lock.
- **Fechamento de sessao amortizado**: o scheduler fecha sessoes expiradas
  periodicamente e grava o total apurado uma unica vez na sessao, evitando
  recontagem a cada consulta de resultado apos o fechamento.
- **Pool de conexoes dimensionado** (`application-perf.yml`) e
  `hibernate.jdbc.batch_size` para escrita em lote quando aplicavel.
- **Sem chamada externa no caminho de voto**: no perfil de carga, a
  integracao com o servico de CPF fica desabilitada, isolando a latencia
  medida ao que a propria aplicacao controla.

Para um volume realmente massivo em producao, o proximo passo natural seria
trocar o H2 em arquivo por um banco cliente-servidor (Postgres) e considerar
particionamento da tabela de votos por sessao — a estrutura de indices e
consultas ja foi desenhada para migrar sem mudancas de codigo.
