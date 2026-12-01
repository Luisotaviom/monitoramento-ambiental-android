# Monitoramento Ambiental (Android)

Aplicativo Android nativo em **Java** para registro de atividades e coleta de informações ambientais em campo, com acesso aos projetos **Muda** e **PSA**: propriedades, áreas, pontos de coleta, análises de água e indicadores.

> Trabalho da disciplina Programação para Dispositivos Móveis (UNISC).
> Integrantes: Luis Otávio, Ariel Almeida e Artur Becker.

## O que o app faz

- Login com perfis (administrador, equipe técnica, empresa) e dados sigilosos ocultos
- Projetos Muda e PSA: propriedades, áreas, pontos, etapas e documentos
- Formulários configuráveis, com GPS e foto georreferenciada
- Coleta offline (Room) e sincronização sem duplicar (WorkManager), com tratamento de conflitos
- Mapa com propriedades, croquis e pontos (osmdroid)
- Análises de água com comparação aos limites CONAMA recebidos
- Indicadores por projeto, relatórios PDF/Excel e histórico de alterações

## Modos de execução

- **Demonstração** (padrão): dados de `app/src/main/assets/demo`. Qualquer login e senha; o perfil é escolhido na tela.
- **Supabase**: preencha `SUPABASE_URL` e `SUPABASE_ANON_KEY` em `local.properties`. Veja [docs/SUPABASE.md](docs/SUPABASE.md).

Telas, endpoints e permissões: [docs/TELAS_E_API.md](docs/TELAS_E_API.md).

## Tecnologias

- Java 17 (código) · JDK 17 ou superior para o build
- Android: minSdk 24 (Android 7.0), targetSdk 35
- AndroidX, Material Components, Room, WorkManager, OkHttp, Gson, osmdroid, Play Services Location
- Gradle 8.14.3 (wrapper) com Android Gradle Plugin 8.7.3

## Pré-requisitos

1. **JDK 17+** (testado com Temurin 21)
2. **Android SDK** com:
   - `platform-tools`
   - `platforms;android-35`
   - `build-tools;35.0.0`
3. Variável `ANDROID_HOME` apontando para o SDK (ou o arquivo `local.properties`)

Sem Android Studio, o SDK pode ser instalado pela linha de comando com `sdkmanager` (vem com o pacote *Command line tools*):

```bash
sdkmanager --licenses
sdkmanager "platform-tools" "platforms;android-35" "build-tools;35.0.0"
```

## Como compilar e testar

Na raiz do projeto:

```bash
# Testes unitários
./gradlew test

# APK de depuração (app/build/outputs/apk/debug/app-debug.apk)
./gradlew assembleDebug

# Instalar em um aparelho ou emulador conectado
./gradlew installDebug
```

Para o emulador, crie um AVD pelo `avdmanager` ou use um aparelho físico com depuração USB ativada.

## Estrutura

```
app/src/main/java/br/unisc/monitoramento/
├── data/        modelos, repositórios, Room (local) e Supabase (remote)
├── sync/        fila de envio e regra de conflito
├── ui/          uma pasta por tela
├── camera/ location/ util/
app/src/main/assets/   dados e relatórios de demonstração
supabase/              SQL do servidor
docs/                  documentação
```

## Arquitetura

- **Camadas:** `ui` → `data.repository` → `data.local` (Room) e `data.remote` (API).
- Toda coleta é gravada primeiro no aparelho; o envio é feito pelo WorkManager.
- **Retorno assíncrono** por `Callback<T>`, para manter o projeto simples.

## Segurança

- Tráfego apenas por HTTPS e autenticação por JWT.
- O app consome APIs; não se conecta ao banco. As permissões são aplicadas no servidor.
- Credenciais ficam em `local.properties`, fora do Git.
- Tokens cifrados e backup do Android desligado.
