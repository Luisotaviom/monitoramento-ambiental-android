# Telas, fluxos, endpoints e permissões

## Fluxo de navegação

```
Login ─► Início ─┬─► Projeto ─┬─► Propriedades ─► Áreas ─► Pontos ─► Formulário
                 │            ├─► Etapas e cronograma
                 │            └─► Documentos
                 ├─► Mapa ─► Formulário ou Análises de água
                 ├─► Análises de água
                 ├─► Indicadores
                 ├─► Relatórios (abrir ou compartilhar)
                 └─► Registros e histórico ─► Editar ou resolver conflito
```

| Tela | Classe | Requisitos |
|---|---|---|
| Login | `LoginActivity` | AM-01 |
| Início | `HomeActivity` | AM-02, AM-12 |
| Estrutura, etapas e documentos | `ListaEstruturaActivity` | AM-02 |
| Formulário de campo | `FormularioActivity` | AM-03, AM-05 |
| Mapa | `MapaActivity` | AM-06 |
| Análises de água | `AnalisesAguaActivity` | AM-07 |
| Indicadores | `IndicadoresActivity` | AM-08 |
| Relatórios | `RelatoriosActivity` | AM-09 |
| Registros e histórico | `HistoricoActivity` | AM-04, AM-11 |

AM-10 (conservação de solo) é condicional à confirmação do módulo e não foi implementado.

## Sincronização (AM-04)

1. O registro é salvo no Room com status `PENDENTE` e um UUID gerado no aparelho.
2. O `SincronizacaoWorker` (WorkManager) roda quando há rede, mesmo com o app fechado.
3. Ele consulta o UUID no servidor e decide (`RegraSincronizacao`):
   - não existe: envia a foto e insere (chave repetida é ignorada);
   - mesma data de edição: já tinha chegado, marca `SINCRONIZADO`;
   - mesma versão base: atualiza;
   - versão diferente: marca `CONFLITO`, e o usuário escolhe qual versão vale.
4. Falha de rede mantém `PENDENTE` e agenda nova tentativa com intervalo crescente.

## Endpoints consumidos

Todos por HTTPS, com os cabeçalhos `apikey` e `Authorization: Bearer <JWT>`.

| Método | Caminho | Uso |
|---|---|---|
| POST | `/auth/v1/token?grant_type=password` | Login |
| POST | `/auth/v1/token?grant_type=refresh_token` | Renovação do JWT |
| GET | `/rest/v1/{tabela}?select=*` | `projetos`, `propriedades`, `areas`, `pontos_coleta`, `etapas`, `documentos`, `formularios`, `limites_conama`, `relatorios`, `analises_agua`, `registros_campo`, `historico` |
| GET | `/rest/v1/perfis?user_id=eq.{id}` | Perfil do usuário |
| POST | `/rest/v1/registros_campo`, `/rest/v1/analises_agua` | Envio idempotente |
| PATCH | `/rest/v1/registros_campo?uuid_local=eq.{u}&versao=eq.{v}` | Atualização com controle de versão |
| POST | `/storage/v1/object/fotos/{projeto}/{uuid}/{arquivo}` | Envio de foto |
| GET | `/storage/v1/object/authenticated/{bucket}/{arquivo}` | Fotos e relatórios |

## Permissões do dispositivo

| Permissão | Uso | Se negada |
|---|---|---|
| `INTERNET`, `ACCESS_NETWORK_STATE` | API, mapa e sincronização | concedidas na instalação |
| `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` | Coordenadas da coleta | permite salvar com as coordenadas do ponto, após confirmação |
| `CAMERA` | Foto da coleta | o formulário continua sem foto |

## Proteção dos dados locais (AM-12)

- Tokens em `EncryptedSharedPreferences`, com chave no Android Keystore.
- Banco, cópias de consulta e fotos no armazenamento privado do app.
- Backup do Android desligado (`allowBackup="false"`).
- Cópias de consulta separadas por usuário e apagadas ao sair.
- Limitação: o banco SQLite e as cópias não têm cifra própria; dependem do isolamento e da criptografia do Android.

## Limitações conhecidas

- O primeiro acesso precisa de internet.
- Sem internet, o mapa mostra apenas os blocos já visitados.
- Os limites CONAMA de exemplo devem ser validados pela equipe responsável.
- O modo demonstração não envia nada: a sincronização é simulada.
