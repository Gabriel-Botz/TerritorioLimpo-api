package territorio_limpo_api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Prova as migrations V4/V5 de segurança do Supabase contra um Postgres real.
 *
 * <p>O Postgres puro não traz os papéis anon/authenticated/service_role (no Supabase
 * eles já existem), então o container sobe com o script de init
 * {@code seguranca/papeis-supabase.sql} — fora de db/migration de propósito.
 *
 * <p>Cobre: acesso negado para anon/authenticated, DML completo para territorio_api,
 * RLS e security_invoker ativos, policies só do papel da API, papel NOLOGIN, e o
 * flyway_schema_history intocável pela API. A subida do contexto Spring (ddl-auto:
 * validate) também confere que V4/V5 não quebram o mapeamento JPA.
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
@ActiveProfiles("test")
class SegurancaSupabaseTest {

	@Container
	@ServiceConnection
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17")
			.withInitScript("seguranca/papeis-supabase.sql");

	private static final String[] TABELAS = {
			"ocorrencia",
			"ocorrencia_foto",
			"ocorrencia_status_historico",
			"ocorrencia_encaminhamento",
			"ocorrencia_observacao_interna"
	};

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private Connection conexao() throws SQLException {
		return DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
	}

	@Test
	@DisplayName("V4 liga o RLS em todas as tabelas da aplicação")
	void rlsLigadoNasCincoTabelas() {
		Integer comRls = jdbcTemplate.queryForObject("""
				SELECT count(*) FROM pg_tables
				WHERE schemaname = 'public'
				  AND tablename IN ('ocorrencia', 'ocorrencia_foto', 'ocorrencia_status_historico',
				                    'ocorrencia_encaminhamento', 'ocorrencia_observacao_interna')
				  AND rowsecurity
				""", Integer.class);

		assertThat(comRls).isEqualTo(5);
	}

	@Test
	@DisplayName("V4 deixa a view v_indicadores com security_invoker")
	void viewIndicadoresComSecurityInvoker() {
		String reloptions = jdbcTemplate.queryForObject(
				"""
						SELECT coalesce(array_to_string(reloptions, ','), '')
						FROM pg_class WHERE oid = 'v_indicadores'::regclass
						""", String.class);

		assertThat(reloptions).contains("security_invoker=true");
	}

	@Test
	@DisplayName("anon e authenticated não têm nenhum privilégio em public")
	void anonAutenticadosSemPrivilegiosEmPublic() {
		for (String papel : new String[] { "anon", "authenticated" }) {
			for (String tabela : TABELAS) {
				assertThat(jdbcTemplate.queryForObject(
						"SELECT has_table_privilege('" + papel + "', '" + tabela + "', 'SELECT')", Boolean.class))
						.as("%s não pode SELECT em %s", papel, tabela)
						.isFalse();
				assertThat(jdbcTemplate.queryForObject(
						"SELECT has_table_privilege('" + papel + "', '" + tabela + "', 'INSERT')", Boolean.class))
						.as("%s não pode INSERT em %s", papel, tabela)
						.isFalse();
			}
			assertThat(jdbcTemplate.queryForObject(
					"SELECT has_schema_privilege('" + papel + "', 'public', 'USAGE')", Boolean.class))
					.as("%s não tem USAGE no schema public", papel)
					.isFalse();
		}

		// Guarda contra quebrar o Supabase: o service_role continua enxergando o schema.
		assertThat(jdbcTemplate.queryForObject(
				"SELECT has_schema_privilege('service_role', 'public', 'USAGE')", Boolean.class)).isTrue();
	}

	@Test
	@DisplayName("anon e authenticated não conseguem ler nem escrever nada")
	void anonAutenticadosNaoLeemNemEscrevem() throws SQLException {
		try (Connection conexao = conexao(); Statement statement = conexao.createStatement()) {
			statement.execute("SET ROLE anon");
			assertThatThrownBy(() -> statement.executeQuery("SELECT count(*) FROM ocorrencia"))
					.hasMessageContaining("permission denied");
			assertThatThrownBy(() -> statement.executeQuery("SELECT count(*) FROM flyway_schema_history"))
					.hasMessageContaining("permission denied");
			assertThatThrownBy(() -> statement.execute("""
					INSERT INTO ocorrencia (id, criado_em, atualizado_em, tipo, volume_estimado, acesso_coleta,
						risco_drenagem, origem_localizacao, status, prioridade)
					VALUES (gen_random_uuid(), now(), now(), 'LIXO_COMUM', 'PEQUENO', 'NORMAL', 'NAO',
						'MANUAL', 'RECEBIDA', 'BAIXA')
					"""))
					.hasMessageContaining("permission denied");
			assertThatThrownBy(() -> statement.execute("CREATE TABLE teste_permissoes (id int)"))
					.hasMessageContaining("permission denied");

			statement.execute("RESET ROLE");
			statement.execute("SET ROLE authenticated");
			assertThatThrownBy(() -> statement.executeQuery("SELECT count(*) FROM ocorrencia"))
					.hasMessageContaining("permission denied");
			assertThatThrownBy(() -> statement.execute("CREATE TABLE teste_permissoes (id int)"))
					.hasMessageContaining("permission denied");
			statement.execute("RESET ROLE");
		}
	}

	@Test
	@DisplayName("territorio_api faz o DML completo nas 5 tabelas e lê a view")
	void territorioApiFazDmlCompletoEConsultaAView() throws SQLException {
		UUID ocorrenciaId = UUID.randomUUID();
		UUID fotoId = UUID.randomUUID();

		try (Connection conexao = conexao(); Statement statement = conexao.createStatement()) {
			statement.execute("SET ROLE territorio_api");

			statement.execute("""
					INSERT INTO ocorrencia (id, criado_em, atualizado_em, tipo, volume_estimado, acesso_coleta,
						risco_drenagem, origem_localizacao, status, prioridade, endereco)
					VALUES ('%s', now(), now(), 'LIXO_COMUM', 'PEQUENO', 'NORMAL', 'NAO',
						'MANUAL', 'RECEBIDA', 'BAIXA', 'Rua das Flores, 100')
					""".formatted(ocorrenciaId));
			statement.execute("""
					INSERT INTO ocorrencia_foto
						(id, ocorrencia_id, caminho_armazenamento, tipo_conteudo, tamanho_bytes, criado_em)
					VALUES ('%s', '%s', 'ocorrencia/%s.jpg', 'image/jpeg', 2048, now())
					""".formatted(fotoId, ocorrenciaId, ocorrenciaId));
			statement.execute("""
					INSERT INTO ocorrencia_status_historico (ocorrencia_id, situacao_nova, alterado_em)
					VALUES ('%s', 'RECEBIDA', now())
					""".formatted(ocorrenciaId));
			statement.execute("""
					INSERT INTO ocorrencia_encaminhamento
						(ocorrencia_id, destino, canal, encaminhado_em, texto_solicitacao, encaminhado_por, criado_em)
					VALUES ('%s', 'CONDEP', 'e-mail', now(), 'solicitar coleta', 'equipe', now())
					""".formatted(ocorrenciaId));
			statement.execute("""
					INSERT INTO ocorrencia_observacao_interna (ocorrencia_id, autor_id, corpo, criado_em)
					VALUES ('%s', 'equipe', 'verificar no local', now())
					""".formatted(ocorrenciaId));

			for (String tabela : TABELAS) {
				try (ResultSet resultado = statement.executeQuery("SELECT count(*) FROM " + tabela)) {
					assertThat(resultado.next()).isTrue();
					assertThat(resultado.getLong(1)).as("linhas em %s", tabela).isEqualTo(1);
				}
			}

			// A view tem security_invoker: roda com as permissões (e o RLS) do papel.
			try (ResultSet resultado = statement.executeQuery("SELECT total_ocorrencias FROM v_indicadores")) {
				assertThat(resultado.next()).isTrue();
				assertThat(resultado.getLong(1)).isEqualTo(1L);
			}

			statement.execute("""
					UPDATE ocorrencia SET endereco = 'Av. Central, 500' WHERE id = '%s'
					""".formatted(ocorrenciaId));
			try (ResultSet resultado = statement.executeQuery(
					"SELECT endereco FROM ocorrencia WHERE id = '" + ocorrenciaId + "'")) {
				assertThat(resultado.next()).isTrue();
				assertThat(resultado.getString(1)).isEqualTo("Av. Central, 500");
			}

			statement.execute("DELETE FROM ocorrencia WHERE id = '" + ocorrenciaId + "'");
			for (String tabela : TABELAS) {
				try (ResultSet resultado = statement.executeQuery("SELECT count(*) FROM " + tabela)) {
					assertThat(resultado.next()).isTrue();
					assertThat(resultado.getLong(1)).as("após o DELETE, %s", tabela).isZero();
				}
			}

			statement.execute("RESET ROLE");
		}
	}

	@Test
	@DisplayName("territorio_api não cria tabela nem lê o histórico do Flyway")
	void territorioApiNaoCriaTabelaNemAcessaHistoricoDoFlyway() throws SQLException {
		try (Connection conexao = conexao(); Statement statement = conexao.createStatement()) {
			statement.execute("SET ROLE territorio_api");

			assertThatThrownBy(() -> statement.execute("CREATE TABLE teste_permissoes (id int)"))
					.hasMessageContaining("permission denied");
			assertThatThrownBy(() -> statement.executeQuery("SELECT * FROM flyway_schema_history"))
					.hasMessageContaining("permission denied");
			// Nem os hashes de senha do banco.
			assertThatThrownBy(() -> statement.executeQuery("SELECT * FROM pg_authid"))
					.hasMessageContaining("permission denied");

			statement.execute("RESET ROLE");
		}
	}

	@Test
	@DisplayName("V5 deixa o papel NOLOGIN, com policies próprias e privilégios mínimos")
	void papelApiComPrivilegiosEPoliciesExatas() {
		Integer migracoes = jdbcTemplate.queryForObject(
				"SELECT count(*) FROM flyway_schema_history WHERE version IN ('4', '5') AND success", Integer.class);
		assertThat(migracoes).isEqualTo(2);

		Boolean podeEntrar = jdbcTemplate.queryForObject(
				"SELECT rolcanlogin FROM pg_roles WHERE rolname = 'territorio_api'", Boolean.class);
		assertThat(podeEntrar).as("territorio_api nasce NOLOGIN, sem credencial").isFalse();

		Integer policiesApi = jdbcTemplate.queryForObject(
				"""
						SELECT count(*) FROM pg_policies
						WHERE schemaname = 'public' AND 'territorio_api' = ANY(roles)
						""", Integer.class);
		assertThat(policiesApi).isEqualTo(5);

		Integer policiesForaDePublic = jdbcTemplate.queryForObject(
				"""
						SELECT count(*) FROM pg_policies
						WHERE schemaname <> 'public' AND 'territorio_api' = ANY(roles)
						""", Integer.class);
		assertThat(policiesForaDePublic).isZero();

		Integer policiesPapelsPublicos = jdbcTemplate.queryForObject(
				"""
						SELECT count(*) FROM pg_policies
						WHERE schemaname = 'public'
						  AND ('anon' = ANY(roles) OR 'authenticated' = ANY(roles))
						""", Integer.class);
		assertThat(policiesPapelsPublicos).isZero();

		for (String tabela : TABELAS) {
			for (String privilegio : new String[] { "SELECT", "INSERT", "UPDATE", "DELETE" }) {
				assertThat(jdbcTemplate.queryForObject(
						"SELECT has_table_privilege('territorio_api', '" + tabela + "', '" + privilegio + "')",
						Boolean.class))
						.as("territorio_api com %s em %s", privilegio, tabela)
						.isTrue();
			}
		}
		assertThat(jdbcTemplate.queryForObject(
				"SELECT has_table_privilege('territorio_api', 'v_indicadores', 'SELECT')", Boolean.class)).isTrue();
		assertThat(jdbcTemplate.queryForObject(
				"SELECT has_table_privilege('territorio_api', 'flyway_schema_history', 'SELECT')", Boolean.class))
				.isFalse();

		// Privilégios default gravados para tabelas/views ('r') e sequências ('S').
		Integer tiposDefault = jdbcTemplate.queryForObject(
				"""
						SELECT count(DISTINCT defaclobjtype) FROM pg_default_acl
						WHERE defaclacl::text LIKE '%territorio_api%'
						""", Integer.class);
		assertThat(tiposDefault).isEqualTo(2);
	}
}
