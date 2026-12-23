# mini-ssai

Criando uma live com anúncios personalizados

## Visão geral

Server Side Ad Insertion / Dynamic Ad Insertion

É uma maneira de inserir anúncios em uma live, um vídeo contínuo na internet. Utilizando o protocolo HLS, podemos modificar os segmentos de uma live. O projeto é um estudo de como um DAI funciona e suas particularidades. Ele substitui segmentos de vídeo por outros. É útil para emissoras que desejam ofertar um conteúdo mais personalizado para seus clientes que assistem seu sinal pela internet. Parece bruxaria, mas é apenas engenharia e um conjunto de pequenas engrenagens movendo juntas.

Esse projeto não é algo profissional e não entrega um serviço voltado ao marketing com métricas de visualização.

## Demonstração

![Anúncio entrando no player](docs/demo.gif)

## Arquitetura

### Diagrama

```mermaid
flowchart LR
    FFmpeg["FFmpeg<br/>sinal original"] -->|gera segmentos e manifesto| Live["Origem (live/)<br/>python http.server :8000"]

    Player["Player<br/>player.html"] -->|"1. GET /live/canal/manifest.m3u8?viewerId"| Stitcher["Stitcher :8080"]
    Stitcher -->|"2. busca o manifesto original"| Live
    Stitcher -->|"3. GET /ads?channel e maxDuration"| AdService["AdService :8081"]
    AdService -->|lê na subida| Catalog[("Catálogo JSON")]
    Stitcher -.->|"timeout ou erro"| Fallback["FixedAdProvider<br/>fallback"]
    Stitcher --- Cache["Cache por espectador<br/>Caffeine"]
    Player -->|"4. baixa os segmentos e os anúncios"| Live
```

Linhas pontilhadas mostram o caminho de falha. O player baixa os segmentos direto da origem: o Stitcher só reescreve o manifesto.

### Componentes

- **Player:** um simples HTML que renderiza o vídeo e faz a requisição ao Stitcher.
- **Stitcher:** principal componente, responsável por "costurar" os segmentos de anúncio dentro do manifesto e retorná-lo ao player.
- **AdService:** responsável por enviar anúncios ao Stitcher, respeitando o tempo máximo da janela de anúncio.

### Fluxo de uma requisição de manifesto

```mermaid
sequenceDiagram
    Client->>Stitcher: Pede o manifesto com um viewerId
    Stitcher->>Live: Pede o manifesto original
    Live-->>Stitcher: Retorna o manifesto original
    Stitcher->>AdService: Envia uma requisição pedindo anúncios
    AdService-->>Stitcher: Retorna uma lista de anúncios para o cliente
    Stitcher-->>Client: Reescreve os segmentos e adiciona os anúncios
```

## Como rodar

### Docker
Você pode rodar o projeto usando o Docker.

```bash
git clone https://github.com/lucaslmeireles/mini-ssai.git
cd mini-ssai
docker compose up
```

Acesse `http://localhost:8000/player.html`

### Pré-requisitos

Java 21, Maven, Python e FFmpeg.
Para os testes de carga: k6 e Toxiproxy.

### Subindo tudo

Você pode usar o utilitário de inicialização para subir todos os serviços juntos:

- Servidor HTML
- FFmpeg (sinal original)
- AdService
- Stitcher

```
./run.sh start | stop | status | logs
```

Portas: Stitcher 8080, AdService 8081, origem e player 8000.

### Testando no player

Acesse `http://localhost:8000/player.html`

## Configuração

**Stitcher**

- `stitcher.origin-url`: URL do serviço da origem
- `stitcher.public.origin-url`: URL do manifesto da origem
- `stitcher.ad-service.url`: URL do AdService
- `stitcher.ad-service.timeout-ms`: timeout máximo entre Stitcher e AdService (padrão: 300)

**AdService**

- `ad-service.catalog.type`: (json) tipo de catálogo, para o caso de outra implementação
- `ad-service.catalog.path`: local do JSON com as campanhas
- `ad-service.segment-target-seconds`: tamanho dos segmentos originais

## API

### Stitcher

`GET /live/{channel}/manifest.m3u8?viewerId={uuid}`

### AdService

`GET /ads?channel=...&maxDuration=...`

## Decisões de projeto

### Catálogo em JSON atrás de CampaignProvider

Antes de iniciar uma API para cadastrar anúncios, preferi manter simples, já que o objetivo do projeto é estudar um SSAI. Por isso mantive um registro de anúncios em um arquivo JSON que é lido logo no começo do programa, com proteção contra campos desconhecidos. O CampaignProvider, no entanto, tem métodos preparados para uma futura implementação com o uso de banco de dados, como o PostgreSQL.

### Estado por espectador e chave do cache

O cache é muito importante, evitando chamar o serviço de anúncios muitas vezes. Por esse motivo usei uma chave com o breakId, o channel e o viewerId. Combinando essas três informações únicas, podemos afirmar que as decisões geradas pelo AdService para aquele espectador são de fato as armazenadas em cache. Não incluí o breakSeconds porque essa informação é redundante em relação ao breakId, que já mostra a diferença entre os intervalos. O armazenamento em cache é feito em memória, usando o Caffeine. As configurações limitam o cache a 1000 entradas e definem um TTL com expireAfterAccess de 2 minutos. Vale destacar que o próprio fallback também fica em cache, o que evita que o serviço seja chamado várias vezes e otimiza a resposta do Stitcher.

### Cálculo do breakId

O cálculo do breakId precisa se manter estável durante todo aquele anúncio. Dessa maneira, o cálculo foi feito usando o mediaSequence, os segmentos já vistos e o tempo decorrido. Para estabilizar foi usado também o Math.round(), com o objetivo de evitar que o tempo decorrido em segmentos seja truncado e desloque o breakId.

MEDIA-SEQUENCE + segmentos vistos − tempo decorrido em segmentos (utiliza o TARGETDURATION do manifesto)

### Fallback e timeout

Latência é o principal desafio a ser combatido quando o assunto é uma live. A ideia de ter um limite para cada requisição ao AdService é necessária principalmente para não prejudicar a experiência do espectador. Por esse motivo, ao criar o RestClient, coloquei um limite que pode ser alterado no properties.

### Sem módulo compartilhado entre os serviços

Para simplificar o projeto e definir bem que cada serviço tem sua própria estrutura. O Stitcher pode usar alguns campos do AdService, mas o próprio AdService pode se conectar a outros serviços de análise de marketing, por isso essa independência. Existe o custo de alguns records duplicados, mas o ganho em interoperabilidade dos módulos supera esse custo.

### EXT-X-DISCONTINUITY-SEQUENCE

Como a janela ao vivo desliza, as tags `EXT-X-DISCONTINUITY` acabam saindo do
manifesto. O stitcher guarda, por espectador e canal, as posições das emendas
ainda na janela e quantas já saíram. O cabeçalho é a soma desse contador com o
valor enviado pela origem.

O estado fica separado do cache de anúncios, porque precisa durar mais que a
decisão sobre um intervalo.

## Observabilidade

### Métricas

As métricas disponíveis no serviço do Stitcher são: `ad.service.call` (outcome=success|error|empty), `ad.service.fallback` (reason=error|timeout|empty) e percentis. A tag outcome=error inclui os fallbacks por timeout. Para acessar as métricas e seus valores use `<stitcher_host>/actuator/metrics/<métrica>`, e para os percentis adicione `.percentile`.

### Logs

Cada log recebe, através do MDC, o viewerId da requisição, facilitando a observabilidade.

## Testes

Cada serviço tem a sua própria suíte. Para rodar os testes e gerar o relatório de cobertura, dentro da pasta de cada um:

```bash
./mvnw verify
```

O relatório do JaCoCo fica em `target/site/jacoco/index.html`.

### O que está coberto

- **AdSplicer:** a troca de segmentos por anúncios, com manifestos de entrada e saída em arquivos, os casos de borda dos intervalos (janela começando no meio, anúncios menores ou do tamanho do intervalo) e o cálculo do `breakId`.
- **SessionAdProvider:** o cache por espectador e por intervalo, a expiração com um relógio falso, o fallback também ficando em cache, a falha que não fica guardada e várias threads pedindo o mesmo intervalo ao mesmo tempo.
- **AdServiceAdProvider:** as métricas de tempo e de fallback para sucesso, erro, timeout e resposta vazia.
- **Controller:** o `viewerId` no MDC durante a chamada e limpo depois (inclusive com exceção) e as respostas 400 para `viewerId` ausente ou inválido.
- **Catálogo:** a validação estrita (campo desconhecido, segmentos fora do tamanho esperado, segmento nulo), que impede o serviço de subir com um catálogo inválido.
- **Descontinuidades:** a contagem das emendas que saem da janela, recargas sem contar em dobro e a soma com o valor da origem.

### Cobertura

| Serviço | Instruções | Branches |
|---|---|---|
| Stitcher | 91% | 90% |
| AdService | 99% | 90% |

O que sobra sem cobertura é, em grande parte, a classe `main` de cada serviço e alguns ramos de tratamento de erro.

## Testes de carga

### Ambiente

Utilizei o k6 para executar os testes de carga, com até 50 VUs e um novo UUID por requisição, forçando uma nova chamada ao AdService. O manifesto utilizado nos testes é fixo, composto por um único intervalo de anúncios de 32 s.

### Como simular falhas

Para a simulação das falhas utilizei o Toxiproxy.

1. Crie um proxy para o AdService e suba o Stitcher apontando para ele:

```bash
toxiproxy-cli create --listen <endereço do proxy> --upstream <endereço original do AdService> ad-service

# suba o Stitcher apontando para o proxy
STITCHER_AD_SERVICE_URL=<url_do_proxy> ./mvnw spring-boot:run
```

2. Execute os testes de tráfego normal:

```bash
k6 run load/load_test.js
```

3. Ative o toxic de latência para os testes de timeout:

```bash
toxiproxy-cli toxic add --type latency --attribute latency=1000 ad-service
k6 run load/load_test.js
```

4. Desligue o proxy para executar os testes de serviço indisponível:

```bash
toxiproxy-cli toggle ad-service
k6 run load/load_test.js
```

### Resultados do teste de carga

| Cenário | Média | p95 | Máx | `ad.service.call` | `ad.service.fallback` | Falhas HTTP |
|---|---|---|---|---|---|---|
| Normal | 11,7 ms | 15,3 ms | 500 ms | `outcome=success`: 1201 | 0 | 0% |
| Lento (latência de 1000 ms no AdService, timeout de 300 ms) | 314,8 ms | 318,3 ms | 1,25 s | `outcome=error`: 1201 | `reason=timeout`: 1201 | 0% |
| Fora do ar (proxy desligado) | 6,0 ms | 8,5 ms | 20,5 ms | `outcome=error`: 1201 | `reason=error`: 1201 | 0% |

Tempos medidos pelo k6 (`http_req_duration`) sobre o manifesto completo, com 1201 requisições por cenário.

### Análise e decisão sobre o timeout

Quando existe uma latência muito maior que o limite no Stitcher, ele cai automaticamente no fallback. Essa decisão foi tomada visando manter a melhor experiência ao cliente. O limite de timeout pode ser alterado na propriedade `stitcher.ad-service.timeout-ms`, sendo definido um timeout padrão de 300 ms, tempo que exige uma resposta rápida do AdService, mas que permite espaço para computação.

O pior cenário esperado é a demora na resposta do AdService, que atingiu p95 de 318 ms. Já o cenário de AdService indisponível obteve p95 de 8,5 ms.

Caso exista uma operação de timeout em produção, o espectador apenas "pagaria" esse tempo uma vez por intervalo, já que nas requisições seguintes o fallback seria retornado do cache.

## Limitações conhecidas

Com o objetivo principal do projeto atendido, algumas funcionalidades ficaram fora do escopo atual, dentre elas o uso do budget definido em cada campanha do AdService e, junto com ele, outras métricas de marketing, como pacing e frequency cap.

Outra limitação é que, por simplicidade, decidi não implementar um codificador/transcodificador no lado do AdService, assumindo que cada segmento de anúncio tem no máximo o tempo de um segmento original. Essa troca de 1 para 1 pode ocasionar erros caso os segmentos de um anúncio sejam maiores que o target duration do manifesto original. No caso deste repositório, por se tratar de uma simples reprodução, isso não é um problema: cada anúncio é validado na subida do serviço, evitando que um segmento tenha mais que ~4 s, admitindo uma tolerância máxima de 0,5 s. Apenas o último segmento de cada anúncio pode ter uma duração menor que os outros.

O estado das descontinuidades fica em memória: reiniciar o stitcher, passar mais de 5 minutos sem requisições ou exceder 1000 entradas zera a contagem, e o número pode diminuir. Com várias instâncias, seria preciso um armazenamento compartilhado (ex.: Redis). A origem precisa enviar `EXT-X-MEDIA-SEQUENCE`.

## Roadmap

- [] AdScorer e PriorityScorer: implementar novos scores para selecionar anúncios mais personalizados ao cliente.
- [] Adicionar um pequeno modelo de regressão logística usando ONNX para aprimorar a seleção de anúncios.
- [] Adicionar rastreio de eventos: qual usuário viu até o final o anúncio e qual saiu no meio.