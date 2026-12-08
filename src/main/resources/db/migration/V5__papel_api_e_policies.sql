-- V5 — Papel dedicado da API (territorio_api) + policies de RLS.
--
-- O papel nasce NOLOGIN e sem senha: nenhuma credencial é criada ou distribuída aqui.
-- Quem define login e senha (ALTER ROLE ... LOGIN PASSWORD) é o usuário, no painel —
-- checklist em docs/SUPABASE_ARQUITETURA.md.
--
-- A API só passa a usar este papel DEPOIS que V4/V5 forem aplicados e testados e a
-- conexão de migração (DB_MIGRATION_URL/USER/PASSWORD) estiver configurada: com o
-- papel novo, a API não lê nem escreve em flyway_schema_history — o Flyway precisa
-- da conexão própria, rodando com o dono do schema.
--
-- flyway_schema_history, auth e storage NÃO recebem nada aqui.

-- ----------------------------------------------------------------------------
-- 1) Papel (idempotente: pode já ter sido criado manualmente no painel).
-- ----------------------------------------------------------------------------
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'territorio_api') THEN
        EXECUTE 'CREATE ROLE territorio_api NOLOGIN';
    END IF;
END $$;

-- ----------------------------------------------------------------------------
-- 2) Privilégios mínimos: schema, as 5 tabelas, a view (SELECT) e sequências.
--    De propósito não há ALL TABLES: flyway_schema_history fica de fora.
-- ----------------------------------------------------------------------------
GRANT USAGE ON SCHEMA public TO territorio_api;
GRANT SELECT, INSERT, UPDATE, DELETE ON ocorrencia TO territorio_api;
GRANT SELECT, INSERT, UPDATE, DELETE ON ocorrencia_foto TO territorio_api;
GRANT SELECT, INSERT, UPDATE, DELETE ON ocorrencia_status_historico TO territorio_api;
GRANT SELECT, INSERT, UPDATE, DELETE ON ocorrencia_encaminhamento TO territorio_api;
GRANT SELECT, INSERT, UPDATE, DELETE ON ocorrencia_observacao_interna TO territorio_api;
GRANT SELECT ON v_indicadores TO territorio_api;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO territorio_api;

-- ----------------------------------------------------------------------------
-- 3) Privilégios default: tabelas/views e sequências futuras criadas pelo usuário
--    da migração já nascem com acesso da API. As entradas são gravadas com e sem
--    "IN SCHEMA public" para cobrir as duas formas de entrada possíveis em
--    pg_default_acl (geral e por-schema).
-- ----------------------------------------------------------------------------
ALTER DEFAULT PRIVILEGES FOR ROLE current_user IN SCHEMA public
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO territorio_api;
ALTER DEFAULT PRIVILEGES FOR ROLE current_user
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO territorio_api;
ALTER DEFAULT PRIVILEGES FOR ROLE current_user IN SCHEMA public
    GRANT USAGE, SELECT ON SEQUENCES TO territorio_api;
ALTER DEFAULT PRIVILEGES FOR ROLE current_user
    GRANT USAGE, SELECT ON SEQUENCES TO territorio_api;

-- ----------------------------------------------------------------------------
-- 4) RLS + policy: sem policy, o RLS nega tudo para quem não é dono da tabela.
--    Com policy, o papel tem acesso total — o recorte de dados é da própria API,
--    que continua validando regras de negócio nos endpoints.
-- ----------------------------------------------------------------------------
CREATE POLICY p_ocorrencia_api ON ocorrencia
    FOR ALL TO territorio_api USING (true) WITH CHECK (true);
CREATE POLICY p_ocorrencia_foto_api ON ocorrencia_foto
    FOR ALL TO territorio_api USING (true) WITH CHECK (true);
CREATE POLICY p_ocorrencia_status_historico_api ON ocorrencia_status_historico
    FOR ALL TO territorio_api USING (true) WITH CHECK (true);
CREATE POLICY p_ocorrencia_encaminhamento_api ON ocorrencia_encaminhamento
    FOR ALL TO territorio_api USING (true) WITH CHECK (true);
CREATE POLICY p_ocorrencia_observacao_interna_api ON ocorrencia_observacao_interna
    FOR ALL TO territorio_api USING (true) WITH CHECK (true);
