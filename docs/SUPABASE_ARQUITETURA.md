# Arquitetura de segurança do Supabase — Território Limpo

> Complementa [`CONFIGURACAO_SUPABASE.md`](CONFIGURACAO_SUPABASE.md) (roteiro operacional do painel).
> Nenhum segredo aparece neste arquivo: toda credencial é definida por você, no painel
> ou nas variáveis de ambiente do servidor.

## 1. Visão geral

```
                         Internet (JWT do Supabase Auth)
                                     │
                                     ▼
                       ┌───────────────────────────┐
                       │  API Território Limpo     │◄──── Painel Supabase (o que só
                       │  (Spring Boot)            │      se faz lá: senha do papel,
                       └─────────────┬─────────────┘      bucket, usuário ADMIN,
                                     │                    JWKS/HS256)
              DB_URL/DB_USER/DB_PASSWORD           DB_MIGRATION_URL/USER/PASSWORD
              (conexão da aplicação)               (conexão das migrations)
                                     │                        │
                                     ▼                        ▼
     ┌────────────────────────────────────────────────────────────────────────┐
     │                     Supabase — PostgreSQL 15+                         │
     │                                                                        │
     │  papel territorio_api (NOLOGIN; login+senha depois, seu)               │
     │    ├─ RLS ON + policy p_*_api  (USING/WITH CHECK true) nas 5 tabelas   │
     │    ├─ SELECT/INSERT/UPDATE/DELETE nas 5 tabelas                        │
     │    ├─ SELECT na view v_indicadores (security_invoker = true)           │
     │    └─ SEM acesso a flyway_schema_history, auth/ nem storage/           │
     │                                                                        │
     │  anon / authenticated ──► NENHUM privilégio em public (V4)             │
     │  service_role        ──► só USAGE no schema public (não quebrar Supabase)│
     │                                                                        │
     │  dono do schema (postgres) ──► migrations V1..V5 + flyway_schema_history│
     │  storage/ ──► fotos via service key por HTTPS (URLs assinadas)         │
     └────────────────────────────────────────────────────────────────────────┘
```

Dois papéis, dois propósitos:

| Papel | Uso | Quem conecta |
| --- | --- | --- |
| `territorio_api` | DML do dia a dia da API (as 5 tabelas + view) | A API (`DB_USER`/`DB_PASSWORD`) **depois** da troca |
| dono do schema (`postgres`) | Migrations do Flyway | Conexão de migração (`DB_MIGRATION_*`) ou `DB_URL` atual |

`anon` e `authenticated` (papéis do PostgREST/Supabase) **não são usados pela API**
e ficam sem nenhum privilégio em `public`.

## 2. O que as migrations novas fazem

Arquivos em `src/main/resources/db/migration/` (V1, V2 e V3 não mudam):

- **`V4__seguranca_supabase.sql`**
  - `ALTER VIEW v_indicadores SET (security_invoker = true)` — a view passa a rodar
    com as permissões (e o RLS) de quem consulta, e não com as do dono (requer PostgreSQL 15+).
  - `ENABLE ROW LEVEL SECURITY` nas 5 tabelas (idempotente; a V1 já liga).
  - `REVOKE` total de `anon`/`authenticated` em `public`: schema, tabelas, sequências
    **e** privilégios default (com e sem `IN SCHEMA public`) — inclusive no
    `flyway_schema_history`. Os revokes só rolam se os papéis existirem (no Postgres
    local puro eles não existem).
  - `REVOKE ... FROM PUBLIC` no schema `public` (fecha o acesso via `PUBLIC`), com
    re-`GRANT` de `USAGE` para `service_role`/`supabase_read_only_role` se existirem.
    Se o usuário da migração não for dono do schema, o passo é pulado com `NOTICE` no log.
- **`V5__papel_api_e_policies.sql`**
  - `CREATE ROLE territorio_api NOLOGIN` (idempotente; **sem senha** — nada de segredos aqui).
  - Grants mínimos: `USAGE` no `public`, DML nas 5 tabelas, `SELECT` na view,
    `USAGE/SELECT` em todas as sequências. De propósito **não** há grant em
    `flyway_schema_history` nem em `auth`/`storage`.
  - Privilégios default (com e sem `IN SCHEMA public`) para tabelas/views e sequências futuras.
  - `CREATE POLICY p_*_api ... FOR ALL TO territorio_api USING (true) WITH CHECK (true)`
    nas 5 tabelas — sem policy, o RLS nega tudo para quem não é dono.

A segurança é em camadas: para `anon`/`authenticated` a negação vem **antes** do RLS
(sem privilégio no schema nem nas tabelas); para qualquer papel sem policy o RLS nega
as linhas; `territorio_api` tem policy de acesso total e a validação de regras de
negócio continua sendo da API.

## 3. Conexões separadas: runtime x migração

| Variáveis | Quem usa | Para quê |
| --- | --- | --- |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | Datasource da API (Hikari) | Leitura/escrita das tabelas |
| `DB_MIGRATION_URL`, `DB_MIGRATION_USER`, `DB_MIGRATION_PASSWORD` | Flyway (`FlywayMigracaoCustomizer`) | Rodar V1..V5 com o dono do schema |

- Enquanto `DB_MIGRATION_URL` **não** estiver definida (ou vazia), o Flyway usa o
  datasource da aplicação — comportamento atual, inalterado.
- `DB_MIGRATION_URL` ativa a conexão dedicada. Não existe `spring.flyway.user` no
  `application.yml` de propósito: no Spring Boot 4 uma propriedade com default vazio
  seria aplicada ao Flyway e quebraria a conexão local/Testcontainers.
- **Obrigatórias antes de trocar a API para `territorio_api`**: com o papel novo a API
  não lê nem escreve em `flyway_schema_history`; sem a conexão dedicada, a subida falha.

## 4. Consultas de auditoria (SQL editor do painel)

```sql
-- 4.1 RLS ligado (esperado: rowsecurity = true nas 5 tabelas)
SELECT tablename, rowsecurity FROM pg_tables
WHERE schemaname = 'public' ORDER BY tablename;

-- 4.2 View com security_invoker (esperado: {security_invoker=true})
SELECT relname, reloptions FROM pg_class WHERE relname = 'v_indicadores';

-- 4.3 anon/authenticated sem nada (esperado: 0 linhas)
SELECT rolname, tablename, privilege_type
FROM pg_roles r
CROSS JOIN (VALUES ('ocorrencia'), ('ocorrencia_foto'), ('ocorrencia_status_historico'),
                   ('ocorrencia_encaminhamento'), ('ocorrencia_observacao_interna')) t(tablename)
CROSS JOIN (VALUES ('SELECT'), ('INSERT'), ('UPDATE'), ('DELETE')) p(privilege_type)
WHERE rolname IN ('anon', 'authenticated')
  AND has_table_privilege(r.rolname, t.tablename, p.privilege_type);

SELECT rolname, has_schema_privilege(rolname, 'public', 'USAGE') AS usage_public
FROM pg_roles WHERE rolname IN ('anon', 'authenticated');   -- esperado: false

-- 4.4 Papel da API (esperado: rolcanlogin = false até você definir a senha)
SELECT rolname, rolcanlogin, rolcreaterole, rolsuper
FROM pg_roles WHERE rolname = 'territorio_api';

-- 4.5 Policies (esperado: 5, todas para territorio_api)
SELECT tablename, qual, with_check, roles FROM pg_policies
WHERE schemaname = 'public' ORDER BY tablename;

-- 4.6 Histórico do Flyway e intocabilidade para a API
SELECT version, description, success, installed_on
FROM flyway_schema_history ORDER BY installed_rank;        -- esperado: 4 e 5 com success = true
SELECT has_table_privilege('territorio_api', 'flyway_schema_history', 'SELECT'); -- false

-- 4.7 Privilégios default gravados pela V5 (esperado: entradas com territorio_api)
SELECT defaclnamespace::regnamespace::text AS schema, defaclobjtype, defaclacl
FROM pg_default_acl WHERE defaclacl::text LIKE '%territorio_api%';

-- 4.8 Permissão para criar papel — rode ANTES de aplicar a V5 (ver checklist)
SELECT rolname, rolsuper, rolcreaterole FROM pg_roles WHERE rolname = current_user;
```

## 5. Checklist do painel (o que só se faz lá)

- [ ] **PostgreSQL 15 ou superior** (`SELECT version();`) — a V4 usa `security_invoker`.
- [ ] **Antes da V5**: rodar a consulta 4.8; se `rolcreaterole` for `false`, crie o
      papel antes, com quem tiver essa permissão:
      `CREATE ROLE territorio_api NOLOGIN;` (a V5 é idempotente e aceita o papel já criado).
- [ ] **Não crie policies nem dê grants manualmente** em `territorio_api` — a V5 faz isso;
      policies pré-criadas com o mesmo nome fariam a V5 falhar.
- [ ] **Senha do papel** (só na hora de trocar a API, item 6.4):
      `ALTER ROLE territorio_api LOGIN PASSWORD '...';` — defina a senha aqui no editor
      SQL; não a copie para o código nem para o repositório.
- [ ] **Variáveis `DB_MIGRATION_*`** no servidor (ambiente/`.env` da API), apontando para
      a mesma conexão de dono usada hoje. Valores só lá.
- [ ] **Bucket privado**, **usuário ADMIN** (`app_metadata`) e **JWKS/HS256**: itens 2–4
      de [`CONFIGURACAO_SUPABASE.md`](CONFIGURACAO_SUPABASE.md).
- [ ] Rodar as auditorias da seção 4 e conferir os `NOTICE` do log da API (a V4 avisa se
      o revoke do `PUBLIC` foi pulado).

## 6. Ordem de produção

1. **Não troque nada ainda**: API continua com `DB_USER`/`DB_PASSWORD` atuais.
2. Deploy com as migrations V4 e V5 (o Flyway aplica na subida). Se a V5 falhar em
   `CREATE ROLE`, corrija a permissão (seção 5) e limpe a linha reprovada:
   `DELETE FROM flyway_schema_history WHERE version = '5' AND NOT success;` — depois
   reinicie a API.
3. Configure `DB_MIGRATION_URL/USER/PASSWORD` no servidor e rode as auditorias (seção 4).
4. Definida a senha do papel no painel, teste a conexão como `territorio_api` (mesmo
   editor SQL, por exemplo) e a API completa: CRUD de ocorrências, fotos e admin.
5. **Só então** troque `DB_USER`/`DB_PASSWORD` para `territorio_api` e reinicie.
6. Rollback se algo falhar: restaure `DB_USER`/`DB_PASSWORD` anteriores e reinicie —
   as migrations V4/V5 não precisam ser desfeitas (não alteram dados nem contratos).

## 7. Troubleshooting

| Sintoma | Causa provável | Solução |
| --- | --- | --- |
| `Detected failed migration to version 5` na subida | `CREATE ROLE` sem permissão | Seção 5 (permissão) e item 6.2 (limpar a linha) |
| `permission denied for table flyway_schema_history` na subida | API já no papel `territorio_api` sem `DB_MIGRATION_*` | Configurar as três variáveis (seção 3) |
| `NOTICE: V4: usuario ... nao e dono do schema public` | Usuário da migração não é dono do `public` | Rodar manualmente: `REVOKE ALL ON SCHEMA public FROM PUBLIC;` (e re-grant para `service_role`, se existir) |
| `permission denied for schema public` com a API em `territorio_api` | Grant faltando (banco criado fora do Flyway) | Auditoria 4.x + `GRANT USAGE ON SCHEMA public TO territorio_api;` |
| `policy ... already exists` na V5 | Policies criadas manualmente antes | Remover as policies manuais e re-executar a V5 (linha reprovada, como no item 6.2) |

## 8. Testes

- `SegurancaSupabaseTest` (Testcontainers, `postgres:17`): cria `anon`/`authenticated`/
  `service_role` pelo script `src/test/resources/seguranca/papeis-supabase.sql` (fora de
  `db/migration`), aplica V1..V5 e prova: acesso negado para `anon`/`authenticated`
  (leitura, escrita e `CREATE TABLE`), DML completo para `territorio_api` nas 5 tabelas
  + view, RLS e `security_invoker` ativos, policies só do papel, papel `NOLOGIN`,
  `flyway_schema_history` e `pg_authid` inacessíveis à API. A subida do contexto Spring
  (`ddl-auto: validate`) confirma que V4/V5 não quebram o mapeamento JPA.
- `FlywayMigracaoCustomizerTest` (sem Docker): mecanismo `DB_MIGRATION_*` — aplica a
  conexão dedicada quando a variável tem valor e preserva o datasource da aplicação
  quando ela está ausente ou vazia.
- `MigracaoV3Test` continua passando (regressão V2→V3).
- **O que não foi testado aqui**: a execução real das migrations contra o projeto
  Supabase e a permissão `CREATEROLE` do `postgres` do projeto (esta máquina não tem
  Docker nem `psql`) — por isso as auditorias da seção 4 e o checklist da seção 5.
