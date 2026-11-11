# Padronização de idioma — inventário (Fase 1)

Inventário somente leitura de todo nome definido pelo projeto que está em inglês ou misturado
com português. A lista é **ponto de partida**: os nomes finais serão aplicados nas fases
seguintes após aprovação.

Regras de referência: seção A.1 (tudo em português sem acentos em identificadores) e seção A.2
(lista fechada de exceções em inglês) do prompt de padronização.

Risco:

- **alto** — quebra contrato externo (rota, JSON, parâmetro de consulta, coluna/chave de
  configuração consumida por front-end, banco ou ambiente).
- **médio** — classe, método ou constante interna; refatoração ampla mas sem efeito externo.
- **baixo** — variável local, parâmetro de método, comentário ou nome de teste.

Resumo por tipo (quantidade de itens):

| Tipo | Itens | Alto | Médio | Baixo |
| --- | ---: | ---: | ---: | ---: |
| Rotas | 7 | 7 | 0 | 0 |
| Campos JSON (entrada + saída + erros) | 76 | 76 | 0 | 0 |
| Parâmetros de consulta e partes de multipart | 8 | 8 | 0 | 0 |
| Classes e interfaces (código principal) | 31 | 0 | 31 | 0 |
| Classes e interfaces (testes) | 11 | 0 | 11 | 0 |
| Métodos, campos, constantes (código principal) | ~190 (agrupados em 60 linhas) | 0 | 55 | 5 |
| Métodos de teste | ~73 (agrupados em 17 linhas) | 0 | 0 | 17 |
| Banco — tabelas e colunas | 40 | 40 | 0 | 0 |
| Banco — índices, constraints e view | 20 | 20 | 0 | 0 |
| Configuração (prefixos, chaves `app.*`, campos `*Properties`) | 42 | 42 | 0 | 0 |
| Documentação e arquivos | 6 | 4 | 2 | 0 |
| **Total** | **~424** | **~197** | **~110** | **~22** |

Itens de **risco alto** (todos eles aparecem nas tabelas 1 a 4, 9 a 11 abaixo):

1. Prefixo de rota `/api/v1/public` → `/api/v1/publico` (inclusive o matcher em
   `SegurancaConfig`).
2. Três rotas quebradas: `/{id}/observacaos`, `/{id}/vulneravel-area`,
   `/{id}/encaminhamento-text` e `/export.csv`.
3. 20 campos JSON de entrada (incluindo a parte multipart `data` → `dados`).
4. ~56 campos JSON de saída e de erro.
5. 7 parâmetros de consulta da listagem/exportação.
6. 1 tabela (`ocorrencia_internal_observacao`) e 39 colunas em inglês nas migrations V1/V2.
7. 19 índices/constraints e os 12 alias da view `v_indicadores`.
8. 4 prefixos e 19 chaves `app.*` + os campos das 5 classes `*Properties`.
9. README: 12 rotas descritas que **não existem** no código.

Itens mantidos por decisão (não são erros): `status`, `OcorrenciaStatus`, enum values
(`RECEBIDA`, `LIXO_COMUM` etc. — já em português), nomes de variáveis de ambiente,
pacote raiz `territorio_limpo_api`, migrations `V1__init_schema.sql` e
`V2__occurrence_idempotency.sql` (arquivos imutáveis). Ver seção 14.

---

## 1. Rotas

| Nome atual | Nome proposto | Onde aparece | Risco |
| --- | --- | --- | --- |
| `/api/v1/public` | `/api/v1/publico` | `PublicOcorrenciaController` (`@RequestMapping`) | alto |
| `/api/v1/public/**` | `/api/v1/publico/**` | `SegurancaConfig` (`permitAll`) | alto |
| `POST /api/v1/admin/ocorrencias/{id}/observacaos` | `POST .../{id}/observacoes` | `AdminOcorrenciaController` | alto |
| `PATCH /api/v1/admin/ocorrencias/{id}/vulneravel-area` | `PATCH .../{id}/area-vulneravel` | `AdminOcorrenciaController` | alto |
| `GET /api/v1/admin/ocorrencias/{id}/encaminhamento-text` | `GET .../{id}/texto-encaminhamento` | `AdminOcorrenciaController` | alto |
| `GET /api/v1/admin/ocorrencias/export.csv` | `GET .../exportacao.csv` | `OcorrenciaExportController` | alto |
| Tabela do README: `/api/v1/public/occurrences`, `/api/v1/admin/occurrences`, `/{id}/photos`, `/{id}/photos/{photoId}`, `/{id}/priority`, `/{id}/vulnerable-area`, `/{id}/location`, `/{id}/notes`, `/{id}/referral-text`, `/{id}/referrals`, `/export.csv`, `/indicators` | Reescrever a partir do código real (rotas em português da seção A.4) | `README.md` § Endpoints | alto |

Rotas sem mudança (confirmadas corretas): `GET/POST /api/v1/admin/ocorrencias`,
`GET /{id}`, `GET /{id}/fotos`, `DELETE /{id}/fotos/{fotoId}`,
`PATCH /{id}/status`, `PATCH /{id}/prioridade`, `PATCH /{id}/localizacao`,
`POST /{id}/encaminhamentos`, `GET /api/v1/admin/indicadores`, `GET /actuator/health`.

## 2. Campos JSON — entrada

| Nome atual | Nome proposto | Onde aparece | Risco |
| --- | --- | --- | --- |
| `data` (parte multipart) | `dados` | `PublicOcorrenciaController.create`, `TratadorGlobalExcecoes` (nome do campo em erro de validação), `PublicOcorrenciaIntegrationTest`, README | alto |
| `type` | `tipo` | `PublicOcorrenciaRequest`, `AdminOcorrenciaDetail`, `AdminOcorrenciaListItem`, `AdminOcorrenciaFilter` | alto |
| `estimatedVolume` | `volumeEstimado` | `PublicOcorrenciaRequest`, `AdminOcorrenciaDetail`, `AdminOcorrenciaListItem` | alto |
| `collectionAcesso` | `acessoColeta` | `PublicOcorrenciaRequest`, `AdminOcorrenciaDetail`, `AdminOcorrenciaListItem` | alto |
| `drenagemRisk` | `riscoDrenagem` | `PublicOcorrenciaRequest`, `AdminOcorrenciaDetail`, `AdminOcorrenciaListItem` | alto |
| `observacaos` | `observacoes` | `PublicOcorrenciaRequest`, `AdminOcorrenciaDetail`, `AdminOcorrenciaService`, `OcorrenciaSpecifications` (variável) | alto |
| `precisaoMeters` | `precisaoMetros` | `PublicOcorrenciaRequest`, `LocalizacaoConfirmRequest`, `AdminOcorrenciaDetail` | alto |
| `addressText` | `endereco` | `PublicOcorrenciaRequest`, `AdminOcorrenciaDetail`, `AdminOcorrenciaListItem`, `OcorrenciaSqlFixture` | alto |
| `referenciaPoint` | `pontoReferencia` | `PublicOcorrenciaRequest`, `AdminOcorrenciaDetail`, `AdminOcorrenciaListItem`, `OcorrenciaSqlFixture` | alto |
| `inVulneravelArea` | `emAreaVulneravel` | `VulneravelAreaRequest`, `AdminOcorrenciaWorkflowTest`, `PublicOcorrenciaService`/`AdminOcorrenciaService` (parâmetro `inVulneravelArea`) | alto |
| `reason` (prioridade) | `motivo` | `PrioridadeChangeRequest` | alto |
| `body` (observação interna) | `texto` | `ObservacaoCreateRequest`, `AdminOcorrenciaService.addObservacao` | alto |
| `destination` | `destino` | `EncaminhamentoCriarRequisicao`, `EncaminhamentoService` | alto |
| `channel` | `canal` | `EncaminhamentoCriarRequisicao`, `EncaminhamentoService` | alto |
| `referredAt` | `encaminhadoEm` | `EncaminhamentoCriarRequisicao`, `EncaminhamentoService` | alto |
| `protocolNumber` | `numeroProtocolo` | `EncaminhamentoCriarRequisicao`, `EncaminhamentoService` | alto |
| `requestText` | `textoSolicitacao` | `EncaminhamentoCriarRequisicao`, `EncaminhamentoService` | alto |
| `coordinatesPairValid` (deriva de `isCoordinatesPairValid`) | `coordenadasValidas` | `PublicOcorrenciaRequest` (`@AssertTrue`), aparece em `errors[].field` | alto |
| `localizacaoPresent` (deriva de `isLocalizacaoPresent`) | `localizacaoPresente` | `PublicOcorrenciaRequest` (`@AssertTrue`) | alto |
| `hasCoordinates` (método público do record) | `temCoordenadas` | `PublicOcorrenciaRequest`, `AdminOcorrenciaService` | médio |

## 3. Campos JSON — saída e erros

`OcorrenciaCreatedResponse`:

| Nome atual | Nome proposto | Risco |
| --- | --- | --- |
| `number` | `numero` | alto |
| `createdAt` | `criadoEm` | alto |
| `localizacaoSummary` | `resumoLocalizacao` | alto |
| `message` | `mensagem` | alto |
| `fotos.received` | `fotos.recebidas` | alto |
| `fotos.saved` | `fotos.salvas` | alto |
| `fotos.failed` | `fotos.falhas` | alto |
| record `FotoSummary` | `ResumoFotos` | médio |

`AdminOcorrenciaDetail` (e repetição em `AdminOcorrenciaListItem`, que soma
`hasCoordinates` → `comCoordenadas` e `fotoCount` → `contagemFotos`):

| Nome atual | Nome proposto | Risco |
| --- | --- | --- |
| `number`, `createdAt`, `updatedAt` | `numero`, `criadoEm`, `atualizadoEm` | alto |
| `type`, `estimatedVolume`, `collectionAcesso`, `drenagemRisk` | `tipo`, `volumeEstimado`, `acessoColeta`, `riscoDrenagem` | alto |
| `observacaos` | `observacoes` | alto |
| `precisaoMeters`, `addressText`, `referenciaPoint` | `precisaoMetros`, `endereco`, `pontoReferencia` | alto |
| `localizacaoSource` | `origemLocalizacao` | alto |
| `prioridadeReasons[].code` / `[].label` | `codigo` / `rotulo` | alto |
| `prioridadeSetManually`, `manualPrioridadeReason` | `prioridadeManual`, `motivoPrioridadeManual` | alto |
| `inVulneravelArea` | `emAreaVulneravel` | alto |
| `resolvedAt`, `resolvedConfirmedBy`, `resolutionObservacao` | `resolvidaEm`, `resolvidaConfirmadaPor`, `observacaoResolucao` | alto |
| `observacaosInternal` | `observacoesInternas` | alto |
| `historico[].fromStatus` / `.toStatus` | `situacaoAnterior` / `situacaoNova` | alto |
| `historico[].changedBy` / `.changedAt` | `alteradoPor` / `alteradoEm` | alto |
| `encaminhamentos[].destination`, `.channel`, `.referredAt`, `.protocolNumber`, `.requestText`, `.referredBy`, `.createdAt` | `destino`, `canal`, `encaminhadoEm`, `numeroProtocolo`, `textoSolicitacao`, `encaminhadoPor`, `criadoEm` | alto |
| `observacaosInternal[].authorId`, `.body`, `.createdAt` | `autorId`, `texto`, `criadoEm` | alto |
| records `FotoView`, `HistoricoView`, `EncaminhamentoView`, `ObservacaoView`, `PrioridadeReasonView` | `FotoResponse`, `HistoricoResponse`, `EncaminhamentoResponse`, `ObservacaoResponse`, `MotivoPrioridadeResponse` | médio |

`PaginaResponse`: `content` → `conteudo`, `page` → `pagina`, `size` → `tamanho`,
`totalElements` → `totalElementos`, `totalPages` → `totalPaginas` (todos **alto**).

`IndicadoresResponse` (+ aliases correspondentes da view e do `IndicadorRepository`):

| Nome atual | Nome proposto | Risco |
| --- | --- | --- |
| `received` | `recebidas` | alto |
| `inAnalysis` | `emAnalise` | alto |
| `pendingAnalysis` | `pendentesAnalise` | alto |
| `forwardedOrAwaiting` | `encaminhadasOuAguardando` | alto |
| `forwarded` | `encaminhadas` | alto |
| `awaitingService` | `aguardandoAtendimento` | alto |
| `resolved` / `unresolved` | `resolvidas` / `naoSolucionadas` | alto |
| `highPrioridadePending` | `prioridadeAltaPendente` | alto |
| `encaminhamentosWithProtocol` | `comProtocolo` | alto |
| `ocorrenciasWithEncaminhamento` | `ocorrenciasComEncaminhamento` | alto |

(`totalOcorrencias` e `totalEncaminhamentos` já estão corretos.)

Respostas de erro (`TratadorGlobalExcecoes`, `SegurancaConfig.writeProblem`,
`Excecoes`, `ExcecaoApi`, `ErroValidacaoCampo`, `ExcecaoRateLimitExcedido`):

| Nome atual | Nome proposto | Risco |
| --- | --- | --- |
| `errors` (propriedade do Problem Detail) | `erros` | alto |
| `ErroValidacaoCampo.field` / `.message` | `campo` / `mensagem` | alto |
| `retryAfterSeconds` | `segundosAguardarReenvio` (proposto) | alto |
| `correlationId` | `idCorrelacao` | alto |
| `type`, `title`, `status`, `detail`, `instance` (RFC 9457) | **manter** — ver seção 14 | — |

## 4. Parâmetros de consulta e partes

| Nome atual | Nome proposto | Onde aparece | Risco |
| --- | --- | --- | --- |
| `type` | `tipo` | `AdminOcorrenciaController.list`, `OcorrenciaExportController.export` | alto |
| `hasCoordinates` | `comCoordenadas` | idem | alto |
| `from` | `de` | idem | alto |
| `to` | `ate` | idem | alto |
| `q` | `busca` | idem | alto |
| `page` | `pagina` | `AdminOcorrenciaController.list` | alto |
| `size` | `tamanho` | `AdminOcorrenciaController.list` | alto |
| `fotos` (parte multipart) | manter `fotos` | `PublicOcorrenciaController` | — |

## 5. Classes e interfaces — código principal

| Nome atual | Nome proposto | Onde aparece | Risco |
| --- | --- | --- | --- |
| `PublicOcorrenciaController` | `OcorrenciaPublicaController` | pacote `ocorrencia` | médio |
| `PublicOcorrenciaService` (+ records internos `CreationResult`, `NormalizedData`) | `OcorrenciaPublicaService` (+ `ResultadoCriacao`, `DadosNormalizados`) | pacote `ocorrencia` | médio |
| `PublicOcorrenciaRequest` | `OcorrenciaPublicaRequest` | pacote `ocorrencia.dto` | médio |
| `AdminOcorrenciaController` | `OcorrenciaAdminController` | pacote `ocorrencia` | médio |
| `AdminOcorrenciaService` | `OcorrenciaAdminService` | pacote `ocorrencia` | médio |
| `AdminOcorrenciaFilter` | `OcorrenciaAdminFiltro` | pacote `ocorrencia` | médio |
| `AdminOcorrenciaListItem` | `OcorrenciaAdminItemResponse` | pacote `ocorrencia.dto` | médio |
| `AdminOcorrenciaDetail` | `OcorrenciaAdminDetalheResponse` | pacote `ocorrencia.dto` | médio |
| `OcorrenciaCreatedResponse` | `OcorrenciaCriadaResponse` | pacote `ocorrencia.dto` | médio |
| `VulneravelAreaRequest` | `AreaVulneravelRequest` | pacote `ocorrencia.dto` | médio |
| `StatusChangeRequest` | `MudancaStatusRequest` (ver seção 14) | pacote `ocorrencia.dto` | médio |
| `PrioridadeChangeRequest` | `MudancaPrioridadeRequest` | pacote `ocorrencia.dto` | médio |
| `LocalizacaoConfirmRequest` | `ConfirmacaoLocalizacaoRequest` | pacote `ocorrencia.dto` | médio |
| `ObservacaoCreateRequest` | `ObservacaoCriarRequisicao` (alinhar com `EncaminhamentoCriarRequisicao`) | pacote `ocorrencia.dto` | médio |
| `OcorrenciaType` | `TipoOcorrencia` | pacote `ocorrencia` (+ testes) | médio |
| `OcorrenciaSpecifications` | `EspecificacoesOcorrencia` | pacote `ocorrencia` (+ export) | médio |
| `PrioridadeCalculator` | `CalculadoraPrioridade` | pacote `prioridade` (+ testes) | médio |
| `PrioridadeResult` | `ResultadoPrioridade` | pacote `prioridade` | médio |
| `PrioridadeReason` | `MotivoPrioridade` | pacote `prioridade` (+ export, service) | médio |
| `FotoProcessor` | `ProcessadorFoto` | pacote `foto` (+ testes) | médio |
| `EncaminhamentoTextGenerator` | `GeradorTextoEncaminhamento` | pacote `encaminhamento` (+ testes) | médio |
| `OcorrenciaInternalObservacao` / `...Repository` | `OcorrenciaObservacaoInterna` / `...Repository` | pacote `observacao` | médio |
| `RateLimitProperties` | `LimiteEnvioProperties` | pacote `config` | médio |
| `AuthProperties` | `AutenticacaoProperties` | pacote `config` | médio |
| `StorageProperties` | `ArmazenamentoProperties` | pacote `config` | médio |
| `ExcecaoRateLimitExcedido` | `ExcecaoLimiteEnvioExcedido` | pacote `common` | médio |
| `RateLimitProperties.ipHeader`… (campos) | ver seção 11 | pacote `config` | médio |

Mantidos (ja corretos ou exceção A.2): `OcorrenciaStatus` (`status` é termo permitido),
`Ocorrencia`, `OcorrenciaFoto`, `OcorrenciaEncaminhamento`, `OcorrenciaStatusHistorico`,
`IndicadorController`, `IndicadorRepository`, `IndicadoresResponse`,
`EncaminhamentoCriarRequisicao`, `SegurancaConfig`, `CorsProperties`, `TurnstileProperties`,
`VerificacaoConfiguracaoProducao`, `TratadorGlobalExcecoes`, `PaginaResponse`,
`ResolvedorIpCliente`, `LimitadorEnvioPublico`, `VerificadorTurnstile`, `ClienteStorage*`,
`Excecoes`, `ExcecaoApi`, `ExcecaoStorage`, `ExcecaoFotoInvalida`, `FotoProcessada`,
`NormalizadorTexto`, `RelogioConfig`, `TextoCsv`, `OcorrenciaExportService`,
`TerritorioLimpoApiApplication` e pacotes (`abuse`, `common`, `config`, `export`,
`foto`, `historico`, `indicadores`, `observacao`, `ocorrencia`, `prioridade`,
`encaminhamento`, `storage` — todos em português).

> Observação: o pacote `abuse` está em inglês. Não aparece na lista de exceções →
> propor `abuse` → `abuso` (ver seção 14).

## 6. Classes e interfaces — testes

| Nome atual | Nome proposto | Risco |
| --- | --- | --- |
| `PublicOcorrenciaIntegrationTest` | `OcorrenciaPublicaIntegracaoTest` | médio |
| `PublicOcorrenciaRateLimitTest` | `OcorrenciaPublicaLimiteEnvioTest` | médio |
| `AdminOcorrenciaWorkflowTest` | `OcorrenciaAdminFluxoTest` | médio |
| `EncaminhamentoIntegrationTest` | `EncaminhamentoIntegracaoTest` | médio |
| `IndicadorIntegrationTest` | `IndicadoresIntegracaoTest` | médio |
| `OcorrenciaExportIntegrationTest` | `OcorrenciaExportacaoIntegracaoTest` | médio |
| `OcorrenciaSchemaTest` | `OcorrenciaEsquemaTest` | médio |
| `PrioridadeCalculatorTest` | `CalculadoraPrioridadeTest` | médio |
| `EncaminhamentoTextGeneratorTest` | `GeradorTextoEncaminhamentoTest` | médio |
| `FotoProcessorTest` | `ProcessadorFotoTest` | médio |
| `OcorrenciaSqlFixture` (apoio) | `PreparadorOcorrenciaSql` | médio |

Mantidos: `TerritorioLimpoApiApplicationTests`, `OcorrenciaRepositoryTest`,
`AdminSegurancaTest` (`admin` é exceção A.2), `OcorrenciaSchemaTest`'s peers
`LimitadorEnvioPublicoTest`, `VerificadorTurnstileTest`, `TextoCsvTest`.

## 7. Métodos, campos, constantes e variáveis — código principal

(regra geral aplicada a todos: `create`→`criar`, `find`→`buscar`, `list`→`listar`,
`detail`→`detalhe`, `normalize`→`normalizar`, `generate`→`gerar`, `process`→`processar`,
`verify`→`verificar`, `upload`→`enviar`, `delete`→`remover`, `label`→`rotulo`,
`reason(s)`→`motivo(s)`, `score`→`pontuacao`, `errors`→`erros`, `message`→`mensagem`,
`path`→`caminho`, `content`→`conteudo`, `field`→`campo`; `get`/`is`/`set`,
`findBy`/`existsBy`/`countBy`/`OrderBy` permanecem por serem convenções de framework)

| Classe / local | Nomes atuais → propostos | Risco |
| --- | --- | --- |
| `Excecoes` | `badRequest`→`requisicaoInvalida`, `unauthorized`→`naoAutenticado`, `forbidden`→`acessoNegado`, `notFound`→`naoEncontrado`, `payloadTooLarge`→`arquivoGrandeDemais`, `serviceUnavailable`→`servicoIndisponivel` (`conflict`, `unprocessable`→`regraNegocioNaoAtendida`) | médio |
| `ExcecaoApi` | campo `title`→`titulo`, `errors`→`erros`, parâmetro `detail`→`detalhe` (`status` mantido) | médio |
| `ExcecaoRateLimitExcedido` | `retryAfterSeconds`→`segundosAguardarReenvio` | médio |
| `ErroValidacaoCampo` | `field`→`campo`, `message`→`mensagem` | médio |
| `NormalizadorTexto` | `normalize`→`normalizar`, `hasControlCharacters`→`temCaracteresDeControle`, `hasText`→`temTexto` | médio |
| `TextoCsv` | `neutralize`→`neutralizar` | médio |
| `RelogioConfig` | bean `clock()`→`relogio()` | médio |
| `TratadorGlobalExcecoes` | métodos `handle*`→`tratar*`, parâmetros `problem`→`problema`, `type`→`tipo`, `errors`→`erros`, `field`→`campo`, `correlationId`→`idCorrelacao` | médio |
| `PaginaResponse` | `from(page)`→`de(page)` | médio |
| `ClienteStorage` / `ClienteStorageSupabase` | `isConfigured`→`estaConfigurado`, `upload`→`enviar`, `delete`→`remover`, `signedUrl`→`urlAssinada`, `objectUri`→`uriObjeto`, `baseUrl`→`urlBase`, `ttlSeconds`→`segundosValidade`, campos `properties`→`propriedades`, `restClient`→`clienteRest`, `requestFactory`→`fabricaRequisicao`, variável `signed`→`assinada` | médio |
| `VerificadorTurnstile` | `verify`→`verificar`, `configure`→`configurar`, campo `properties`→`propriedades`, `response`→`resposta` (o corpo do form `secret`/`response` é contrato do fornecedor — manter) | médio |
| `ResolvedorIpCliente` | `resolve`→`resolver`, `headerName`→`nomeCabecalho`, `headerValue`→`valorCabecalho`, `first`→`primeiro`, `remote`→`remoto` | médio |
| `LimitadorEnvioPublico` | `tryConsume`→`tentarConsumir`, `cleanupIfNeeded`→`limparSeNecessario`, `secondsToWait`→`segundosDeEspera`, `bucket()`→`novoBucket()` (`bucket` é exceção A.2), `Entry`→`Entrada`, `lastUsed`→`ultimoUso`, constantes `CLEANUP_THRESHOLD`→`LIMIAR_LIMPEZA`, campo `perIpBuckets`→`bucketsPorIp`, `entryTtl`→`ttlEntrada` | médio |
| `PublicOcorrenciaController` | `create`→`criar`, `parseIdempotencyKey`→`interpretarChaveIdempotencia`, campos `rateLimiter`→`limitadorEnvio`, `clientIpResolver`→`resolvedorIpCliente`, `turnstileVerifier`→`verificadorTurnstile`, variável `result`→`resultado`, `replay`→`reenvio` | médio |
| `AdminOcorrenciaController` | `list`→`listar`, `detail`→`detalhe`, `changeStatus`→`alterarSituacao`, `changePrioridade`→`alterarPrioridade`, `changeVulneravelArea`→`alterarAreaVulneravel`, `confirmLocalizacao`→`confirmarLocalizacao`, `addObservacao`→`adicionarObservacao`, `deleteFoto`→`removerFoto`, `encaminhamentoText`→`textoEncaminhamento`, `createEncaminhamento`→`criarEncaminhamento` | médio |
| `OcorrenciaExportController` | `export`→`exportar` | médio |
| `PublicOcorrenciaService` | `create`→`criar`, `findReplay`→`buscarReenvio`, `replay`→`reproduzirRegistro`, `buildOcorrencia`→`montarOcorrencia`, `processFotos`→`processarFotos`, `normalizeAndValidate`→`normalizarEValidar`, `validateText`→`validarTexto`, `localizacaoSummary`→`resumoLocalizacao`, `messageFor`→`mensagemPara`, `removeUploaded`→`removerEnviados`, constante `RECEIVED_MESSAGE`→`MENSAGEM_RECEBIMENTO`; variáveis `data`→`dados`, `existing`→`existente`, `received/saved/failed`→`recebidas/salvas/falhas`, `path`→`caminho`, `stored`→`gravada`, `processed`→`processadas` | médio |
| `AdminOcorrenciaService` | `list`→`listar`, `detail`→`detalhe`, `changeStatus`→`alterarSituacao`, `changePrioridade`→`alterarPrioridade`, `changeVulneravelArea`→`alterarAreaVulneravel`, `confirmLocalizacao`→`confirmarLocalizacao`, `addObservacao`→`adicionarObservacao`, `deleteFoto`→`removerFoto`, `fotoCounts`→`contagensDeFoto`, `toListItem`→`paraItem`, `toDetail`→`paraDetalhe`, `toEncaminhamentoView`→`paraRespostaEncaminhamento`, `fotoViews`→`respostasFoto`, `signedUrlOrNull`→`urlAssinadaOuNula`, `find`→`buscar`, `lock`→`bloquear`, `normalize`→`normalizar`, `normalizeRequired`→`normalizarObrigatorio`; variáveis `reasons`→`motivos`, `reason`→`motivo`, `observacaos`→`observacoes`, `from/to`→`anterior/novo`, `reopening`→`reabrindo`, `views`→`respostas` | médio |
| `Ocorrencia` (entidade) | `applyPrioridade`→`aplicarPrioridade`, `applyManualPrioridade`→`aplicarPrioridadeManual`, `markResolved`→`marcarResolvida`, `clearResolution`→`limparResolucao`, `touch`→`registrarAtualizacao`, `create`→`criar` | médio |
| `OcorrenciaStatusHistorico` | `create`→`criar` | médio |
| `OcorrenciaFoto` | `create`→`criar` | médio |
| `OcorrenciaInternalObservacao` | `create`→`criar` | médio |
| `OcorrenciaEncaminhamento` | `create`→`criar` | médio |
| `OcorrenciaRepository` | `findByNumero` mantido (prefixo `findBy` é exceção), `findByIdForUpdate`→`findByIdComBloqueio` (tem `@Query`) | médio |
| `OcorrenciaFotoRepository` | `countByOcorrenciaIds` mantido (`countBy` é exceção), `countGroupedByOcorrencia`→`contarAgrupadoPorOcorrencia` (tem `@Query`), `findByIdAndOcorrenciaId` mantido (derivado) | médio |
| `OcorrenciaEncaminhamentoRepository` | `countGroupedByOcorrencia`→`contarAgrupadoPorOcorrencia`, `protocolHistoricoOrderedByEncaminhadoEm`→`protocolosHistoricoOrdenadoPorEncaminhadoEm` (ambos com `@Query`) | médio |
| `EncaminhamentoService` | `generateText`→`gerarTexto`, `create`→`criar`, `find`→`buscar`, `required`→`obrigatorio`, `optional`→`opcional`; variáveis `destination/channel/protocolNumber/requestText/referredAt`→`destino/canal/numeroProtocolo/textoSolicitacao/encaminhadoEm` | médio |
| `EncaminhamentoTextGenerator` | `generate`→`gerar`, `appendLine`→`adicionarLinha`, `acessoLabel`→`rotuloAcesso`, constante `DATE_TIME`→`FORMATADOR_DATA_HORA` | médio |
| `OcorrenciaExportService` | `writeCsv`→`escreverCsv`, `print`→`imprimir`, `toCountMap`→`paraMapaContagem`, `lastProtocols`→`ultimosProtocolos`, constantes `HEADERS`→`CABECALHOS`, `UTF8_BOM`→`BOM_UTF8`, `DATE_TIME`→`FORMATADOR_DATA_HORA` | médio |
| `IndicadorRepository` | `load`→`carregar` | médio |
| `OcorrenciaSpecifications` | `from(filter)`→`de(filter)`, `escapeLike`→`escaparCuringa` | médio |
| `PrioridadeCalculator` | `calculate`→`calcular`, `levelFor`→`nivelPara`; constantes `DRAINAGE_RISK_YES_POINTS`→`PONTOS_RISCO_DRENAGEM_SIM`, `DRAINAGE_RISK_UNKNOWN_POINTS`→`PONTOS_RISCO_DRENAGEM_INCERTO`, `OBSTRUCTION_TYPE_POINTS`→`PONTOS_OBSTRUCAO`, `LARGE_VOLUME_POINTS`→`PONTOS_VOLUME_GRANDE`, `MEDIUM_VOLUME_POINTS`→`PONTOS_VOLUME_MEDIO`, `DIFFICULT_ACCESS_POINTS`→`PONTOS_ACESSO_DIFICIL`, `IMPOSSIBLE_ACCESS_POINTS`→`PONTOS_ACESSO_IMPOSSIVEL`, `VULNERABLE_AREA_POINTS`→`PONTOS_AREA_VULNERAVEL`, `HIGH_PRIORITY_THRESHOLD`→`LIMIAR_PRIORIDADE_ALTA`, `MEDIUM_PRIORITY_THRESHOLD`→`LIMIAR_PRIORIDADE_MEDIA`; parâmetros/variáveis `type`→`tipo`, `estimatedVolume`→`volumeEstimado`, `collectionAcesso`→`acessoColeta`, `drenagemRisk`→`riscoDrenagem`, `inVulneravelArea`→`emAreaVulneravel`, `score`→`pontuacao`, `reasons`→`motivos` | médio |
| `PrioridadeReason` / `EnumRotulado` | `label`→`rotulo` (campo, método e interface), `fromCode`→`deCodigo` | médio |
| `FotoProcessor` | `process`→`processar`, `readBytes`→`lerBytes`, `isJpeg`→`eJpeg`, `isPng`→`ePng`, `decode`→`decodificar`, `readOrientation`→`lerOrientacao`, `applyOrientation`→`aplicarOrientacao`, `transform`→`transformar`, `resize`→`redimensionar`, `toRgb`→`paraRgb`, `encodeJpeg`→`codificarJpeg`; constantes `MAX_FILE_SIZE_BYTES`→`TAMANHO_MAXIMO_BYTES`, `MAX_PHOTOS`→`MAXIMO_FOTOS`, `MAX_SIDE_PIXELS`→`LADO_MAXIMO_PIXELS`, `JPEG_QUALITY`→`QUALIDADE_JPEG`, `JPEG_MAGIC`/`PNG_MAGIC`→`ASSINATURA_JPEG`/`ASSINATURA_PNG` | médio |
| `FotoProcessada` | `content`→`conteudo`, `contentType`→`tipoConteudo` | médio |
| `AdminOcorrenciaFilter` | `type`→`tipo`, `hasCoordinates`→`comCoordenadas`, `from`→`de`, `to`→`ate`, `query`→`busca` (`status` mantido) | médio |
| `PublicOcorrenciaRequest` | ver campos JSON (seção 2) + `hasCoordinates`→`temCoordenadas` | médio |
| `OcorrenciaCreatedResponse` / `AdminOcorrencia*` | ver seção 3 | médio |
| Classes `*Properties` | ver seção 11 | médio |
| `SegurancaConfig` | `roleFromAppMetadata`→`papelDoAppMetadata`, `applyIssuer`→`aplicarEmissor`, `writeProblem`→`escreverProblema`, `docsEnabled`→`documentacaoHabilitada`, variável `role`→`papel`, `appMetadata`→`metadadosApp` (mantém `app_metadata`, claim do fornecedor) | médio |

Observações:

- Nomes de **variáveis locais e parâmetros** em inglês em todo o restante do código
  (services, controllers, testes) seguem a mesma regra e serão traduzidos junto com as
  classes acima; não foram listados um a um para não inflar esta tabela, mas a regra é
  obrigatória na Fase 3.
- `storage` (campo/variável) → `armazenamento`; `bucket` mantido (exceção A.2).

## 8. Métodos de teste (nomes → português, com `@DisplayName` em português)

| Classe | Métodos atuais → propostos (exemplos) | Risco |
| --- | --- | --- |
| `OcorrenciaPublicaIntegracaoTest` | `createsWithAddressOnly`→`registraApenasComEndereco`, `createsWithGps`→`registraComGps`, `rejectsWithoutLocalizacao`→`rejeitaSemLocalizacao`, `rejectsIncompleteCoordinates`→`rejeitaCoordenadasIncompletas`, `idempotentReplay`→`reenvioIdempotente`, `savesFoto`→`salvaFoto`, `storageFailureStillCreates`→`falhaDeArmazenamentoNaoImpedeRegistro`, `rejectsTooManyFotos`→`rejeitaMaisDeTresFotos`, `rejectsInvalidFoto`→`rejeitaFotoInvalida`, `rejectsInvalidIdempotencyKey`→`rejeitaChaveIdempotenciaInvalida` | baixo |
| `OcorrenciaPublicaLimiteEnvioTest` | `blocksAfterLimit`→`bloqueiaAposLimite` | baixo |
| `OcorrenciaAdminFluxoTest` | `commonTransitionWritesHistorico`→`transicaoComumGravaHistorico`, `sameStatusIsConflict`→`mesmoStatusGeraConflito`, `resolvedRequiresObservacao`→`resolverExigeObservacao`, `resolvedFillsResolution`→`resolverPreencheResolucao`, `reopeningClearsResolution`→`reabrirLimpaResolucao`, `manualPrioridade`→`prioridadeManual`, `vulneravelAreaRecalculatesPrioridade`→`areaVulneravelRecalculaPrioridade` | baixo |
| `AdminSegurancaTest` | `rejectsWithoutToken`→`rejeitaSemToken`, `rejectsWithoutAdminClaim`→`rejeitaSemPapelAdmin`, `acceptsAdminClaim`→`aceitaPapelAdmin`, `healthIsPublic`→`healthEhPublico` | baixo |
| `EncaminhamentoIntegracaoTest` | `returnsEncaminhamentoText`→`devolveTextoEncaminhamento`, `createsEncaminhamentoWithoutChangingStatus`→`criaSemAlterarSituacao`, `usesProvidedTextAndProtocol`→`usaTextoEProtocoloInformados` | baixo |
| `IndicadoresIntegracaoTest` | `indicadoresMatchKnownData`→`indicadoresRefletemDadosConhecidos` | baixo |
| `OcorrenciaExportacaoIntegracaoTest` | `exportsCsv`→`exportaCsv` | baixo |
| `OcorrenciaEsquemaTest` | `acceptsManualLocalizacao`→`aceitaLocalizacaoManual`, `rejectsIncompleteCoordinates`→`rejeitaCoordenadasIncompletas`, `rejectsGpsWithoutCoordinates`→`rejeitaGpsSemCoordenadas`, `rejectsWithoutLocalizacao`→`rejeitaSemLocalizacao`, `rejectsCoordinatesOutOfRange`→`rejeitaCoordenadasForaDaFaixa`, `rejectsResolvedWithoutConfirmation`→`rejeitaResolucaoSemConfirmacao`, `acceptsResolvedWithConfirmation`→`aceitaResolucaoComConfirmacao`, `rejectsDuplicatedClientRequestId`→`rejeitaIdRequisicaoClienteDuplicado`, `acceptsInitialHistorico`→`aceitaHistoricoInicial` | baixo |
| `OcorrenciaRepositoryTest` | `persistsAndReloads`→`persisteERecarrega`, `findsByClientRequestId`→`buscaPorIdRequisicaoCliente` | baixo |
| `CalculadoraPrioridadeTest` | `noCriteriaIsLow`→`semCriterioEhBaixa`, `drenagemRiskYes`→`riscoDrenagemSim`, `drenagemRiskUnknown`→`riscoDrenagemIncerto`, `obstructionType`→`tipoObstrucao`, `volumeWeights`→`pesosDeVolume`, `acessoWeights`→`pesosDeAcesso`, `vulneravelArea`→`areaVulneravel`, `mediumThreshold`→`limiarDeMedia`, `highThreshold`→`limiarDeAlta`, `combinedCriteriaIsHigh`→`criteriosCombinadosGeramAlta`, `allCriteria`→`todosOsCriterios`, `reasonsAreImmutable`→`motivosSaoImutaveis` | baixo |
| `GeradorTextoEncaminhamentoTest` | `generatesText`→`geraTexto`, `includesCoordinatesAndMap`→`incluiCoordenadasEMapa`, `omitsMissingValues`→`omiteValoresAusentes` | baixo |
| `ProcessadorFotoTest` | `reencodesAndResizesJpeg`→`reencodaERedimensionaJpeg`, `acceptsPng`→`aceitaPng`, `stripsExif`→`removeExif`, `rejectsFakeImage`→`rejeitaImagemFalsa`, `rejectsOversizedFoto`→`rejeitaFotoGrandeDemais`, `rejectsEmptyFoto`→`rejeitaFotoVazia`, auxiliares `jpeg`/`png`/`encode`/`file`/`injectExif`→`gerarJpeg`/`gerarPng`/`codificar`/`arquivo`/`injetarExif` | baixo |
| `LimiteEnvioPublicoTest` | `blocksAfterPerIpLimit`→`bloqueiaAposLimitePorIp`, `differentIpsHaveIndependentLimits`→`ipsDiferentesTemLimitesIndependentes`, `blocksAfterGlobalLimit`→`bloqueiaAposLimiteGlobal`, `disabledNeverBlocks`→`desligadoNuncaBloqueia` | baixo |
| `VerificadorTurnstileTest` | `acceptsValidToken`→`aceitaTokenValido`, `rejectsInvalidToken`→`rejeitaTokenInvalido`, `rejectsMissingToken`→`rejeitaTokenAusente`, `failsClosedWhenServiceIsDown`→`falhaFechadoSeServidorCair`, `disabledSkipsVerification`→`desligadoPulaVerificacao` | baixo |
| `TextoCsvTest` | `neutralizesFormulaCharacters`→`neutralizaCaracteresDeFormula`, `keepsRegularText`→`mantemTextoComum` | baixo |
| `TerritorioLimpoApiApplicationTests` | `contextLoads`→`contextoCarrega` | baixo |
| `PreparadorOcorrenciaSql` | `insertValidManualLocalizacao`→`inserirLocalizacaoManualValida`, `insert`→`inserir`, `OcorrenciaRow`→`LinhaOcorrencia`, campos `localizacaoSource`→`origemLocalizacao`, `addressText`→`endereco`, `referenciaPoint`→`pontoReferencia`, `status` mantido, `resolvedAt`→`resolvidaEm`, `resolvedConfirmedBy`→`resolvidaConfirmadaPor`, `resolutionObservacao`→`observacaoResolucao`, auxiliares `literal`/`number`/`timestamp`→`literal`/`numero`/`dataHora` | baixo |

Também em testes: JSONs de entrada/previstos (`estimatedVolume`, `drenagemRisk`,
`precisaoMeters`, `addressText`, `referenciaPoint`, `inVulneravelArea`) e asserções de
saída (`$.number`, `$.createdAt`, `$.localizacaoSummary`, `$.message`, `$.fotos.received`,
`$.fotos.saved`, `$.fotos.failed`, `$.received`, `$.inAnalysis`, `$.destination`,
`$.channel`, `$.referredBy`, `$.requestText`, `$.protocolNumber`,
`$.prioridadeSetManually`, `$.errors[0].field`, `$.errors[0].message`) — todos **alto**
porque são contrato.

## 9. Banco — tabelas e colunas (migrations V1 e V2 → nova migration V3)

| Atual | Proposto | Tabela | Risco |
| --- | --- | --- | --- |
| tabela `ocorrencia_internal_observacao` | `ocorrencia_observacao_interna` | — | alto |
| `number` | `numero` | `ocorrencia` | alto |
| `created_at` | `criado_em` | `ocorrencia`, `ocorrencia_foto`, `ocorrencia_encaminhamento`, `ocorrencia_internal_observacao` | alto |
| `updated_at` | `atualizado_em` | `ocorrencia` | alto |
| `type` | `tipo` | `ocorrencia` | alto |
| `estimated_volume` | `volume_estimado` | `ocorrencia` | alto |
| `collection_acesso` | `acesso_coleta` | `ocorrencia` | alto |
| `drenagem_risk` | `risco_drenagem` | `ocorrencia` | alto |
| `observacaos` | `observacoes` | `ocorrencia` | alto |
| `precisao_meters` | `precisao_metros` | `ocorrencia` | alto |
| `address_text` | `endereco` | `ocorrencia` | alto |
| `referencia_point` | `ponto_referencia` | `ocorrencia` | alto |
| `localizacao_source` | `origem_localizacao` | `ocorrencia` | alto |
| `prioridade_reasons` | `motivos_prioridade` | `ocorrencia` | alto |
| `prioridade_set_manually` | `prioridade_manual` | `ocorrencia` | alto |
| `manual_prioridade_reason` | `motivo_prioridade_manual` | `ocorrencia` | alto |
| `in_vulneravel_area` | `em_area_vulneravel` | `ocorrencia` | alto |
| `client_request_id` | `id_requisicao_cliente` | `ocorrencia` | alto |
| `resolved_at` | `resolvida_em` | `ocorrencia` | alto |
| `resolved_confirmed_by` | `resolvida_confirmada_por` | `ocorrencia` | alto |
| `resolution_observacao` | `observacao_resolucao` | `ocorrencia` | alto |
| `storage_path` | `caminho_armazenamento` | `ocorrencia_foto` | alto |
| `content_type` | `tipo_conteudo` | `ocorrencia_foto` | alto |
| `size_bytes` | `tamanho_bytes` | `ocorrencia_foto` | alto |
| `from_status` | `situacao_anterior` | `ocorrencia_status_historico` | alto |
| `to_status` | `situacao_nova` | `ocorrencia_status_historico` | alto |
| `changed_by` | `alterado_por` | `ocorrencia_status_historico` | alto |
| `changed_at` | `alterado_em` | `ocorrencia_status_historico` | alto |
| `destination` | `destino` | `ocorrencia_encaminhamento` | alto |
| `channel` | `canal` | `ocorrencia_encaminhamento` | alto |
| `referred_at` | `encaminhado_em` | `ocorrencia_encaminhamento` | alto |
| `protocol_number` | `numero_protocolo` | `ocorrencia_encaminhamento` | alto |
| `request_text` | `texto_solicitacao` | `ocorrencia_encaminhamento` | alto |
| `referred_by` | `encaminhado_por` | `ocorrencia_encaminhamento` | alto |
| `author_id` | `autor_id` | `ocorrencia_internal_observacao` | alto |
| `body` | `corpo` | `ocorrencia_internal_observacao` | alto |

Mantidos: `id`, `ocorrencia_id`, `latitude`, `longitude`, `prioridade`, `status`,
`observacao`, `prioridade` (índice), enum values em banco (`RECEBIDA`, `EM_ANALISE`,
`LIXO_COMUM`, `PEQUENO`, `NORMAL`, `SIM`… — todos já em português; **nenhuma troca de
valor de enum é necessária**).

## 10. Banco — índices, constraints e view

| Atual | Proposto | Risco |
| --- | --- | --- |
| índice `ix_ocorrencia_created_at` | `ix_ocorrencia_criado_em` | alto |
| índice `ix_ocorrencia_type` | `ix_ocorrencia_tipo` | alto |
| índice `ix_ocorrencia_priority` | `ix_ocorrencia_prioridade` | alto |
| índice `ix_ocorrencia_coordinates` | `ix_ocorrencia_coordenadas` | alto |
| índice `ux_ocorrencia_client_request_id` | `ux_ocorrencia_id_requisicao_cliente` | alto |
| índice `ix_internal_observacao_ocorrencia` | `ix_observacao_interna_ocorrencia` | alto |
| constraint `ck_ocorrencia_type` | `ck_ocorrencia_tipo` | alto |
| constraint `ck_ocorrencia_access` | `ck_ocorrencia_acesso` | alto |
| constraint `ck_ocorrencia_drainage` | `ck_ocorrencia_drenagem` | alto |
| constraint `ck_ocorrencia_location_source` | `ck_ocorrencia_origem_localizacao` | alto |
| constraint `ck_ocorrencia_priority` | `ck_ocorrencia_prioridade` | alto |
| constraint `ck_ocorrencia_coordinates_pair` | `ck_ocorrencia_par_coordenadas` | alto |
| constraint `ck_ocorrencia_location_present` | `ck_ocorrencia_localizacao_presente` | alto |
| constraint `ck_ocorrencia_location_source_coordinates` | `ck_ocorrencia_origem_localizacao_coordenadas` | alto |
| constraint `ck_ocorrencia_accuracy` | `ck_ocorrencia_precisao` | alto |
| constraint `ck_ocorrencia_resolved_fields` | `ck_ocorrencia_campos_resolucao` | alto |
| constraint `ck_ocorrencia_foto_size` | `ck_ocorrencia_foto_tamanho` | alto |
| constraint `ck_history_from_status` | `ck_historico_situacao_anterior` | alto |
| constraint `ck_history_to_status` | `ck_historico_situacao_nova` | alto |
| unique `ocorrencia_number_key` | `ocorrencia_numero_key` | alto |
| unique `ocorrencia_foto_storage_path_key` | `ocorrencia_foto_caminho_armazenamento_key` | alto |
| PK `ocorrencia_internal_observacao_pkey` | `ocorrencia_observacao_interna_pkey` | alto |
| FK `ocorrencia_internal_observacao_ocorrencia_id_fkey` | `ocorrencia_observacao_interna_ocorrencia_id_fkey` | alto |
| view `v_indicadores` (alias `received`, `in_analysis`, `pending_analysis`, `forwarded_or_awaiting`, `forwarded`, `awaiting_service`, `resolved`, `unresolved`, `high_prioridade_pending`, `encaminhamentos_with_protocol`, `ocorrencias_with_encaminhamento`) | mesmos alias em português (`recebidas`, `em_analise`, `pendentes_analise`, `encaminhadas_ou_aguardando`, `encaminhadas`, `aguardando_atendimento`, `resolvidas`, `nao_solucionadas`, `prioridade_alta_pendente`, `encaminhamentos_com_protocolo`, `ocorrencias_com_encaminhamento`); nome da view mantido; lógica idêntica | alto |

Constraints e índices mantidos (já em português ou termo permitido):
`ck_ocorrencia_volume`, `ck_ocorrencia_status`, `ck_ocorrencia_latitude_range`,
`ck_ocorrencia_longitude_range`, `ix_ocorrencia_foto_ocorrencia`,
`ix_historico_ocorrencia`, `ix_encaminhamento_ocorrencia`.

Fora de escopo: os nomes `*_not_null` que o próprio PostgreSQL gera para as
colunas `NOT NULL` (aparecem no `pg_constraint` a partir do PG 17). São nomes
gerados pelo banco a partir do nome da coluna, não definidos pelo projeto — e
não são renomeáveis via `ALTER CONSTRAINT`. Na prática, alguns ainda citam a
coluna antiga (ex.: `ocorrencia_foto_storage_path_not_null`) até que a coluna
seja recriada; nenhum código os referencia.

## 11. Configuração — prefixos, chaves `app.*` e campos `*Properties`

(as variáveis de ambiente alimentadoras **não mudam** — exceção A.2 item 4)

| Atual | Proposto | Onde aparece | Risco |
| --- | --- | --- | --- |
| prefixo `app.rate-limit` | `app.limite-envio` | `application.yml`, `application-test.yml`, `RateLimitProperties` | alto |
| prefixo `app.auth` | `app.autenticacao` | `application.yml`, `application-prod.yml`, `AuthProperties` | alto |
| prefixo `app.storage` | `app.armazenamento` | `application.yml`, `application-test.yml`, `application-prod.yml`, `StorageProperties` | alto |
| `app.cors.allowed-origins` | `app.cors.origens-permitidas` | `application*.yml`, `CorsProperties` | alto |
| `app.auth.jwks-uri` | `app.autenticacao.uri-jwks` | yml + `AuthProperties.jwksUri`→`uriJwks` | alto |
| `app.auth.jwt-secret` | `app.autenticacao.segredo-jwt` | yml + `jwtSecret`→`segredoJwt` | alto |
| `app.auth.issuer` | `app.autenticacao.emissor` | yml + `issuer`→`emissor` | alto |
| `app.auth.admin-role-claim` | `app.autenticacao.claim-papel-admin` (ver seção 14) | yml + `adminRoleClaim`→`claimPapelAdmin` | alto |
| `app.auth.admin-role-value` | `app.autenticacao.valor-papel-admin` | yml + `adminRoleValue`→`valorPapelAdmin` | alto |
| `app.storage.supabase-url` | manter (fornecedor) | yml + `StorageProperties.supabaseUrl` | — |
| `app.storage.service-key` | `app.armazenamento.chave-servico` | yml + `serviceKey`→`chaveServico` | alto |
| `app.storage.bucket` | manter (`bucket` é exceção) | yml + `StorageProperties.bucket` | — |
| `app.storage.signed-url-ttl` | `app.armazenamento.ttl-url-assinada` | yml + `signedUrlTtl`→`ttlUrlAssinada` | alto |
| `app.storage.connect-timeout` | `app.armazenamento.timeout-conexao` | yml + `connectTimeout`→`timeoutConexao` | alto |
| `app.storage.read-timeout` | `app.armazenamento.timeout-leitura` | yml + `readTimeout`→`timeoutLeitura` | alto |
| `app.rate-limit.enabled` | `app.limite-envio.habilitado` | yml + `enabled`→`habilitado` | alto |
| `app.rate-limit.per-ip-limit` | `app.limite-envio.limite-por-ip` | yml + `perIpLimit`→`limitePorIp` | alto |
| `app.rate-limit.per-ip-window` | `app.limite-envio.janela-por-ip` | yml + `perIpWindow`→`janelaPorIp` | alto |
| `app.rate-limit.global-limit` | `app.limite-envio.limite-global` | yml + `globalLimit`→`limiteGlobal` | alto |
| `app.rate-limit.global-window` | `app.limite-envio.janela-global` | yml + `globalWindow`→`janelaGlobal` | alto |
| `app.rate-limit.ip-header` | `app.limite-envio.cabecalho-ip` | yml + `ipHeader`→`cabecalhoIp` | alto |
| `app.rate-limit.entry-ttl` | `app.limite-envio.ttl-entrada` | yml + `entryTtl`→`ttlEntrada` | alto |
| `app.turnstile.enabled` | `app.turnstile.habilitado` | yml + `TurnstileProperties.enabled`→`habilitado` | alto |
| `app.turnstile.secret` | `app.turnstile.segredo` | yml + `TurnstileProperties.secret`→`segredo` | alto |
| `app.turnstile.verify-url` | `app.turnstile.url-verificacao` | yml + `verifyUrl`→`urlVerificacao` | alto |
| `app.turnstile.connect-timeout` / `.read-timeout` | `app.turnstile.timeout-conexao` / `.timeout-leitura` | yml + `connectTimeout`/`readTimeout` | alto |
| nomes de variáveis de ambiente (`DB_URL`, `SUPABASE_*`, `TURNSTILE_*`, `RATE_LIMIT_*`, `CORS_ALLOWED_ORIGINS`, `ADMIN_ROLE_*`, `PORT`) | **manter** | `application*.yml`, `.env.example`, README | — |

## 12. Documentação e arquivos

| Atual | Proposto | Onde aparece | Risco |
| --- | --- | --- | --- |
| Tabela de endpoints em inglês (12 rotas inexistentes) | Reescrever a partir do código (seção 1) | `README.md` | alto |
| Nome do bucket `occurrence-photos` (README e `.env.example`) vs padrão `ocorrencia-photos` (`application.yml`) vs `ocorrencia-fotos` (`StorageProperties`) | Unificar em um só valor (proposta: `ocorrencia-fotos`) — é valor de configuração, não identificador; confirmar antes | README, `.env.example`, `application.yml`, `StorageProperties` | alto |
| Referência à view `v_indicators` (2 ocorrências) | `v_indicadores` | `README.md`, `docs/DECISIONS.md` | médio |
| `docs/DECISIONS.md` | `docs/DECISOES.md` (renomear e ajustar referências no README) | raiz, README | médio |
| Nomes de método/mensagem do README (`received/saved/failed`, `Idempotency-Key`… ) | Traduzir os que forem do projeto; manter cabeçalhos HTTP | `README.md` | médio |
| Comentários em inglês (`# syntax=docker/dockerfile:1` é diretriz do Docker — manter) | Demais comentários já estão em português | `Dockerfile`, `docker-compose.yml` | baixo |

## 13. Exceções confirmadas (não alterar)

Conforme lista fechada A.2: sufixos/estereótipos Java (`Controller`, `Service`,
`Repository`, `Config`, `Properties`, `Request`, `Response`, `Test`), `get/is/set`,
`findBy/existsBy/countBy/OrderBy`, anotações e bibliotecas; cabeçalhos HTTP
(`Authorization`, `Content-Type`, `Idempotency-Key`, `X-Turnstile-Token`,
`X-Forwarded-For`, `Retry-After`, `Content-Disposition`), métodos HTTP, `v1`, claims
`sub`/`iss`/`app_metadata`/`app_role`; termos `status`, `token`, `login`, `captcha`,
`upload`, `download`, `backend`, `frontend`, `bucket`, `admin`, `GPS`, `CSV`, `JWT`,
`CORS`, `IP`, `URL`, `API`, `JSON`, `EXIF`, `DTO`; fornecedores `Supabase`, `Turnstile`,
`Cloudflare`, `Flyway`, `Docker`, `Bucket4j` e variáveis de ambiente; pacote raiz
`territorio_limpo_api`.

Contratos de fornecedor que permanecem em inglês (não são nossos nomes):
chaves da resposta do Supabase (`signedURL`, `expiresIn`), cabeçalho `x-upsert`,
parâmetros do form do Turnstile (`secret`, `response`), campos do Problem Details
RFC 9457 (`type`, `title`, `status`, `detail`, `instance`).

## 14. Decisões registradas (aprovadas na Fase 1)

Critério geral adotado: **tudo em português**, exceto a lista fechada A.2 e palavras em
inglês que já são de uso corrente no português (ex.: `status`, `timeout`, `ttl`, `token`,
`login`, `upload`).

1. **Problem Details RFC 9457**: campos do padrão RFC mantidos
   (`type`, `title`, `status`, `detail`, `instance`). Só as extensões próprias do projeto
   são traduzidas: `errors`→`erros`, `retryAfterSeconds`→`segundosAguardarReenvio`,
   `correlationId`→`idCorrelacao`.
2. **`status` e `OcorrenciaStatus`**: mantidos (termo consolidado). A coluna `status` no
   banco também permanece.
3. **Classe `StatusChangeRequest`** → `MudancaStatusRequest` (depende do item 2).
4. **`claim`**: mantido em `claim-papel-admin` / `claimPapelAdmin` (termo JWT).
5. **`timeout` e `ttl`**: mantidos por serem de uso corrente — chaves
   `connect-timeout`→`timeout-conexao`, `read-timeout`→`timeout-leitura`,
   `signed-url-ttl`→`ttl-url-assinada`, `entry-ttl`→`ttl-entrada`.
6. **Pacote `abuse`** → `abuso`.
7. **`secret`** (`TurnstileProperties`) → `segredo` (não é uso corrente em português);
   os parâmetros do formulário do Turnstile (`secret`, `response`) permanecem, pois são
   contrato do fornecedor.
8. **Valor do bucket padrão** unificado em `ocorrencia-fotos`
   (antes: `occurrence-photos` no README/.env.example, `ocorrencia-photos` no
   `application.yml`, `ocorrencia-fotos` no `StorageProperties`).
9. **Nomes de arquivo das migrations V1/V2**: imutáveis (checksum do Flyway), ficam em
   inglês. A V3 já nasce com nome em português
   (`V3__padronizar_nomes_em_portugues.sql`).
10. **Testes de contrato (Fase 7)**: a lista de termos proibidos do
    `NomenclaturaContratoTest` será derivada desta tabela.
