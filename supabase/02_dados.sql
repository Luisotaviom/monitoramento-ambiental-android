-- Dados de exemplo, iguais aos do modo demonstração. Rode depois de 01_schema.sql.

insert into public.projetos (id, nome, tipo, empresa_id) values
  ('muda-001', 'Recuperação de Mata Ciliar', 'MUDA', 'emp-001'),
  ('psa-001', 'PSA - Bacia do Rio Pardinho', 'PSA', 'emp-001'),
  ('psa-002', 'PSA - Arroio Castelhano', 'PSA', 'emp-002');

insert into public.propriedades (id, projeto_id, nome, municipio, sigiloso, poligono) values
  ('prop-001', 'psa-001', 'Sítio Santa Clara', 'Santa Cruz do Sul', false, '[[-29.649, -52.449], [-29.649, -52.436], [-29.6625, -52.436], [-29.6625, -52.449]]'),
  ('prop-002', 'muda-001', 'Fazenda Boa Vista', 'Arroio do Meio', false, '[[-29.408, -51.975], [-29.408, -51.969], [-29.4125, -51.969], [-29.4125, -51.975]]'),
  ('prop-003', 'psa-002', 'Granja São Pedro', 'Venâncio Aires', true, '[[-29.6, -52.2], [-29.6, -52.193], [-29.606, -52.193], [-29.606, -52.2]]');

insert into public.areas (id, propriedade_id, nome, hectares, croqui) values
  ('area-001', 'prop-001', 'Nascente', 4.5, '[[-29.65, -52.448], [-29.65, -52.4435], [-29.655, -52.4435], [-29.655, -52.448]]'),
  ('area-002', 'prop-001', 'Mata ciliar', 12.0, '[[-29.658, -52.442], [-29.658, -52.437], [-29.6615, -52.437], [-29.6615, -52.442]]'),
  ('area-003', 'prop-002', 'Talhão 1', 8.2, '[[-29.409, -51.9735], [-29.409, -51.9705], [-29.4115, -51.9705], [-29.4115, -51.9735]]'),
  ('area-004', 'prop-003', 'Reserva legal', 6.0, '[[-29.601, -52.199], [-29.601, -52.195], [-29.6045, -52.195], [-29.6045, -52.199]]');

insert into public.pontos_coleta (id, area_id, nome, latitude, longitude) values
  ('ponto-001', 'area-001', 'Nascente norte', -29.6512, -52.445),
  ('ponto-002', 'area-001', 'Nascente sul', -29.654, -52.4471),
  ('ponto-003', 'area-002', 'Margem do arroio', -29.6601, -52.439),
  ('ponto-004', 'area-003', 'Entrada do talhão', -29.4102, -51.972),
  ('ponto-005', 'area-004', 'Açude', -29.603, -52.197);

insert into public.etapas (id, projeto_id, nome, inicio_previsto, fim_previsto, situacao) values
  ('etapa-001', 'psa-001', 'Diagnóstico', '2026-01-10', '2026-03-30', 'CONCLUIDA'),
  ('etapa-002', 'psa-001', 'Monitoramento', '2026-04-01', '2026-12-15', 'EM_ANDAMENTO'),
  ('etapa-003', 'muda-001', 'Plantio de mudas', '2026-05-02', '2026-08-30', 'CONCLUIDA'),
  ('etapa-004', 'muda-001', 'Manutenção', '2026-09-01', '2027-03-31', 'EM_ANDAMENTO'),
  ('etapa-005', 'psa-002', 'Cadastro', '2026-10-01', '2026-12-20', 'PLANEJADA');

insert into public.documentos (id, projeto_id, titulo, url, sigiloso) values
  ('doc-001', 'psa-001', 'Resolução CONAMA 357/2005', 'https://conama.mma.gov.br/?option=com_sisconama&task=arquivo.download&id=450', false),
  ('doc-002', 'psa-001', 'Contrato PSA (sigiloso)', 'https://example.org/contrato-psa.pdf', true),
  ('doc-003', 'muda-001', 'Lei 12.651/2012 - Código Florestal', 'https://www.planalto.gov.br/ccivil_03/_ato2011-2014/2012/lei/l12651.htm', false);

insert into public.formularios (id, nome, campos) values
  ('coleta-agua', 'Coleta de água', '[{"id": "data_coleta", "rotulo": "Data da coleta", "tipo": "DATA", "obrigatorio": true, "opcoes": []}, {"id": "responsavel", "rotulo": "Responsável pela coleta", "tipo": "TEXTO", "obrigatorio": true, "opcoes": []}, {"id": "temperatura", "rotulo": "Temperatura da água (°C)", "tipo": "NUMERO", "obrigatorio": true, "opcoes": []}, {"id": "ph", "rotulo": "pH", "tipo": "NUMERO", "obrigatorio": false, "opcoes": []}, {"id": "condicao_tempo", "rotulo": "Condição do tempo", "tipo": "SELECAO", "obrigatorio": true, "opcoes": ["Sol", "Nublado", "Chuva", "Chuva forte"]}, {"id": "observacoes", "rotulo": "Observações", "tipo": "TEXTO", "obrigatorio": false, "opcoes": []}]');

insert into public.limites_conama (parametro, minimo, maximo, unidade, referencia) values
  ('pH', 6.0, 9.0, '', 'CONAMA 357/2005, classe 2'),
  ('Oxigênio dissolvido', 5.0, null, 'mg/L', 'CONAMA 357/2005, classe 2'),
  ('Turbidez', null, 100.0, 'UNT', 'CONAMA 357/2005, classe 2'),
  ('DBO', null, 5.0, 'mg/L', 'CONAMA 357/2005, classe 2');

insert into public.relatorios (id, projeto_id, titulo, arquivo, mime, sigiloso) values
  ('rel-001', 'psa-001', 'Relatório de monitoramento (PDF)', 'monitoramento-psa-001.pdf', 'application/pdf', false),
  ('rel-002', 'psa-001', 'Parâmetros de água (Excel)', 'parametros-psa-001.xlsx', 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet', false),
  ('rel-003', 'muda-001', 'Acompanhamento do plantio (PDF)', 'plantio-muda-001.pdf', 'application/pdf', false),
  ('rel-004', 'psa-002', 'Diagnóstico reservado (PDF)', 'diagnostico-psa-002.pdf', 'application/pdf', true);

insert into public.analises_agua (uuid_local, ponto_id, parametro, valor, data_coleta, laudo, autor_nome, sigiloso) values
  ('11111111-1111-1111-1111-111111111111', 'ponto-001', 'pH', 6.8, '2026-09-14', 'LAB-0912', 'Equipe técnica', false),
  ('22222222-2222-2222-2222-222222222222', 'ponto-001', 'Turbidez', 132.0, '2026-10-20', 'LAB-1044', 'Equipe técnica', false),
  ('33333333-3333-3333-3333-333333333333', 'ponto-003', 'Oxigênio dissolvido', 4.2, '2026-11-03', 'LAB-1180', 'Equipe técnica', true);
