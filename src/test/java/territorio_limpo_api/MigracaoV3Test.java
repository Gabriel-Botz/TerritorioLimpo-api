package territorio_limpo_api;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.Map;
import java.util.UUID;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import territorio_limpo_api.ocorrencia.Ocorrencia;
import territorio_limpo_api.ocorrencia.OcorrenciaRepository;

/**
 * Prova a migração V3 de ponta a ponta: sobe o schema na V2 (nomes antigos),
 * insere um conjunto completo de dados usando os nomes antigos, aplica a V3 e
 * verifica que nada se perdeu. Por fim a própria subida do contexto Spring
 * (ddl-auto: validate) confere que as entidades JPA batem com o schema migrado.
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
@ActiveProfiles("test")
class MigracaoV3Test {

	@Container
	@ServiceConnection
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17");

	private static final UUID OCORRENCIA_RECEBIDA = UUID.fromString("11111111-1111-1111-1111-111111111111");
	private static final UUID OCORRENCIA_RESOLVIDA = UUID.fromString("22222222-2222-2222-2222-222222222222");

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private OcorrenciaRepository ocorrenciaRepository;

	@Autowired
	private Environment environment;

	@BeforeAll
	static void migraDeV2ParaV3ComDadosDeExemplo() throws Exception {
		String url = POSTGRES.getJdbcUrl();
		String user = POSTGRES.getUsername();
		String password = POSTGRES.getPassword();

		// 1) Schema apenas até a V2 (nomes antigos).
		Flyway.configure()
				.dataSource(url, user, password)
				.locations("classpath:db/migration")
				.target(MigrationVersion.fromVersion("2"))
				.load()
				.migrate();

		// 2) Dados completos escritos com os nomes antigos das colunas/tabela.
		try (Connection connection = DriverManager.getConnection(url, user, password);
				Statement statement = connection.createStatement()) {
			statement.execute("""
					INSERT INTO ocorrencia (
						id, created_at, updated_at, type, estimated_volume, collection_acesso, drenagem_risk,
						observacaos, latitude, longitude, precisao_meters, address_text, referencia_point,
						localizacao_source, status, prioridade, prioridade_reasons, prioridade_set_manually,
						manual_prioridade_reason, in_vulneravel_area, client_request_id,
						resolved_at, resolved_confirmed_by, resolution_observacao
					) VALUES
					('%s', now(), now(), 'LIXO_COMUM', 'PEQUENO', 'NORMAL', 'NAO',
						'saco de lixo', -23.550000, -46.630000, 5.5, 'Rua das Flores, 100', 'perto da praça',
						'GPS', 'RECEBIDA', 'ALTA', ARRAY['PROXIMO_ESCOLA'], false, null, true,
						'aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee', null, null, null),
					('%s', now(), now(), 'ENTULHO', 'GRANDE', 'DIFICIL', 'NAO_SEI',
						null, null, null, null, 'Av. Central, 500', 'portão azul',
						'MANUAL', 'RESOLVIDA', 'MEDIA', ARRAY[]::text[], true, 'confirmado pela equipe', false, null,
						now(), 'admin-sub', 'coleta confirmada')
					""".formatted(OCORRENCIA_RECEBIDA, OCORRENCIA_RESOLVIDA));
			statement.execute("""
					INSERT INTO ocorrencia_foto (id, ocorrencia_id, storage_path, content_type, size_bytes, created_at)
					VALUES ('33333333-3333-3333-3333-333333333333', '%s',
					        'ocorrencia/foto1.jpg', 'image/jpeg', 2048, now())
					""".formatted(OCORRENCIA_RECEBIDA));
			statement.execute("""
					INSERT INTO ocorrencia_status_historico
						(ocorrencia_id, from_status, to_status, changed_by, observacao, changed_at)
					VALUES ('%s', null, 'RECEBIDA', null, null, now()),
					       ('%s', 'EM_ANALISE', 'RESOLVIDA', 'admin-sub', 'ok', now())
					""".formatted(OCORRENCIA_RECEBIDA, OCORRENCIA_RESOLVIDA));
			statement.execute("""
					INSERT INTO ocorrencia_encaminhamento
						(ocorrencia_id, destination, channel, referred_at, protocol_number, request_text, referred_by, created_at)
					VALUES ('%s', 'CONDEP', 'e-mail', now(), 'PROT-1', 'solicitar coleta', 'admin-sub', now()),
					       ('%s', 'Zeladoria', 'telefone', now(), null, 'orientacao', 'admin-sub', now())
					""".formatted(OCORRENCIA_RECEBIDA, OCORRENCIA_RESOLVIDA));
			statement.execute("""
					INSERT INTO ocorrencia_internal_observacao (ocorrencia_id, author_id, body, created_at)
					VALUES ('%s', 'admin-sub', 'verificar acesso', now())
					""".formatted(OCORRENCIA_RECEBIDA));
		}

		// 3) Migração completa (aplica a V3 por cima dos dados antigos).
		Flyway.configure()
				.dataSource(url, user, password)
				.locations("classpath:db/migration")
				.load()
				.migrate();
	}

	@Test
	@DisplayName("preserva os dados inseridos antes da migração")
	void preservaDadosInseridosAntesDaMigracao() {
		assertThat(jdbcTemplate.queryForObject("select count(*) from ocorrencia", Long.class)).isEqualTo(2);
		assertThat(jdbcTemplate.queryForObject("select count(*) from ocorrencia_foto", Long.class)).isOne();
		assertThat(jdbcTemplate.queryForObject("select count(*) from ocorrencia_status_historico", Long.class))
				.isEqualTo(2);
		assertThat(jdbcTemplate.queryForObject("select count(*) from ocorrencia_encaminhamento", Long.class))
				.isEqualTo(2);
		assertThat(jdbcTemplate.queryForObject("select count(*) from ocorrencia_observacao_interna", Long.class))
				.isOne();

		assertThat(jdbcTemplate.queryForObject(
				"select endereco from ocorrencia where numero = 1", String.class))
				.isEqualTo("Rua das Flores, 100");
		assertThat(jdbcTemplate.queryForObject(
				"select resolvida_confirmada_por from ocorrencia where numero = 2", String.class))
				.isEqualTo("admin-sub");
		assertThat(jdbcTemplate.queryForObject(
				"select caminho_armazenamento from ocorrencia_foto", String.class))
				.isEqualTo("ocorrencia/foto1.jpg");
		assertThat(jdbcTemplate.queryForObject(
				"select destino from ocorrencia_encaminhamento where numero_protocolo = 'PROT-1'", String.class))
				.isEqualTo("CONDEP");
		assertThat(jdbcTemplate.queryForObject(
				"select corpo from ocorrencia_observacao_interna", String.class))
				.isEqualTo("verificar acesso");
	}

	@Test
	@DisplayName("não mantém colunas ou tabela com nomes antigos")
	void naoMantemColunasOuTabelaComNomesAntigos() {
		Integer colunasAntigas = jdbcTemplate.queryForObject("""
				SELECT count(*) FROM information_schema.columns
				WHERE table_name = 'ocorrencia'
				  AND column_name IN ('number', 'created_at', 'updated_at', 'type', 'estimated_volume',
				    'drenagem_risk', 'observacaos', 'precisao_meters', 'address_text', 'referencia_point',
				    'localizacao_source', 'prioridade_reasons', 'prioridade_set_manually',
				    'manual_prioridade_reason', 'in_vulneravel_area', 'client_request_id', 'resolved_at',
				    'resolved_confirmed_by', 'resolution_observacao')
				""", Integer.class);
		assertThat(colunasAntigas).isZero();

		Integer tabelaAntiga = jdbcTemplate.queryForObject(
				"SELECT count(*) FROM information_schema.tables WHERE table_name = 'ocorrencia_internal_observacao'",
				Integer.class);
		assertThat(tabelaAntiga).isZero();

		Integer colunasNovas = jdbcTemplate.queryForObject("""
				SELECT count(*) FROM information_schema.columns
				WHERE table_name = 'ocorrencia'
				  AND column_name IN ('numero', 'criado_em', 'atualizado_em', 'tipo', 'endereco',
				    'id_requisicao_cliente', 'resolvida_em')
				""", Integer.class);
		assertThat(colunasNovas).isEqualTo(7);
	}

	@Test
	@DisplayName("expõe a view v_indicadores com aliases em português")
	void expoeViewIndicadoresComAliasesEmPortugues() {
		Map<String, Object> indicadores = jdbcTemplate.queryForMap("SELECT * FROM v_indicadores");

		assertThat(indicadores).containsOnlyKeys(
				"total_ocorrencias", "recebidas", "em_analise", "pendentes_analise",
				"encaminhadas_ou_aguardando", "encaminhadas", "aguardando_atendimento",
				"resolvidas", "nao_solucionadas", "prioridade_alta_pendente",
				"total_encaminhamentos", "encaminhamentos_com_protocolo", "ocorrencias_com_encaminhamento");

		assertThat(indicadores.get("total_ocorrencias")).isEqualTo(2L);
		assertThat(indicadores.get("recebidas")).isEqualTo(1L);
		assertThat(indicadores.get("resolvidas")).isEqualTo(1L);
		assertThat(indicadores.get("pendentes_analise")).isEqualTo(1L);
		assertThat(indicadores.get("prioridade_alta_pendente")).isEqualTo(1L);
		assertThat(indicadores.get("total_encaminhamentos")).isEqualTo(2L);
		assertThat(indicadores.get("encaminhamentos_com_protocolo")).isEqualTo(1L);
		assertThat(indicadores.get("ocorrencias_com_encaminhamento")).isEqualTo(2L);
	}

	@Test
	@DisplayName("renomeia índices e constraints para português")
	void renomeiaIndicesEConstraints() {
		Integer indicesAntigos = jdbcTemplate.queryForObject("""
				SELECT count(*) FROM pg_indexes
				WHERE indexname IN ('ix_ocorrencia_created_at', 'ix_ocorrencia_type', 'ix_ocorrencia_priority',
				    'ix_ocorrencia_coordinates', 'ux_ocorrencia_client_request_id',
				    'ix_internal_observacao_ocorrencia')
				""", Integer.class);
		assertThat(indicesAntigos).isZero();

		Integer indicesNovos = jdbcTemplate.queryForObject("""
				SELECT count(*) FROM pg_indexes
				WHERE indexname IN ('ix_ocorrencia_criado_em', 'ix_ocorrencia_tipo', 'ix_ocorrencia_prioridade',
				    'ix_ocorrencia_coordenadas', 'ux_ocorrencia_id_requisicao_cliente',
				    'ix_observacao_interna_ocorrencia')
				""", Integer.class);
		assertThat(indicesNovos).isEqualTo(6);

		Integer constraintsAntigas = jdbcTemplate.queryForObject("""
				SELECT count(*) FROM pg_constraint
				WHERE conname IN ('ck_ocorrencia_type', 'ck_ocorrencia_access', 'ck_ocorrencia_drainage',
				    'ck_ocorrencia_location_source', 'ck_ocorrencia_priority', 'ck_ocorrencia_coordinates_pair',
				    'ck_ocorrencia_location_present', 'ck_ocorrencia_location_source_coordinates',
				    'ck_ocorrencia_accuracy', 'ck_ocorrencia_resolved_fields', 'ck_ocorrencia_foto_size',
				    'ck_history_from_status', 'ck_history_to_status', 'ocorrencia_number_key',
				    'ocorrencia_foto_storage_path_key', 'ocorrencia_internal_observacao_pkey',
				    'ocorrencia_internal_observacao_ocorrencia_id_fkey')
				""", Integer.class);
		assertThat(constraintsAntigas).isZero();
	}

	@Test
	@DisplayName("valida o mapeamento JPA com ddl-auto=validate sobre o schema migrado")
	void validaMapeamentoJpaComDdlAutoValidate() {
		assertThat(environment.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("validate");

		assertThat(ocorrenciaRepository.findAll()).hasSize(2);
		Ocorrencia recebida = ocorrenciaRepository.findByNumero(1L).orElseThrow();
		assertThat(recebida.getTextoEndereco()).isEqualTo("Rua das Flores, 100");
		assertThat(recebida.getIdRequisicaoCliente())
				.isEqualTo(UUID.fromString("aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee"));
	}
}
