// Teste de carga (Tarefa Bonus 3) para a API de votacao.
//
// Simula um grande volume de votos concorrentes numa unica sessao de
// votacao, medindo latencia e taxa de erro do endpoint POST /votos, que e
// o caminho critico em cenarios com centenas de milhares de associados.
//
// Como rodar:
//   1. Suba a aplicacao com o perfil "perf" (desativa a chamada ao servico
//      externo de CPF, que nao deve ser usado em teste de carga):
//        ./mvnw spring-boot:run -Dspring-boot.run.profiles=perf
//   2. Instale o k6 (https://k6.io/docs/get-started/installation/)
//   3. Rode:
//        k6 run performance/k6-votacao.js
//
// Para simular "centenas de milhares de votos" ajuste VUS/DURATION abaixo
// (ou via variaveis de ambiente K6_VUS / K6_ITERATIONS), por exemplo:
//        k6 run --vus 200 --iterations 300000 performance/k6-votacao.js

import http from 'k6/http';
import { check } from 'k6';
import { Counter } from 'k6/metrics';

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';

const errosVoto = new Counter('erros_voto');

export const options = {
    scenarios: {
        votos: {
            executor: 'per-vu-iterations',
            vus: Number(__ENV.K6_VUS || 50),
            iterations: Number(__ENV.K6_ITERATIONS || 2000),
            maxDuration: '10m',
        },
    },
    thresholds: {
        http_req_failed: ['rate<0.01'],
        http_req_duration: ['p(95)<500'],
    },
};

// Executado uma vez antes do teste: cadastra a pauta e abre a sessao com
// duracao suficiente para cobrir toda a carga.
export function setup() {
    const pautaRes = http.post(`${BASE_URL}/api/v1/pautas`, JSON.stringify({
        titulo: `Pauta de carga ${Date.now()}`,
        descricao: 'Gerada pelo teste de performance k6',
    }), { headers: { 'Content-Type': 'application/json' } });

    if (pautaRes.status !== 201) {
        throw new Error(`Falha ao criar pauta: ${pautaRes.status} ${pautaRes.body}`);
    }
    const pautaId = pautaRes.json('id');

    const sessaoRes = http.post(`${BASE_URL}/api/v1/pautas/${pautaId}/sessoes`, JSON.stringify({
        duracaoSegundos: 3600,
    }), { headers: { 'Content-Type': 'application/json' } });

    if (sessaoRes.status !== 201) {
        throw new Error(`Falha ao abrir sessao: ${sessaoRes.status} ${sessaoRes.body}`);
    }

    return { sessaoId: sessaoRes.json('id') };
}

export default function (data) {
    // 4 digitos de VU + 7 digitos de iteracao = 11 digitos, unico por associado simulado.
    const associadoId = String(__VU).padStart(4, '0') + String(__ITER).padStart(7, '0');

    const res = http.post(`${BASE_URL}/api/v1/sessoes/${data.sessaoId}/votos`, JSON.stringify({
        associadoId,
        voto: __ITER % 2 === 0 ? 'SIM' : 'NAO',
    }), { headers: { 'Content-Type': 'application/json' } });

    const ok = check(res, { 'voto aceito (201)': (r) => r.status === 201 });
    if (!ok) {
        errosVoto.add(1);
    }
}

export function teardown(data) {
    const res = http.get(`${BASE_URL}/api/v1/sessoes/${data.sessaoId}/resultado`);
    console.log(`Resultado final da sessao ${data.sessaoId}: ${res.body}`);
}
