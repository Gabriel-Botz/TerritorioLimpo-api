-- V4 — Segurança Supabase: security_invoker na view, RLS e revogações em public.
--
-- O que muda (nada de dados nem de regras de negócio):
--   1. A view v_indicadores passa a ser executada com as permissões de quem consulta
--      (security_invoker). Antes ela rodava com as permissões do dono e ignorava o RLS.
--   2. RLS garantido em todas as tabelas (a V1 já liga; aqui fica explícito e cobre
--      qualquer banco criado antes disso).
--   3. anon e authenticated (papéis do PostgREST/Supabase) ficam sem nenhum privilégio
--      em public: schema, tabelas, sequências e os privilégios default que valem para
--      tabelas futuras. A API não usa esses papéis — usa o territorio_api (V5).
--
-- Os revokes de anon/authenticated só rolam se os papéis existirem: no Postgres puro
-- (local/Testcontainers) eles não existem e são criados depois pelo script de init do
-- container. O revoke do PUBLIC no schema roda só quando o usuário da migração é dono
-- do schema; caso contrário emite NOTICE e segue — auditoria em docs/SUPABASE_ARQUITETURA.md.

-- ----------------------------------------------------------------------------
-- 1) View: quem consulta passa a assumir as permissões (e o RLS) das tabelas base.
--    Requer PostgreSQL 15+.
-- ----------------------------------------------------------------------------
ALTER VIEW v_indicadores SET (security_invoker = true);

-- ----------------------------------------------------------------------------
-- 2) RLS ativo em todas as tabelas (idempotente).
-- ----------------------------------------------------------------------------
ALTER TABLE ocorrencia ENABLE ROW LEVEL SECURITY;
ALTER TABLE ocorrencia_foto ENABLE ROW LEVEL SECURITY;
ALTER TABLE ocorrencia_status_historico ENABLE ROW LEVEL SECURITY;
ALTER TABLE ocorrencia_encaminhamento ENABLE ROW LEVEL SECURITY;
ALTER TABLE ocorrencia_observacao_interna ENABLE ROW LEVEL SECURITY;

-- ----------------------------------------------------------------------------
-- 3) anon/authenticated: nenhum privilégio em public.
--    Os privilégios default são revogados nas duas formas de entrada (com e sem
--    "IN SCHEMA public"): uma eventual configuração do próprio Supabase pode ter
--    gravado a entrada por schema, e só ela seria aplicada a tabelas futuras.
-- ----------------------------------------------------------------------------
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'anon')
            AND EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'authenticated') THEN
        EXECUTE format('REVOKE ALL ON SCHEMA public FROM %I, %I', 'anon', 'authenticated');
        EXECUTE format('REVOKE ALL ON ALL TABLES IN SCHEMA public FROM %I, %I', 'anon', 'authenticated');
        EXECUTE format('REVOKE ALL ON ALL SEQUENCES IN SCHEMA public FROM %I, %I', 'anon', 'authenticated');
        EXECUTE format('ALTER DEFAULT PRIVILEGES FOR ROLE %I IN SCHEMA public REVOKE ALL ON TABLES FROM %I, %I',
                       current_user, 'anon', 'authenticated');
        EXECUTE format('ALTER DEFAULT PRIVILEGES FOR ROLE %I IN SCHEMA public REVOKE ALL ON SEQUENCES FROM %I, %I',
                       current_user, 'anon', 'authenticated');
        EXECUTE format('ALTER DEFAULT PRIVILEGES FOR ROLE %I REVOKE ALL ON TABLES FROM %I, %I',
                       current_user, 'anon', 'authenticated');
        EXECUTE format('ALTER DEFAULT PRIVILEGES FOR ROLE %I REVOKE ALL ON SEQUENCES FROM %I, %I',
                       current_user, 'anon', 'authenticated');
    END IF;

    -- O PUBLIC tem USAGE por padrão no schema public; sem remover isso, anon e
    -- authenticated continuariam enxergando os nomes das tabelas. Só é possível
    -- quando o usuário da migração é dono do schema (Supabase: normalmente o postgres).
    BEGIN
        EXECUTE 'REVOKE ALL ON SCHEMA public FROM PUBLIC';
        -- Papéis do próprio Supabase que precisam continuar enxergando o schema.
        -- O grant é idempotente: se já existir grant direto, continua valendo.
        IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'service_role') THEN
            EXECUTE 'GRANT USAGE ON SCHEMA public TO service_role';
        END IF;
        IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'supabase_read_only_role') THEN
            EXECUTE 'GRANT USAGE ON SCHEMA public TO supabase_read_only_role';
        END IF;
    EXCEPTION WHEN insufficient_privilege THEN
        RAISE NOTICE 'V4: usuario % nao e dono do schema public; revoke do PUBLIC pulado (auditar em docs/SUPABASE_ARQUITETURA.md)',
            current_user;
    END;
END $$;
