# Território Limpo — API

Backend do **Território Limpo**, sistema para registrar e acompanhar pontos de descarte irregular de resíduos em Petrópolis/RJ. O projeto faz parte de um estágio em saúde da família e tem como objetivo apoiar a equipe na identificação, priorização e encaminhamento dessas ocorrências.

Este repositório contém **apenas a API**. O painel e o formulário público são consumidos por um frontend separado.

## O que a API faz

- Registro público de ocorrências, sem conta e sem dados pessoais, com localização por GPS ou endereço e até 3 fotos.
- Fila administrativa protegida por login (Supabase Auth) para consultar, filtrar, priorizar, atualizar situação e registrar encaminhamentos.
- Texto pronto de solicitação para encaminhamento a um serviço municipal.
- Exportação CSV compatível com Excel em português.
- Indicadores agregados de acompanhamento.
- Fotos em bucket privado, acessadas por URLs assinadas de curta duração.

A API **não** afirma que um órgão recebeu a solicitação, que uma coleta foi agendada ou que o problema foi resolvido. Essas informações só aparecem quando a equipe registra a confirmação.

## Requisitos

- **Java 21** ou superior.
- **Maven** (o projeto inclui o Maven Wrapper, então não é necessário instalar o Maven).
- **PostgreSQL 17** (ou 18) para desenvolvimento local, ou uma instância do **Supabase** em produção.
- **Docker** opcional, para o banco local e para os testes de integração.
- Conta no **Supabase** para produção (banco, bucket de fotos e autenticação).

## Execução local

1. Suba o banco de desenvolvimento:

   ```bash
   docker compose up -d
   ```

   O `docker-compose.yml` cria o banco `territorio_limpo` em `localhost:5432` com usuário/senha `postgres`/`postgres`.

2. Copie `.env.example` para `.env` e ajuste os valores. O arquivo `.env` não é versionado. Em desenvolvimento a aplicação lê esse arquivo automaticamente (`spring.config.import`), no formato `CHAVE=valor`.

3. Inicie a aplicação no perfil `dev`:

   ```bash
   ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
   ```

   No Windows (PowerShell):

   ```powershell
   .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"
   ```

4. Verifique a saúde da aplicação:

   ```bash
   curl http://localhost:8080/actuator/health
   ```

   Resposta esperada: `{"status":"UP"}`.

O Flyway aplica as migrations automaticamente na inicialização. A documentação interativa (Swagger UI) fica disponível **somente no perfil `dev`**, em `http://localhost:8080/swagger-ui.html`.

> Sem as variáveis do Supabase, o registro de ocorrências continua funcionando e as fotos falham de forma controlada: a ocorrência é criada e a resposta informa quantas fotos foram salvas.

## Variáveis de ambiente

Todas as configurações vêm de variáveis de ambiente. Nenhum segredo deve ser versionado.

| Variável | Obrigatória | Descrição |
| --- | --- | --- |
| `DB_URL` | sim | URL JDBC do PostgreSQL, por exemplo `jdbc:postgresql://localhost:5432/territorio_limpo`. |
| `DB_USER` | sim | Usuário do banco. |
| `DB_PASSWORD` | sim | Senha do banco. |
| `DB_MIGRATION_URL` | não | URL JDBC da conexão **separada** das migrations (Flyway). Quando definida, `DB_MIGRATION_USER`/`DB_MIGRATION_PASSWORD` são usados nela; sem ela, o Flyway usa `DB_URL`/`DB_USER`/`DB_PASSWORD`. Obrigatória quando a API usar o papel `territorio_api`. |
| `DB_MIGRATION_USER` | com `DB_MIGRATION_URL` | Usuário da conexão de migração (dono do schema). |
| `DB_MIGRATION_PASSWORD` | com `DB_MIGRATION_URL` | Senha da conexão de migração. |
| `SUPABASE_URL` | prod | URL do projeto Supabase (usada pelo Storage). |
| `SUPABASE_SERVICE_KEY` | prod | Chave **service role** do Supabase. Mantenha apenas no servidor. |
| `SUPABASE_BUCKET` | não | Nome do bucket privado de fotos. Padrão: `ocorrencia-photos`. |
| `SUPABASE_JWKS_URI` | prod* | Endpoint JWKS do Supabase (chaves assimétricas). Forma recomendada. |
| `SUPABASE_JWT_SECRET` | prod* | Segredo HS256 legado do Supabase. Alternativa ao JWKS. |
| `SUPABASE_JWT_ISSUER` | prod | Emissor esperado do token, por exemplo `https://SEU_PROJETO.supabase.co/auth/v1`. |
| `ADMIN_ROLE_CLAIM` | não | Claim de papel dentro de `app_metadata`. Padrão: `app_role`. |
| `ADMIN_ROLE_VALUE` | não | Valor que identifica administrador. Padrão: `ADMIN`. |
| `CORS_ALLOWED_ORIGINS` | prod | Origens permitidas, separadas por vírgula. Sem curinga em produção. |
| `TURNSTILE_ENABLED` | não | Liga a verificação do Cloudflare Turnstile. Padrão: `false` (em `prod`, `true`). |
| `TURNSTILE_SECRET` | com Turnstile | Segredo do Turnstile. |
| `RATE_LIMIT_ENABLED` | não | Liga o limite de envios. Padrão: `true`. |
| `RATE_LIMIT_PER_IP_LIMIT` | não | Envios por IP na janela. Padrão: `5`. |
| `RATE_LIMIT_PER_IP_WINDOW` | não | Janela por IP. Padrão: `1h`. |
| `RATE_LIMIT_GLOBAL_LIMIT` | não | Envios totais na janela global. Padrão: `100`. |
| `RATE_LIMIT_GLOBAL_WINDOW` | não | Janela global. Padrão: `1h`. |
| `RATE_LIMIT_IP_HEADER` | não | Cabeçalho de proxy confiável para obter o IP. Padrão: `X-Forwarded-For`. |
| `PORT` | não | Porta HTTP. Padrão: `8080`. |

\* Em produção, configure **JWKS ou** o segredo HS256. O JWKS é o mais indicado.

O IP usado no rate limit nunca é gravado nem registrado em log. Ele é lido apenas do cabeçalho configurado em `RATE_LIMIT_IP_HEADER`.

## Configuração do Supabase

1. **Banco de dados**: crie um projeto no Supabase. Use a URL de conexão JDBC do projeto em `DB_URL` (prefira a conexão pooled, porta `6543`, quando disponível). As migrations do Flyway criam as tabelas, os índices, a view `v_indicadores` e aplicam a segurança do Supabase (RLS + policies do papel `territorio_api` em `V4`/`V5`). O roteiro completo — incluindo o que só se faz no painel e a ordem de produção — está em [`docs/SUPABASE_ARQUITETURA.md`](docs/SUPABASE_ARQUITETURA.md), complementando [`docs/CONFIGURACAO_SUPABASE.md`](docs/CONFIGURACAO_SUPABASE.md).

2. **Bucket privado de fotos**:
   - Crie um bucket chamado `ocorrencia-photos`.
   - **Desmarque** a opção de bucket público.
   - Não crie policies públicas. A API usa a chave service role e devolve URLs assinadas com validade de cerca de 10 minutos.

3. **Usuário administrador**:
   - Crie o usuário em **Authentication → Users**.
   - Em **Raw App Meta Data**, informe o papel de administrador:

     ```json
     { "app_role": "ADMIN" }
     ```

   - A API lê `app_metadata.app_role`. Usuários sem esse valor recebem `403`.

4. **JWT**: a API usa **JWKS se `SUPABASE_JWKS_URI` existir; caso contrário, o segredo HS256 (`SUPABASE_JWT_SECRET`)**. Como decidir:
   - Abra `https://SEU_PROJECT_ID.supabase.co/auth/v1/.well-known/jwks.json` no navegador.
   - Se `keys` tiver conteúdo (chaves assimétricas): use **JWKS**, com `SUPABASE_JWKS_URI` apontando para essa URL e `SUPABASE_JWT_ISSUER=https://SEU_PROJECT_ID.supabase.co/auth/v1`.
   - Se `keys` vier vazio (`{"keys":[]}`): use o **segredo HS256**, copiando-o de **Project Settings → API → JWT Secret** para `SUPABASE_JWT_SECRET`, e configure o mesmo emissor acima.
   - Configure no máximo um dos dois. Em produção, JWKS é a forma recomendada.

   **Algoritmo de assinatura**: os projetos novos do Supabase assinam com **ES256**
   (curva EC P-256), não com RS256. Confira olhando o campo `alg` de cada chave no
   `jwks.json` — o valor esperado hoje é `"alg":"ES256"`:

   ```json
   { "keys": [ { "kty": "EC", "crv": "P-256", "alg": "ES256", "kid": "..." } ] }
   ```

   No modo JWKS a API aceita **ES256 e RS256** (cobrindo tanto projetos novos quanto
   antigos); no modo segredo, apenas **HS256**. Tokens com outro algoritmo, emissor
   diferente do `SUPABASE_JWT_ISSUER`, expirados ou assinados por chave desconhecida
   recebem `401`. Em desenvolvimento, `logging.level.org.springframework.security.oauth2=DEBUG`
   (já ligado no perfil `dev`) mostra o motivo da rejeição — sem imprimir token nem chave.

   No início do log a API informa qual decoder ficou ativo (`JWKS`, `HS256` ou `nenhum`) — sem mostrar URL, chave ou senha.

## Endpoints principais

### Públicos

| Método | Caminho | Descrição |
| --- | --- | --- |
| `POST` | `/api/v1/public/occurrences` | Registra uma ocorrência (`multipart/form-data`). |
| `GET` | `/actuator/health` | Saúde da aplicação. |

No `POST` público:

- Parte `data`: JSON com `type`, `estimatedVolume`, `collectionAcesso`, `drenagemRisk` e, opcionalmente, `observacaos`, `latitude`, `longitude`, `precisaoMeters`, `addressText` e `referenciaPoint`.
- Parte `photos`: até 3 arquivos de imagem, com no máximo 5 MB cada.
- Cabeçalho `Idempotency-Key` (UUID): opcional; reenvios com a mesma chave devolvem `200` com o registro original.
- Cabeçalho `X-Turnstile-Token`: obrigatório quando o Turnstile está ativo.

As fotos são reorientadas, reduzidas para no máximo 1600 px no maior lado, convertidas para JPEG (qualidade 0,82) e têm EXIF/GPS removidos antes do armazenamento.

### Administrativos

Todos exigem `Authorization: Bearer <token>` com papel `ADMIN`.

| Método | Caminho | Descrição |
| --- | --- | --- |
| `GET` | `/api/v1/admin/occurrences` | Lista paginada com filtros. |
| `GET` | `/api/v1/admin/occurrences/{id}` | Detalhe com histórico, encaminhamentos, notas internas e fotos. |
| `GET` | `/api/v1/admin/occurrences/{id}/photos` | Fotos com URLs assinadas. |
| `DELETE` | `/api/v1/admin/occurrences/{id}/photos/{photoId}` | Remove uma foto. |
| `PATCH` | `/api/v1/admin/occurrences/{id}/status` | Atualiza a situação e registra histórico. |
| `PATCH` | `/api/v1/admin/occurrences/{id}/priority` | Ajusta a prioridade manualmente. |
| `PATCH` | `/api/v1/admin/occurrences/{id}/vulnerable-area` | Marca/desmarca área vulnerável. |
| `PATCH` | `/api/v1/admin/occurrences/{id}/location` | Confirma ou corrige a localização. |
| `POST` | `/api/v1/admin/occurrences/{id}/notes` | Adiciona observação interna. |
| `GET` | `/api/v1/admin/occurrences/{id}/referral-text` | Gera o texto de solicitação sem gravar. |
| `POST` | `/api/v1/admin/occurrences/{id}/referrals` | Registra um encaminhamento. |
| `GET` | `/api/v1/admin/occurrences/export.csv` | Exporta CSV com os mesmos filtros da listagem. |
| `GET` | `/api/v1/admin/indicators` | Indicadores agregados. |

Filtros da listagem e da exportação: `status`, `type`, `priority`, `hasCoordinates`, `from`, `to`, `q`. A listagem também aceita `page` e `size` (máximo 100).

### Situações

`RECEBIDA`, `EM_ANALISE`, `ENCAMINHADA`, `AGUARDANDO_ATENDIMENTO`, `RESOLVIDA`, `NAO_SOLUCIONADA`.

Para mudar para `RESOLVIDA`, é obrigatório enviar uma observação de confirmação de que o local foi atendido. Reabrir uma ocorrência resolvida também exige justificativa.

### Erros

Os erros seguem o padrão **RFC 9457 (Problem Details)**, em português do Brasil. Exemplo:

```json
{
  "type": "urn:territorio-limpo:error:validation",
  "title": "Dados inválidos",
  "status": 400,
  "detail": "Verifique os campos informados e tente novamente.",
  "instance": "/api/v1/public/occurrences"
}
```

A API não devolve stack trace, SQL ou detalhes internos. Cada erro inesperado recebe um `correlationId` para apoio ao suporte.

## Testes

```bash
./mvnw verify
```

- Testes unitários rodam sempre.
- Testes de integração usam **Testcontainers** e precisam de Docker; sem Docker eles são ignorados automaticamente (`disabledWithoutDocker`).

## Deploy com Docker

O `Dockerfile` é multi-stage: compila com Maven/Java 21 e executa em uma imagem JRE 21 Alpine, com usuário sem privilégios e `HEALTHCHECK` no `/actuator/health`.

```bash
docker build -t territorio-limpo-api .
docker run --rm -p 8080:8080 --env-file .env territorio-limpo-api
```

Em produção, use o perfil `prod` (`SPRING_PROFILES_ACTIVE=prod`). Nesse perfil a aplicação falha na inicialização se faltar alguma configuração obrigatória (JWT, Storage ou CORS), evitando subir um ambiente inseguro.

Recomendações de produção:

- Termine TLS no proxy/balanceador e encaminhe apenas o cabeçalho de IP configurado.
- Restrinja `CORS_ALLOWED_ORIGINS` ao domínio do painel.
- Mantenha `SUPABASE_SERVICE_KEY` e `SUPABASE_JWT_SECRET` apenas no servidor.
- Não habilite o Swagger fora do perfil `dev`.

## Privacidade e LGPD

- A API não armazena nome, CPF, telefone, e-mail nem IP do morador.
- Observações do morador são usadas para descrever o ponto e podem aparecer no texto de encaminhamento e no CSV; notas internas da equipe **nunca** são exportadas.
- Logs registram apenas identificadores e eventos, sem coordenadas, endereços, observações ou nomes de arquivos.
- O bucket de fotos é privado e o acesso é feito por URLs assinadas de curta duração.

## Estrutura do projeto

```text
src/main/java/territorio_limpo_api/
├── abuse/          # rate limit, Turnstile e resolução de IP
├── common/         # erros, normalização de texto e utilitários
├── config/         # propriedades tipadas, segurança e verificação de produção
├── export/         # exportação CSV
├── historico/      # histórico de situação
├── indicadores/    # indicadores (view v_indicators)
├── observacao/     # observações internas
├── ocorrencia/     # domínio, endpoints público e administrativo
├── foto/           # processamento e armazenamento de fotos
├── prioridade/     # cálculo de prioridade
├── encaminhamento/ # encaminhamentos e texto de solicitação
└── storage/        # cliente do Supabase Storage
```

As decisões de implementação estão registradas em [`docs/DECISIONS.md`](docs/DECISIONS.md).
