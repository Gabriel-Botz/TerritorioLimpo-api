-- V3 — Padronização de nomes em português.
-- Somente renomeações: nenhum tipo, dado ou regra é alterado. Os dados existentes são
-- preservados (Postgres atualiza automaticamente as expressões de CHECK, FK e índices
-- que referenciam as colunas renomeadas).
-- Lista completa: docs/PADRONIZACAO_IDIOMA.md (Fase 1).

-- ============================================================================
-- Antes → depois
-- ----------------------------------------------------------------------------
-- Tabela:
--   ocorrencia_internal_observacao            → ocorrencia_observacao_interna
--
-- Tabela ocorrencia:
--   number                → numero
--   created_at            → criado_em
--   updated_at            → atualizado_em
--   type                  → tipo
--   estimated_volume      → volume_estimado
--   collection_acesso     → acesso_coleta
--   drenagem_risk         → risco_drenagem
--   observacaos           → observacoes
--   precisao_meters       → precisao_metros
--   address_text          → endereco
--   referencia_point      → ponto_referencia
--   localizacao_source    → origem_localizacao
--   prioridade_reasons    → motivos_prioridade
--   prioridade_set_manually → prioridade_manual
--   manual_prioridade_reason → motivo_prioridade_manual
--   in_vulneravel_area    → em_area_vulneravel
--   client_request_id     → id_requisicao_cliente
--   resolved_at           → resolvida_em
--   resolved_confirmed_by → resolvida_confirmada_por
--   resolution_observacao → observacao_resolucao
--   (colunas mantidas: id, latitude, longitude, status, prioridade, observacao)
--
-- Tabela ocorrencia_foto:
--   storage_path → caminho_armazenamento
--   content_type → tipo_conteudo
--   size_bytes   → tamanho_bytes
--   created_at   → criado_em
--
-- Tabela ocorrencia_status_historico:
--   from_status → situacao_anterior
--   to_status   → situacao_nova
--   changed_by  → alterado_por
--   changed_at  → alterado_em
--
-- Tabela ocorrencia_encaminhamento:
--   destination      → destino
--   channel          → canal
--   referred_at      → encaminhado_em
--   protocol_number  → numero_protocolo
--   request_text     → texto_solicitacao
--   referred_by      → encaminhado_por
--   created_at       → criado_em
--
-- Tabela ocorrencia_observacao_interna (ex-ocorrencia_internal_observacao):
--   author_id → autor_id
--   body      → corpo
--   created_at → criado_em
--
-- Índices:
--   ix_ocorrencia_created_at           → ix_ocorrencia_criado_em
--   ix_ocorrencia_type                 → ix_ocorrencia_tipo
--   ix_ocorrencia_priority             → ix_ocorrencia_prioridade
--   ix_ocorrencia_coordinates          → ix_ocorrencia_coordenadas
--   ux_ocorrencia_client_request_id    → ux_ocorrencia_id_requisicao_cliente
--   ix_internal_observacao_ocorrencia  → ix_observacao_interna_ocorrencia
--   ocorrencia_number_key                 → ocorrencia_numero_key
--   ocorrencia_foto_storage_path_key      → ocorrencia_foto_caminho_armazenamento_key
--   ocorrencia_internal_observacao_pkey → ocorrencia_observacao_interna_pkey
--   ocorrencia_internal_observacao_ocorrencia_id_fkey
--                                      → ocorrencia_observacao_interna_ocorrencia_id_fkey
--
-- Constraints CHECK:
--   ck_ocorrencia_type                        → ck_ocorrencia_tipo
--   ck_ocorrencia_access                      → ck_ocorrencia_acesso
--   ck_ocorrencia_drainage                    → ck_ocorrencia_drenagem
--   ck_ocorrencia_location_source             → ck_ocorrencia_origem_localizacao
--   ck_ocorrencia_priority                    → ck_ocorrencia_prioridade
--   ck_ocorrencia_coordinates_pair            → ck_ocorrencia_par_coordenadas
--   ck_ocorrencia_location_present            → ck_ocorrencia_localizacao_presente
--   ck_ocorrencia_location_source_coordinates → ck_ocorrencia_origem_localizacao_coordenadas
--   ck_ocorrencia_accuracy                    → ck_ocorrencia_precisao
--   ck_ocorrencia_resolved_fields             → ck_ocorrencia_campos_resolucao
--   ck_ocorrencia_foto_size                   → ck_ocorrencia_foto_tamanho
--   ck_history_from_status                    → ck_historico_situacao_anterior
--   ck_history_to_status                      → ck_historico_situacao_nova
--
-- View v_indicadores (nome mantido, alias das colunas em português):
--   received → recebidas, in_analysis → em_analise,
--   pending_analysis → pendentes_analise, forwarded_or_awaiting → encaminhadas_ou_aguardando,
--   forwarded → encaminhadas, awaiting_service → aguardando_atendimento,
--   resolved → resolvidas, unresolved → nao_solucionadas,
--   high_prioridade_pending → prioridade_alta_pendente,
--   encaminhamentos_with_protocol → encaminhamentos_com_protocolo,
--   ocorrencias_with_encaminhamento → ocorrencias_com_encaminhamento
--   (total_ocorrencias e total_encaminhamentos já estavam em português)
--
-- Valores de enum no banco: já todos em português — nenhuma troca de dado necessária.
-- ============================================================================

-- ----------------------------------------------------------------------------
-- 1) A view é recriada no final; removê-la antes evita qualquer dependência
--    dos nomes antigos durante as renomeações.
-- ----------------------------------------------------------------------------
DROP VIEW IF EXISTS v_indicadores;

-- ----------------------------------------------------------------------------
-- 2) Tabelas
-- ----------------------------------------------------------------------------
ALTER TABLE ocorrencia_internal_observacao RENAME TO ocorrencia_observacao_interna;

-- ----------------------------------------------------------------------------
-- 3) Colunas — ocorrencia
-- ----------------------------------------------------------------------------
ALTER TABLE ocorrencia RENAME COLUMN number TO numero;
ALTER TABLE ocorrencia RENAME COLUMN created_at TO criado_em;
ALTER TABLE ocorrencia RENAME COLUMN updated_at TO atualizado_em;
ALTER TABLE ocorrencia RENAME COLUMN type TO tipo;
ALTER TABLE ocorrencia RENAME COLUMN estimated_volume TO volume_estimado;
ALTER TABLE ocorrencia RENAME COLUMN collection_acesso TO acesso_coleta;
ALTER TABLE ocorrencia RENAME COLUMN drenagem_risk TO risco_drenagem;
ALTER TABLE ocorrencia RENAME COLUMN observacaos TO observacoes;
ALTER TABLE ocorrencia RENAME COLUMN precisao_meters TO precisao_metros;
ALTER TABLE ocorrencia RENAME COLUMN address_text TO endereco;
ALTER TABLE ocorrencia RENAME COLUMN referencia_point TO ponto_referencia;
ALTER TABLE ocorrencia RENAME COLUMN localizacao_source TO origem_localizacao;
ALTER TABLE ocorrencia RENAME COLUMN prioridade_reasons TO motivos_prioridade;
ALTER TABLE ocorrencia RENAME COLUMN prioridade_set_manually TO prioridade_manual;
ALTER TABLE ocorrencia RENAME COLUMN manual_prioridade_reason TO motivo_prioridade_manual;
ALTER TABLE ocorrencia RENAME COLUMN in_vulneravel_area TO em_area_vulneravel;
ALTER TABLE ocorrencia RENAME COLUMN client_request_id TO id_requisicao_cliente;
ALTER TABLE ocorrencia RENAME COLUMN resolved_at TO resolvida_em;
ALTER TABLE ocorrencia RENAME COLUMN resolved_confirmed_by TO resolvida_confirmada_por;
ALTER TABLE ocorrencia RENAME COLUMN resolution_observacao TO observacao_resolucao;

-- ----------------------------------------------------------------------------
-- 4) Colunas — ocorrencia_foto
-- ----------------------------------------------------------------------------
ALTER TABLE ocorrencia_foto RENAME COLUMN storage_path TO caminho_armazenamento;
ALTER TABLE ocorrencia_foto RENAME COLUMN content_type TO tipo_conteudo;
ALTER TABLE ocorrencia_foto RENAME COLUMN size_bytes TO tamanho_bytes;
ALTER TABLE ocorrencia_foto RENAME COLUMN created_at TO criado_em;

-- ----------------------------------------------------------------------------
-- 5) Colunas — ocorrencia_status_historico
-- ----------------------------------------------------------------------------
ALTER TABLE ocorrencia_status_historico RENAME COLUMN from_status TO situacao_anterior;
ALTER TABLE ocorrencia_status_historico RENAME COLUMN to_status TO situacao_nova;
ALTER TABLE ocorrencia_status_historico RENAME COLUMN changed_by TO alterado_por;
ALTER TABLE ocorrencia_status_historico RENAME COLUMN changed_at TO alterado_em;

-- ----------------------------------------------------------------------------
-- 6) Colunas — ocorrencia_encaminhamento
-- ----------------------------------------------------------------------------
ALTER TABLE ocorrencia_encaminhamento RENAME COLUMN destination TO destino;
ALTER TABLE ocorrencia_encaminhamento RENAME COLUMN channel TO canal;
ALTER TABLE ocorrencia_encaminhamento RENAME COLUMN referred_at TO encaminhado_em;
ALTER TABLE ocorrencia_encaminhamento RENAME COLUMN protocol_number TO numero_protocolo;
ALTER TABLE ocorrencia_encaminhamento RENAME COLUMN request_text TO texto_solicitacao;
ALTER TABLE ocorrencia_encaminhamento RENAME COLUMN referred_by TO encaminhado_por;
ALTER TABLE ocorrencia_encaminhamento RENAME COLUMN created_at TO criado_em;

-- ----------------------------------------------------------------------------
-- 7) Colunas — ocorrencia_observacao_interna
-- ----------------------------------------------------------------------------
ALTER TABLE ocorrencia_observacao_interna RENAME COLUMN author_id TO autor_id;
ALTER TABLE ocorrencia_observacao_interna RENAME COLUMN body TO corpo;
ALTER TABLE ocorrencia_observacao_interna RENAME COLUMN created_at TO criado_em;

-- ----------------------------------------------------------------------------
-- 8) Índices e constraints com nomes que incorporavam colunas/tabela antigas
-- ----------------------------------------------------------------------------
ALTER TABLE ocorrencia RENAME CONSTRAINT ocorrencia_number_key TO ocorrencia_numero_key;
ALTER TABLE ocorrencia_foto RENAME CONSTRAINT ocorrencia_foto_storage_path_key TO ocorrencia_foto_caminho_armazenamento_key;
ALTER TABLE ocorrencia_observacao_interna RENAME CONSTRAINT ocorrencia_internal_observacao_pkey
    TO ocorrencia_observacao_interna_pkey;
ALTER TABLE ocorrencia_observacao_interna RENAME CONSTRAINT ocorrencia_internal_observacao_ocorrencia_id_fkey
    TO ocorrencia_observacao_interna_ocorrencia_id_fkey;

ALTER INDEX ix_ocorrencia_created_at RENAME TO ix_ocorrencia_criado_em;
ALTER INDEX ix_ocorrencia_type RENAME TO ix_ocorrencia_tipo;
ALTER INDEX ix_ocorrencia_priority RENAME TO ix_ocorrencia_prioridade;
ALTER INDEX ix_ocorrencia_coordinates RENAME TO ix_ocorrencia_coordenadas;
ALTER INDEX ux_ocorrencia_client_request_id RENAME TO ux_ocorrencia_id_requisicao_cliente;
ALTER INDEX ix_internal_observacao_ocorrencia RENAME TO ix_observacao_interna_ocorrencia;

-- ----------------------------------------------------------------------------
-- 9) Constraints CHECK (Postgres já reescreveu as expressões com os nomes novos
--    das colunas; aqui apenas os nomes das constraints)
-- ----------------------------------------------------------------------------
ALTER TABLE ocorrencia RENAME CONSTRAINT ck_ocorrencia_type TO ck_ocorrencia_tipo;
ALTER TABLE ocorrencia RENAME CONSTRAINT ck_ocorrencia_access TO ck_ocorrencia_acesso;
ALTER TABLE ocorrencia RENAME CONSTRAINT ck_ocorrencia_drainage TO ck_ocorrencia_drenagem;
ALTER TABLE ocorrencia RENAME CONSTRAINT ck_ocorrencia_location_source TO ck_ocorrencia_origem_localizacao;
ALTER TABLE ocorrencia RENAME CONSTRAINT ck_ocorrencia_priority TO ck_ocorrencia_prioridade;
ALTER TABLE ocorrencia RENAME CONSTRAINT ck_ocorrencia_coordinates_pair TO ck_ocorrencia_par_coordenadas;
ALTER TABLE ocorrencia RENAME CONSTRAINT ck_ocorrencia_location_present TO ck_ocorrencia_localizacao_presente;
ALTER TABLE ocorrencia RENAME CONSTRAINT ck_ocorrencia_location_source_coordinates
    TO ck_ocorrencia_origem_localizacao_coordenadas;
ALTER TABLE ocorrencia RENAME CONSTRAINT ck_ocorrencia_accuracy TO ck_ocorrencia_precisao;
ALTER TABLE ocorrencia RENAME CONSTRAINT ck_ocorrencia_resolved_fields TO ck_ocorrencia_campos_resolucao;
ALTER TABLE ocorrencia_foto RENAME CONSTRAINT ck_ocorrencia_foto_size TO ck_ocorrencia_foto_tamanho;
ALTER TABLE ocorrencia_status_historico RENAME CONSTRAINT ck_history_from_status
    TO ck_historico_situacao_anterior;
ALTER TABLE ocorrencia_status_historico RENAME CONSTRAINT ck_history_to_status
    TO ck_historico_situacao_nova;

-- ----------------------------------------------------------------------------
-- 10) View v_indicadores — mesma lógica, alias em português
-- ----------------------------------------------------------------------------
CREATE VIEW v_indicadores AS
SELECT
    count(*)::bigint AS total_ocorrencias,
    count(*) FILTER (WHERE status = 'RECEBIDA')::bigint AS recebidas,
    count(*) FILTER (WHERE status = 'EM_ANALISE')::bigint AS em_analise,
    count(*) FILTER (WHERE status IN ('RECEBIDA', 'EM_ANALISE'))::bigint AS pendentes_analise,
    count(*) FILTER (WHERE status IN ('ENCAMINHADA', 'AGUARDANDO_ATENDIMENTO'))::bigint AS encaminhadas_ou_aguardando,
    count(*) FILTER (WHERE status = 'ENCAMINHADA')::bigint AS encaminhadas,
    count(*) FILTER (WHERE status = 'AGUARDANDO_ATENDIMENTO')::bigint AS aguardando_atendimento,
    count(*) FILTER (WHERE status = 'RESOLVIDA')::bigint AS resolvidas,
    count(*) FILTER (WHERE status = 'NAO_SOLUCIONADA')::bigint AS nao_solucionadas,
    count(*) FILTER (WHERE status IN ('RECEBIDA', 'EM_ANALISE') AND prioridade = 'ALTA')::bigint AS prioridade_alta_pendente,
    (SELECT count(*) FROM ocorrencia_encaminhamento)::bigint AS total_encaminhamentos,
    (SELECT count(*) FROM ocorrencia_encaminhamento
        WHERE numero_protocolo IS NOT NULL AND btrim(numero_protocolo) <> '')::bigint AS encaminhamentos_com_protocolo,
    (SELECT count(DISTINCT ocorrencia_id) FROM ocorrencia_encaminhamento)::bigint AS ocorrencias_com_encaminhamento
FROM ocorrencia;
