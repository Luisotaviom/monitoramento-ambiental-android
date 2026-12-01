-- Rode DEPOIS de criar os três usuários em Authentication > Users.
-- Se usar outros e-mails, troque abaixo.
insert into public.perfis (user_id, nome, perfil, empresa_id)
select u.id, v.nome, v.perfil, v.empresa_id
from (values
  ('admin@teste.com',   'Administrador',   'ADMINISTRADOR',  null),
  ('tecnico@teste.com', 'Equipe técnica',  'EQUIPE_TECNICA', null),
  ('empresa@teste.com', 'Empresa parceira', 'EMPRESA',       'emp-001')
) as v (email, nome, perfil, empresa_id)
join auth.users u on u.email = v.email
on conflict (user_id) do update
  set nome = excluded.nome, perfil = excluded.perfil, empresa_id = excluded.empresa_id;

-- Deve listar 3 linhas.
select u.email, p.perfil, p.empresa_id from public.perfis p join auth.users u on u.id = p.user_id;
