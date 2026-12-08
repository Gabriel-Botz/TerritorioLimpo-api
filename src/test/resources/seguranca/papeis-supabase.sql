-- Papéis que o Supabase cria em cada projeto e que o Postgres puro não traz.
-- O Testcontainers executa este script na subida do container (withInitScript);
-- ele fica FORA de db/migration de propósito: não é parte do schema da aplicação
-- e não pode ser aplicado a um banco real por engano.
-- NOLOGIN e sem senha: nenhum segredo é criado aqui.
CREATE ROLE anon NOLOGIN;
CREATE ROLE authenticated NOLOGIN;
CREATE ROLE service_role NOLOGIN;
