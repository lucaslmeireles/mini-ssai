## Resultados do teste de carga

| Cenário | Média | p95 | Máx | `ad.service.call` | `ad.service.fallback` | Falhas HTTP |
|---|---|---|---|---|---|---|
| Normal | 11,7 ms | 15,3 ms | 500 ms | `outcome=success`: 1201 | 0 | 0% |
| Lento (latência de 1000 ms no ad-service, timeout de 300 ms) | 314,8 ms | 318,3 ms | 1,25 s | `outcome=error`: 1201 | `reason=timeout`: 1201 | 0% |
| Fora do ar (proxy desligado) | 6,0 ms | 8,5 ms | 20,5 ms | `outcome=error`: 1201 | `reason=error`: 1201 | 0% |

Tempos medidos pelo k6 (`http_req_duration`) sobre o manifesto completo, com 1201 requisições por cenário.
