package territorio_limpo_api;

import static org.assertj.core.api.Assertions.assertThat;

import javax.sql.DataSource;

import org.flywaydb.core.api.configuration.FluentConfiguration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.datasource.SimpleDriverDataSource;
import org.springframework.mock.env.MockEnvironment;

import territorio_limpo_api.config.FlywayMigracaoCustomizer;

/**
 * Prova o mecanismo da conexão separada de migração (DB_MIGRATION_*) sem precisar
 * de banco: o customizador do Flyway só assume quando DB_MIGRATION_URL está
 * preenchida; caso contrário o datasource da aplicação é preservado — inclusive
 * quando a variável existe vazia (o cenário que quebraria com spring.flyway.user).
 */
class FlywayMigracaoCustomizerTest {

	@Test
	@DisplayName("aplica a conexão de migração dedicada quando DB_MIGRATION_URL está definida")
	void aplicaConexaoDedicadaQuandoVariavelDefinida() {
		MockEnvironment ambiente = new MockEnvironment()
				.withProperty("DB_MIGRATION_URL", "jdbc:postgresql://migracao:5432/territorio_limpo")
				.withProperty("DB_MIGRATION_USER", "usuario_migracao")
				.withProperty("DB_MIGRATION_PASSWORD", "senha_migracao");
		FluentConfiguration configuracao = new FluentConfiguration();

		new FlywayMigracaoCustomizer(ambiente).customize(configuracao);

		DataSource aplicado = configuracao.getDataSource();
		assertThat(aplicado).isInstanceOf(SimpleDriverDataSource.class);
		SimpleDriverDataSource dedicado = (SimpleDriverDataSource) aplicado;
		assertThat(dedicado.getUrl()).isEqualTo("jdbc:postgresql://migracao:5432/territorio_limpo");
		assertThat(dedicado.getUsername()).isEqualTo("usuario_migracao");
		assertThat(dedicado.getPassword()).isEqualTo("senha_migracao");
	}

	@Test
	@DisplayName("mantém o datasource da aplicação quando a variável está ausente ou vazia")
	void mantemDataSourceDaAplicacaoSemVariavel() {
		for (MockEnvironment ambiente : new MockEnvironment[] {
				new MockEnvironment(),
				new MockEnvironment().withProperty("DB_MIGRATION_URL", ""),
				new MockEnvironment().withProperty("DB_MIGRATION_URL", "   ") }) {
			SimpleDriverDataSource original = new SimpleDriverDataSource();
			original.setUrl("jdbc:postgresql://local:5432/territorio_limpo");
			FluentConfiguration configuracao = new FluentConfiguration();
			configuracao.dataSource(original);

			new FlywayMigracaoCustomizer(ambiente).customize(configuracao);

			assertThat(configuracao.getDataSource()).isSameAs(original);
		}
	}
}
