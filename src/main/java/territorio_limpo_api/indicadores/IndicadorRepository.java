package territorio_limpo_api.indicadores;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class IndicadorRepository {

	private static final String SQL = """
			SELECT total_ocorrencias, recebidas, em_analise, pendentes_analise, encaminhadas_ou_aguardando,
			       encaminhadas, aguardando_atendimento, resolvidas, nao_solucionadas, prioridade_alta_pendente,
			       total_encaminhamentos, encaminhamentos_com_protocolo, ocorrencias_com_encaminhamento
			FROM v_indicadores
			""";

	private final JdbcTemplate jdbcTemplate;

	public IndicadorRepository(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	public IndicadoresResponse load() {
		return jdbcTemplate.queryForObject(SQL, (resultSet, rowNumber) -> new IndicadoresResponse(
				resultSet.getLong("total_ocorrencias"),
				resultSet.getLong("recebidas"),
				resultSet.getLong("em_analise"),
				resultSet.getLong("pendentes_analise"),
				resultSet.getLong("encaminhadas_ou_aguardando"),
				resultSet.getLong("encaminhadas"),
				resultSet.getLong("aguardando_atendimento"),
				resultSet.getLong("resolvidas"),
				resultSet.getLong("nao_solucionadas"),
				resultSet.getLong("prioridade_alta_pendente"),
				resultSet.getLong("total_encaminhamentos"),
				resultSet.getLong("encaminhamentos_com_protocolo"),
				resultSet.getLong("ocorrencias_com_encaminhamento")));
	}
}
