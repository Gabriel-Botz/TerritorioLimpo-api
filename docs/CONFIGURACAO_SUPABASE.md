# Configuração do Supabase — API e front

Como ligar o **Território Limpo** a um projeto do Supabase: banco, Storage, JWT e
variáveis de ambiente. Este documento é o roteiro operacional; o contrato HTTP
está em [`API-FRONT.md`](API-FRONT.md). A arquitetura de segurança do banco
(papéis, RLS e conexões) está em [`SUPABASE_ARQUITETURA.md`](SUPABASE_ARQUITETURA.md).

> **Regra de ouro:** nenhum segredo é versionado. Os valores reais vivem só em
> `.env` (API) e `.env.local` (front), ambos ignorados pelo Git. Nunca cole
> senha de banco, `service_role` ou JWT secret em código, commit, issue ou log.

## 1. Quem usa o quê

| Variável | Onde obter (painel do Supabase) | Quem usa |
| --- | --- | --- |
| `DB_URL` | **Connect → Session pooler**: host `db.SEU_PROJECT_ID.supabase.co`, porta `6543`, banco `postgres` | API |
| `DB_USER` | **Connect → Session pooler**: usuário `postgres.SEU_PROJECT_ID` | API |
| `DB_PASSWORD` | **Connect → Session pooler**: senha (ou *Database → Settings*) | API |
| `SUPABASE_URL` | **Project Settings → API → Project URL** | API |
| `SUPABASE_SERVICE_KEY` | **Project Settings → API → `service_role`** (secret; só no servidor) | API |
| `SUPABASE_BUCKET` | **Storage** — bucket privado `ocorrencia-photos` | API |
| `SUPABASE_JWKS_URI` | `https://SEU_PROJECT_ID.supabase.co/auth/v1/.well-known/jwks.json` | API |
| `SUPABASE_JWT_SECRET` | **Project Settings → API → JWT Secret** (alternativa ao JWKS) | API |
| `SUPABASE_JWT_ISSUER` | `https://SEU_PROJECT_ID.supabase.co/auth/v1` | API |
| `CORS_ALLOWED_ORIGINS` | URL do front publicado (ex.: `https://seudominio.netlify.app`) | API |
| `TURNSTILE_ENABLED` / `TURNSTILE_SECRET` | Cloudflare → Turnstile (opcional) | API |
| `RATE_LIMIT_*` | Valores de limite/janela (opcionais) | API |
| `VITE_API_URL` | URL da API publicada | front |
| `VITE_SUPABASE_URL` | Mesmo *Project URL* do `SUPABASE_URL` | front |
| `VITE_SUPABASE_ANON_KEY` | **Project Settings → API → `anon` public** | front |
| `VITE_TURNSTILE_SITE_KEY` | Cloudflare → Turnstile *site key* (opcional) | front |

O front recebe **apenas** chaves públicas (`anon`, URL, site key do Turnstile).
A `service_role` e a senha do banco nunca aparecem no front.

## 2. Passo a passo

### 2.1 Painel (já feito neste projeto)

1. Bucket privado `ocorrencia-photos` (opção *public bucket* desmarcada).
2. Cadastro aberto desligado em **Authentication → Providers**.
3. Usuário admin criado com `app_metadata` = `{ "app_role": "ADMIN" }`.

### 2.2 API

```powershell
# Windows (PowerShell), na pasta TerritorioLimpo-api
Copy-Item .env.example .env
notepad .env      # preencha os valores reais; mantenha o formato CHAVE=valor
```

Em desenvolvimento a aplicação lê o `.env` automaticamente
(`spring.config.import=optional:file:.env[.properties]`). O arquivo é opcional:
sem ele a API sobre com os padrões locais.

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"
```

No log de início confira as três linhas de diagnóstico (sem valores sensíveis):

```text
Storage do Supabase configurado: sim
Decoder de JWT: JWKS
Banco: conectado
```

### 2.3 Front

```powershell
# na pasta TerritorioLimpo-web
Copy-Item .env.example .env.local
notepad .env.local
npm run dev
```

Se faltar `VITE_SUPABASE_URL` ou `VITE_SUPABASE_ANON_KEY`, o console de
desenvolvimento mostra o que falta e a tela de login exibe
*"Login não configurado neste ambiente"* — o restante do site segue funcionando.

### 2.4 Armadilhas comuns do `DB_URL`

| Sintoma | Causa | Correção |
| --- | --- | --- |
| `Failed to determine a suitable driver class` | URL no formato `postgresql://` ou `jdbc://` | Usar `jdbc:postgresql://HOST:5432/postgres?sslmode=require` |
| `password authentication failed for user "postgres"` | Usuário sem sufixo ou senha errada | Usuário `postgres.SEU_PROJECT_ID` (session pooler) e a senha do banco |
| `prepared statement "S_1" already exists` | Transaction pooler (`aws-0-…pooler.supabase.com:6543`) + prepared statements do JDBC | Acrescentar `&prepareThreshold=0` na `DB_URL` |
| `Storage … 401` na API do Storage | `SUPABASE_URL` com path colado (ex.: `/rest/v1/`) | A `SUPABASE_URL` é só a raiz: `https://SEU_PROJECT_ID.supabase.co` |
| Host `db.SEU_PROJECT_ID.supabase.co` não conecta | Só resolve em IPv6 | Usar o host IPv4 `aws-0-REGION.pooler.supabase.com:6543` |

`DB_URL` de exemplo com tudo certo:

```properties
DB_URL=jdbc:postgresql://aws-0-REGION.pooler.supabase.com:6543/postgres?sslmode=require&prepareThreshold=0
DB_USER=postgres.SEU_PROJECT_ID
```

## 3. JWKS ou segredo HS256?

1. Abra `https://SEU_PROJECT_ID.supabase.co/auth/v1/.well-known/jwks.json`.
2. **`keys` com conteúdo** → use **JWKS**: `SUPABASE_JWKS_URI` = essa URL e
   `SUPABASE_JWT_ISSUER=https://SEU_PROJECT_ID.supabase.co/auth/v1`.
3. **`keys` vazio** (`{"keys":[]}`) → use **HS256**: copie o *JWT Secret* para
   `SUPABASE_JWT_SECRET` e use o mesmo emissor acima.
4. Configure **um** dos dois. Em produção, JWKS é o recomendado. A API informa
   qual ficou ativo no log (`Decoder de JWT: JWKS/HS256/nenhum`).

## 4. Roteiro de testes com `curl`

Nada de valor real no histórico do shell: use variáveis.

```bash
export API=http://localhost:8080
export SUPABASE_URL=https://SEU_PROJECT_ID.supabase.co
export SUPABASE_ANON_KEY='...'      # anon public, só neste shell
export ADMIN_TOKEN='...'            # token de login do admin
export TOKEN_SEM_PAPEL='...'        # token de usuário sem app_role
export FOTO=./exemplo.jpg
```

### 4.1 Saúde

```bash
curl -s "$API/actuator/health"
# esperado: {"status":"UP"}
```

### 4.2 Ocorrência sem foto e com foto

```bash
# sem foto
curl -s -X POST "$API/api/v1/public/ocorrencias" \
  -H "Idempotency-Key: $(uuidgen 2>/dev/null || cat /proc/sys/kernel/random/uuid)" \
  -F 'data={"type":"ENTULHO","estimatedVolume":"MEDIO","collectionAcesso":"NORMAL","drenagemRisk":"NAO_SEI","addressText":"Rua das Flores, 100"};type=application/json'
# esperado: "fotos": {"received":0,"saved":0,"failed":0}

# com foto
curl -s -X POST "$API/api/v1/public/ocorrencias" \
  -F 'data={"type":"ENTULHO","estimatedVolume":"MEDIO","collectionAcesso":"NORMAL","drenagemRisk":"NAO_SEI","latitude":-22.505,"longitude":-43.178};type=application/json' \
  -F "fotos=@$FOTO;type=image/jpeg"
# esperado: "fotos": {"received":1,"saved":1,"failed":0}
```

Confirme no painel (**Storage → ocorrencia-photos**) que o arquivo está lá e que
o bucket continua **privado**.

### 4.3 Admin: 401 sem token, 200 com admin, 403 sem papel

```bash
curl -s -o /dev/null -w '%{http_code}\n' "$API/api/v1/admin/ocorrencias"
# 401

curl -s -o /dev/null -w '%{http_code}\n' \
  -H "Authorization: Bearer $ADMIN_TOKEN" "$API/api/v1/admin/ocorrencias"
# 200

curl -s -o /dev/null -w '%{http_code}\n' \
  -H "Authorization: Bearer $TOKEN_SEM_PAPEL" "$API/api/v1/admin/ocorrencias"
# 403
```

Como obter `$ADMIN_TOKEN` sem expor senha: faça login pela tela do front e copie
o `access_token` devolvido pelo Supabase, ou use `curl` no endpoint de token do
projeto com `grant_type=password` **apenas no seu shell**.

### 4.4 URL assinada abre; arquivo público não abre

```bash
# pega a URL assinada (10 min) pela API
FOTO_ID=$(curl -s -H "Authorization: Bearer $ADMIN_TOKEN" \
  "$API/api/v1/admin/ocorrencias/$ID_OCURRENCIA" | jq -r '.fotos[0].id')
URL_ASSINADA=$(curl -s -H "Authorization: Bearer $ADMIN_TOKEN" \
  "$API/api/v1/admin/ocorrencias/$ID_OCURRENCIA/fotos" | jq -r '.[0].url')

curl -s -o /dev/null -w '%{http_code}\n' "$URL_ASSINADA"     # 200

# acesso direto ao objeto no bucket privado (sem assinatura)
curl -s -o /dev/null -w '%{http_code}\n' \
  "$SUPABASE_URL/storage/v1/object/public/ocorrencia-photos/$FOTO_ID"
# != 200 — o bucket continua privado
```

### 4.5 Data API não devolve dados com a chave pública

```bash
curl -s -o /dev/null -w '%{http_code}\n' \
  "$SUPABASE_URL/rest/v1/ocorrencia?select=*" -H "apikey: $SUPABASE_ANON_KEY"
# 401/403/404 sem linhas: RLS sem policies bloqueia o acesso direto
```

### 4.6 Front

1. `npm run dev` com o `.env.local` preenchido.
2. Entre em `/admin/login` com o usuário admin.
3. Confirme que o painel carrega a lista e que o log do navegador **não** mostra
   erro de configuração.

## 5. Checklist rápido

- [ ] `.env` e `.env.local` ignorados pelo Git (`.gitignore`).
- [ ] Nenhum valor real em commit, documentação ou log.
- [ ] Bucket `ocorrencia-photos` privado.
- [ ] `app_role = "ADMIN"` no usuário da equipe.
- [ ] JWKS **ou** HS256 configurado (não ambos).
- [ ] `CORS_ALLOWED_ORIGINS` sem curinga em produção.
- [ ] Log de início: storage `sim`, decoder escolhido, banco `conectado`.
