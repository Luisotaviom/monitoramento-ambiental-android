# Configurar o Supabase

Tempo estimado: 10 minutos. Sem isso o app funciona em **modo demonstração**.

1. Em <https://supabase.com>, crie um projeto (plano Free, região *South America (São Paulo)*). Guarde a senha do banco.
2. **SQL Editor > New query**: cole todo o conteúdo de `supabase/01_schema.sql` e clique em **Run**. Rode uma única vez.
3. Nova query: cole `supabase/02_dados.sql` e **Run**.
4. **Authentication > Users > Add user > Create new user**, marcando **Auto Confirm User**. Crie:
   - `admin@teste.com`
   - `tecnico@teste.com`
   - `empresa@teste.com`

   Defina uma senha para cada um e guarde.
5. SQL Editor: cole `supabase/03_perfis.sql` e **Run**. O resultado deve ter 3 linhas.
6. **Storage > relatorios > Upload files**: envie os 4 arquivos de `app/src/main/assets/relatorios/`, mantendo os nomes e sem criar pasta.
7. **Project Settings > API Keys** (ou o botão **Connect**): copie a *Project URL* e a chave *publishable* (ou a *anon public* legada).
8. Em `local.properties`, na raiz do projeto, acrescente:

   ```properties
   SUPABASE_URL=https://SEU-PROJETO.supabase.co
   SUPABASE_ANON_KEY=sua-chave-publica
   ```

9. Recompile (**Build > Rebuild** no Android Studio, ou `./gradlew assembleDebug`).

**Nunca** use a chave `secret` ou `service_role` no app: ela ignora todas as permissões. O `local.properties` não vai para o Git.

## Para dar acesso a um colega

No painel: **Organization > Team > Invite**. Para só compilar o app, basta enviar a URL e a chave pública.

## O que cada perfil enxerga

| | Administrador | Equipe técnica | Empresa (`emp-001`) |
|---|---|---|---|
| Projetos | todos | todos | só os da própria empresa |
| Itens sigilosos | sim | sim | não |
| Registrar coletas e análises | sim | sim | não |

As regras são aplicadas no servidor por RLS (`01_schema.sql`).

## Como demonstrar um conflito

1. Entre como `tecnico@teste.com`, registre uma coleta e aguarde ficar `SINCRONIZADO`.
2. Ligue o modo avião, abra **Registros e histórico**, edite o registro e salve.
3. No painel, em **Table Editor > registros_campo**, altere um valor da coluna `campos` desse registro.
4. Desligue o modo avião e toque em **Sincronizar agora**.
5. O registro fica em `CONFLITO`. Toque nele e em **Resolver conflito**.
