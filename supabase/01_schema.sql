-- Estrutura, permissões (RLS) e armazenamento. Rode uma vez em um projeto novo.

create table public.perfis (
  user_id    uuid primary key references auth.users (id) on delete cascade,
  nome       text not null,
  perfil     text not null check (perfil in ('ADMINISTRADOR','EQUIPE_TECNICA','EMPRESA')),
  empresa_id text
);

create table public.projetos (
  id         text primary key,
  nome       text not null,
  tipo       text not null check (tipo in ('MUDA','PSA')),
  empresa_id text
);

create table public.propriedades (
  id         text primary key,
  projeto_id text not null references public.projetos (id),
  nome       text not null,
  municipio  text,
  sigiloso   boolean not null default false,
  poligono   jsonb
);

create table public.areas (
  id             text primary key,
  propriedade_id text not null references public.propriedades (id),
  nome           text not null,
  hectares       double precision not null default 0,
  croqui         jsonb
);

create table public.pontos_coleta (
  id        text primary key,
  area_id   text not null references public.areas (id),
  nome      text not null,
  latitude  double precision not null,
  longitude double precision not null
);

create table public.etapas (
  id              text primary key,
  projeto_id      text not null references public.projetos (id),
  nome            text not null,
  inicio_previsto date,
  fim_previsto    date,
  situacao        text not null default 'PLANEJADA'
                  check (situacao in ('PLANEJADA','EM_ANDAMENTO','CONCLUIDA'))
);

create table public.documentos (
  id         text primary key,
  projeto_id text not null references public.projetos (id),
  titulo     text not null,
  url        text not null,
  sigiloso   boolean not null default false
);

create table public.formularios (
  id     text primary key,
  nome   text not null,
  campos jsonb not null
);

create table public.limites_conama (
  parametro  text primary key,
  minimo     double precision,
  maximo     double precision,
  unidade    text,
  referencia text
);

create table public.relatorios (
  id         text primary key,
  projeto_id text not null references public.projetos (id),
  titulo     text not null,
  arquivo    text not null,
  mime       text not null,
  sigiloso   boolean not null default false
);

create table public.registros_campo (
  uuid_local      uuid primary key,
  ponto_id        text not null references public.pontos_coleta (id),
  projeto_id      text not null references public.projetos (id),
  campos          jsonb not null,
  latitude        double precision not null,
  longitude       double precision not null,
  foto_path       text,
  criado_em       bigint not null,
  atualizado_em   bigint not null,
  versao          integer not null default 1,
  autor_id        uuid default auth.uid(),
  autor_nome      text,
  sincronizado_em timestamptz not null default now()
);

create table public.analises_agua (
  uuid_local  uuid primary key,
  ponto_id    text not null references public.pontos_coleta (id),
  parametro   text not null,
  valor       double precision not null,
  data_coleta date not null,
  laudo       text,
  autor_id    uuid default auth.uid(),
  autor_nome  text,
  sigiloso    boolean not null default false
);

create table public.historico (
  id         bigint generated always as identity primary key,
  uuid_local uuid not null references public.registros_campo (uuid_local) on delete cascade,
  autor_nome text,
  acao       text not null,
  versao     integer not null,
  em         timestamptz not null default now()
);

-- Funções auxiliares ---------------------------------------------------------

create function public.meu_perfil() returns text
language sql stable security definer set search_path = '' as
$$ select perfil from public.perfis where user_id = auth.uid() $$;

create function public.meu_nome() returns text
language sql stable security definer set search_path = '' as
$$ select coalesce((select nome from public.perfis where user_id = auth.uid()), 'Plataforma') $$;

create function public.eh_equipe() returns boolean
language sql stable security definer set search_path = '' as
$$ select coalesce(public.meu_perfil() in ('ADMINISTRADOR','EQUIPE_TECNICA'), false) $$;

create function public.ve_projeto(p text) returns boolean
language sql stable security definer set search_path = '' as
$$ select public.eh_equipe() or exists (
     select 1 from public.projetos pr
     join public.perfis u on u.empresa_id = pr.empresa_id
     where pr.id = p and u.user_id = auth.uid()) $$;

-- Versão, autoria e histórico são controlados pelo servidor -----------------

create function public.antes_de_gravar_registro() returns trigger
language plpgsql security definer set search_path = '' as
$$
begin
  if tg_op = 'INSERT' then
    new.versao := 1;
    new.autor_id := coalesce(auth.uid(), new.autor_id);
    if auth.uid() is not null then new.autor_nome := public.meu_nome(); end if;
  else
    new.versao := old.versao + 1;
    new.autor_id := old.autor_id;
    new.autor_nome := old.autor_nome;
    -- Edição feita direto na plataforma: marca a nova data.
    if new.atualizado_em = old.atualizado_em then
      new.atualizado_em := (extract(epoch from clock_timestamp()) * 1000)::bigint;
    end if;
  end if;
  new.sincronizado_em := now();
  return new;
end
$$;

create function public.depois_de_gravar_registro() returns trigger
language plpgsql security definer set search_path = '' as
$$
begin
  insert into public.historico (uuid_local, autor_nome, acao, versao)
  values (new.uuid_local, public.meu_nome(),
          case when tg_op = 'INSERT' then 'criado' else 'alterado' end, new.versao);
  return null;
end
$$;

create trigger registro_antes before insert or update on public.registros_campo
  for each row execute function public.antes_de_gravar_registro();
create trigger registro_depois after insert or update on public.registros_campo
  for each row execute function public.depois_de_gravar_registro();

-- Permissões -----------------------------------------------------------------

do $$
declare t text;
begin
  foreach t in array array['perfis','projetos','propriedades','areas','pontos_coleta','etapas',
    'documentos','formularios','limites_conama','relatorios','registros_campo','analises_agua',
    'historico']
  loop
    execute format('alter table public.%I enable row level security', t);
    execute format('revoke all on public.%I from anon, authenticated', t);
    execute format('grant select on public.%I to authenticated', t);
  end loop;
end $$;

grant insert, update on public.registros_campo to authenticated;
grant insert on public.analises_agua to authenticated;

create policy ler on public.perfis for select to authenticated using (user_id = auth.uid());
create policy ler on public.projetos for select to authenticated using (public.ve_projeto(id));
create policy ler on public.propriedades for select to authenticated
  using (public.ve_projeto(projeto_id) and (not sigiloso or public.eh_equipe()));
-- Áreas, pontos, análises e histórico herdam a visibilidade do item pai.
create policy ler on public.areas for select to authenticated
  using (exists (select 1 from public.propriedades p where p.id = propriedade_id));
create policy ler on public.pontos_coleta for select to authenticated
  using (exists (select 1 from public.areas a where a.id = area_id));
create policy ler on public.etapas for select to authenticated using (public.ve_projeto(projeto_id));
create policy ler on public.documentos for select to authenticated
  using (public.ve_projeto(projeto_id) and (not sigiloso or public.eh_equipe()));
create policy ler on public.relatorios for select to authenticated
  using (public.ve_projeto(projeto_id) and (not sigiloso or public.eh_equipe()));
create policy ler on public.formularios for select to authenticated using (true);
create policy ler on public.limites_conama for select to authenticated using (true);

create policy ler on public.registros_campo for select to authenticated
  using (public.eh_equipe() or (public.ve_projeto(projeto_id)
    and exists (select 1 from public.pontos_coleta p where p.id = ponto_id)));
create policy incluir on public.registros_campo for insert to authenticated
  with check (public.eh_equipe() and autor_id = auth.uid());
create policy alterar on public.registros_campo for update to authenticated
  using (public.eh_equipe()) with check (public.eh_equipe());

create policy ler on public.analises_agua for select to authenticated
  using ((not sigiloso or public.eh_equipe())
    and exists (select 1 from public.pontos_coleta p where p.id = ponto_id));
create policy incluir on public.analises_agua for insert to authenticated
  with check (public.eh_equipe() and autor_id = auth.uid());

create policy ler on public.historico for select to authenticated
  using (exists (select 1 from public.registros_campo r where r.uuid_local = historico.uuid_local));

-- Arquivos (buckets privados) ------------------------------------------------

insert into storage.buckets (id, name, public)
values ('fotos', 'fotos', false), ('relatorios', 'relatorios', false);

create policy fotos_incluir on storage.objects for insert to authenticated
  with check (bucket_id = 'fotos' and public.eh_equipe());
create policy fotos_ler on storage.objects for select to authenticated
  using (bucket_id = 'fotos' and (public.eh_equipe() or exists (
    select 1 from public.registros_campo r where r.foto_path = 'fotos/' || objects.name)));
create policy relatorios_ler on storage.objects for select to authenticated
  using (bucket_id = 'relatorios' and exists (
    select 1 from public.relatorios r where r.arquivo = objects.name));
