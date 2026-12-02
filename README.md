# NEXORA — Vídeos Curtos e Séries Verticais

NEXORA é uma plataforma social Android nativa para vídeos curtos em tela cheia, séries verticais, doramas, histórias episódicas e produções **Originais NEXORA**. Construído em **Kotlin + Jetpack Compose + Material 3**, **AndroidX Media3 (ExoPlayer)** e **Supabase** (Auth, PostgREST, Storage e RLS).

---

## Arquitetura e Tecnologias

- **Linguagem & UI:** Kotlin, Jetpack Compose, Material 3, Navigation Compose, Coil.
- **Mídia & Desempenho:** AndroidX Media3 (`ExoPlayer`) com reprodutor único ativo no feed (evita carregar múltiplos vídeos simultaneamente), `SimpleCache` com política LRU limitada (50 MB, 150 MB ou 300 MB) e validação real de tamanho/duração antes do upload.
- **Backend (Supabase):** Autenticação (cadastro, login, recuperação de senha, refresh automático de sessão), banco PostgreSQL com RLS (Row Level Security) e Storage para vídeos, capas e avatares.
- **Persistência de Sessão:** Jetpack DataStore Preferences.
- **Monetização Gratuita:** Espaços configurados para anúncios Banner/Nativos, Intersticial em transições naturais entre conteúdos e Anúncios Recompensados opcionais (sem mensalidade e sem incentivo de cliques), usando **IDs oficiais de teste do Google AdMob** em desenvolvimento.

---

## Configuração do Supabase

Projeto alvo: `https://ufqiintjtmpggiijzhns.supabase.co`

1. Acesse o **SQL Editor** do seu projeto Supabase e execute, na ordem:
   - `supabase/migrations/0001_nexora_schema.sql`
   - `supabase/migrations/0002_rls_and_storage.sql`
2. Verifique em **Storage -> Buckets** se os buckets `videos`, `covers` e `avatars` foram criados com as políticas RLS de leitura pública e escrita restrita à pasta do próprio `auth.uid()`.
3. Copie a **Project URL** e a **anon / publishable key** em **Settings -> API** no Supabase.
   - **Atenção:** Nunca utilize a chave `service_role` no aplicativo Android ou em variáveis públicas.

---

## Variáveis de Ambiente e Segredos

O projeto usa o **Secrets Gradle Plugin** lendo o arquivo `.env` (ignorado pelo Git) com fallback para `.env.example`.

| Variável | Obrigatória | Descrição |
|---|---|---|
| `SUPABASE_URL` | Sim | `https://ufqiintjtmpggiijzhns.supabase.co` |
| `SUPABASE_ANON_KEY` | Sim | Chave pública anônima (`anon`) do Supabase |
| `ADMOB_APP_ID` | Opcional (dev usa teste) | ID do App no AdMob |
| `ADMOB_BANNER_AD_UNIT_ID` | Opcional (dev usa teste) | Unidade Banner / Nativo |
| `ADMOB_NATIVE_AD_UNIT_ID` | Opcional (dev usa teste) | Unidade Nativa |
| `ADMOB_INTERSTITIAL_AD_UNIT_ID` | Opcional (dev usa teste) | Unidade Intersticial |
| `ADMOB_REWARDED_AD_UNIT_ID` | Opcional (dev usa teste) | Unidade Recompensada |

### No AI Studio
Cadastre `SUPABASE_ANON_KEY` no painel **Secrets** do AI Studio.

### No GitHub Actions
Em **Settings -> Secrets and variables -> Actions** do repositório no GitHub, adicione:
- `SUPABASE_URL` = `https://ufqiintjtmpggiijzhns.supabase.co`
- `SUPABASE_ANON_KEY` = sua chave `anon` do Supabase
- (Opcional em produção) `ADMOB_APP_ID`, `ADMOB_BANNER_AD_UNIT_ID`, `ADMOB_NATIVE_AD_UNIT_ID`, `ADMOB_INTERSTITIAL_AD_UNIT_ID`, `ADMOB_REWARDED_AD_UNIT_ID`

O workflow `.github/workflows/android-ci.yml` usa **JDK 21** e **Gradle Wrapper (`./gradlew`)** para executar os testes unitários/Robolectric, gerar `app-debug.apk` e publicá-lo no artefato `nexora-debug-apk` para download direto na aba **Actions** do GitHub.

### Produção (AdMob)
Por padrão, `.env.example` traz os IDs oficiais de teste do Google AdMob (`ca-app-pub-3940256099942544~...`). Antes de publicar na Play Store, configure os IDs reais do seu painel AdMob nas variáveis de ambiente de release.

---

## Exportação para o GitHub

1. No menu de configurações do **Google AI Studio**, escolha **Push to GitHub** (ou **Download as ZIP** para subir manualmente).
2. Caso faça upload manual via ZIP:
   ```bash
   git init
   git add .
   git commit -m "feat: NEXORA Android app completo com Media3, Supabase e CI"
   git branch -M main
   git remote add origin https://github.com/<seu-usuario>/<seu-repo>.git
   git push -u origin main
   ```
3. Após o push, acesse **Actions -> NEXORA Android CI** no GitHub e baixe o APK gerado no artefato **`nexora-debug-apk`**.

---

## Compilação e Testes Locais

```bash
# Executar testes unitários e Robolectric
./gradlew :app:testDebugUnitTest

# Compilar APK Debug
./gradlew :app:assembleDebug
```
