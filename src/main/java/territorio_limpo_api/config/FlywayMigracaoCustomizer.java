package territorio_limpo_api.config;

import javax.sql.DataSource;

import org.flywaydb.core.api.configuration.FluentConfiguration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.flyway.autoconfigure.FlywayConfigurationCustomizer;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.datasource.SimpleDriverDataSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Conexão separada para as migrations do Flyway.
 *
 * <p>Com o papel da aplicação dedicado (territorio_api), a API não pode ler nem
 * escrever em flyway_schema_history: as migrations precisam rodar com o dono do
 * schema, em outra conexão. Basta definir no ambiente:
 *
 * <ul>
 *   <li>{@code DB_MIGRATION_URL} — URL JDBC da conexão de migração (é ela que ativa
 *       a conexão dedicada);</li>
 *   <li>{@code DB_MIGRATION_USER} — usuário da migração (dono do schema);</li>
 *   <li>{@code DB_MIGRATION_PASSWORD} — senha da migração.</li>
 * </ul>
 *
 * <p>Enquanto {@code DB_MIGRATION_URL} não estiver definida (ou estiver vazia), nada
 * muda: o Flyway usa o datasource da aplicação, como hoje. Por isso os valores são
 * lidos daqui e não de {@code spring.flyway.user/password} — no Spring Boot 4 essas
 * propriedades com default vazio seriam aplicadas ao Flyway e quebrariam a conexão
 * local/Testcontainers.
 *
 * <p>Nenhum valor é logado nem persistido: os segredos ficam apenas no ambiente.
 */
@Component
public class FlywayMigracaoCustomizer implements FlywayConfigurationCustomizer {

	private static final Logger log = LoggerFactory.getLogger(FlywayMigracaoCustomizer.class);

	private final Environment environment;

	public FlywayMigracaoCustomizer(Environment environment) {
		this.environment = environment;
	}

	@Override
	public void customize(FluentConfiguration configuration) {
		String url = environment.getProperty("DB_MIGRATION_URL");
		if (!StringUtils.hasText(url)) {
			return;
		}
		configuration.dataSource(novoDataSource(url,
				environment.getProperty("DB_MIGRATION_USER"),
				environment.getProperty("DB_MIGRATION_PASSWORD")));
		log.info("Flyway usando a conexão de migração dedicada (DB_MIGRATION_URL)");
	}

	private static DataSource novoDataSource(String url, String usuario, String senha) {
		SimpleDriverDataSource dataSource = new SimpleDriverDataSource();
		dataSource.setUrl(url);
		dataSource.setUsername(usuario);
		dataSource.setPassword(senha);
		return dataSource;
	}
}
