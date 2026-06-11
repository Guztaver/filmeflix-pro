# Documento de Visão Arquitetural — CineTrack

**Disciplina:** Programação para Dispositivos Móveis
**Valor:** 15 pontos
**Data de Entrega:** 09/06/2026

---

## Parte 1: Definição do Produto

### Nome e Propósito do App

**CineTrack** é um aplicativo mobile de descoberta e curadoria pessoal de filmes. O problema principal que ele resolve é a **paralisia de escolha** — usuários de serviços de streaming gastam em média 18 minutos por sessão apenas decidindo o que assistir. O CineTrack ataca esse problema oferecendo:

1. **Descoberta inteligente:** navegação por filmes populares, mais bem avaliados e lançamentos, com dados consolidados do TMDB (The Movie Database).
2. **Curadoria pessoal offline-first:** o usuário monta sua watchlist pessoal que funciona mesmo sem internet, servindo como "bolso cultural" para quando estiver no cinema, em uma locadora ou discutindo filmes com amigos.
3. **Tomada de decisão rápida:** interface minimalista com foco no pôster, nota agregada e sinopse — sem infinite scroll viciante.

**Público-alvo:** cinéfilos casuais e entusiastas, de 16 a 45 anos, que consomem conteúdo via streaming e desejam organizar o que assistir.

### Fluxo de Dados Básico

```
                      ┌──────────────────┐
                      │   TMDB API (Nuvem) │
                      │  api.themoviedb.org │
                      └────────┬─────────┘
                               │ HTTPS/REST
                               │ JSON (kotlinx.serialization)
                               ▼
┌──────────────────────────────────────────────────────┐
│              Dispositivo Mobile                       │
│                                                      │
│  ┌──────────┐    ┌──────────────┐    ┌────────────┐ │
│  │   UI      │◄───│  ViewModel   │◄───│ Repository │ │
│  │ (Compose) │    │  (StateFlow) │    │ (SSOT)     │ │
│  └──────────┘    └──────────────┘    └─────┬──────┘ │
│                                            │         │
│                              ┌─────────────┤         │
│                              ▼             ▼         │
│                     ┌──────────┐   ┌────────────┐   │
│                     │ Room DB  │   │  Retrofit   │   │
│                     │ (Local)  │   │  (Remoto)   │   │
│                     └──────────┘   └────────────┘   │
└──────────────────────────────────────────────────────┘
```

**O que vem da API (nuvem):**
- Catálogo de filmes (popular, agora em exibição, mais votados, lançamentos)
- Detalhes individuais de cada filme (sinopse, elenco, avaliações)
- Busca textual de filmes
- Autenticação do usuário (servidor próprio simulado neste protótipo)

**O que fica no banco de dados local (Room/SQLite):**
- Cache do catálogo para acesso offline (entidade `movies`)
- Estado da watchlist pessoal (campo `inWatchlist` na entidade `movies`)
- Dados do usuário autenticado (entidade `users`)
- Fila de sincronização para ações offline (entidade `sync_queue`)

---

## Parte 2: Decisões de Arquitetura e Engenharia

### 1. Gestão de Identidade e Autenticação (Login)

**Abordagem escolhida: Autenticação híbrida com email/senha + provedores de identidade (Google, Apple)**

Implementamos dois fluxos de autenticação:

1. **Email/senha tradicional:** o app envia credenciais para um endpoint REST (`POST /auth/login`), recebe um JWT (JSON Web Token) e armazena o token em memória (`SessionManager`). O token é anexado automaticamente a todas as requisições subsequentes via OkHttp Interceptor.

2. **Login social (Google):** o fluxo é simulado no protótipo atual, mas a arquitetura está preparada para integrar com o Firebase Authentication ou Google Identity Services. O token de ID do Google seria enviado ao backend para validação e troca por um JWT proprietário.

**Segurança da sessão:**

- Tokens são armazenados apenas em memória (nunca em SharedPreferences ou arquivos), mitigando ataques de acesso a storage.
- O `SessionManager` é um singleton thread-safe com `@Volatile`, garantindo visibilidade entre threads.
- Implementamos suporte a refresh token na camada de serviço (`POST /auth/refresh`), permitindo rotação de tokens sem reautenticação.
- O logout é completo: invalida o token no servidor, limpa a sessão local e remove os dados do usuário do Room DB.

**Trade-offs:**
- **Vantagem:** controle total sobre o fluxo de autenticação, sem vendor lock-in.
- **Desvantagem:** maior complexidade de implementação comparado a delegar 100% ao Firebase Auth.
- **Risco mitigado:** o interceptor OkHttp garante que tokens expirados sejam detectados antes de qualquer requisição.

### 2. Modelo de Negócios e Pagamentos

**Modelo freemium com assinatura:**

O CineTrack adota o modelo **freemium** com dois níveis:
- **Plano Gratuito:** acesso ao catálogo básico, watchlist limitada a 50 filmes, anúncios nativos.
- **Plano Pro (assinatura mensal/anual):** watchlist ilimitada, recomendações personalizadas por IA, sem anúncios, temas exclusivos.

**Implementação de cobrança — Google Play Billing:**

Por ser um app distribuído na Google Play Store, a cobrança de bens digitais **deve** obrigatoriamente usar o **Google Play Billing Library** (política da loja). Nossa arquitetura prevê:

1. **Camada de abstração de pagamento (`BillingRepository`):** isola a lógica do Play Billing do resto do app, permitindo trocar de gateway sem impacto no domínio.
2. **Verificação server-side:** após a compra, o app envia o `purchaseToken` para nosso backend, que valida com a Google Play Developer API antes de liberar os recursos premium. Isso previne ataques de falsificação de recibos no client.
3. **Cache local de entitlements:** o status da assinatura é salvo localmente (com TTL de 24h) para funcionar offline e evitar chamadas ao backend em toda abertura de tela.

**Trade-offs:**
- Google Play Billing cobra 15% nos primeiros US$ 1M e 30% acima — aceitamos essa taxa em troca da conveniência e conformidade.
- Para iOS, seria necessária uma implementação separada via StoreKit, mas a camada de abstração minimiza o retrabalho.

### 3. Ciclo de Vida e Gestão de Atualizações

**Versionamento da API:**

Adotamos **versionamento por path** na URL da API: `/v1/`, `/v2/`, etc. Cada versão tem comportamento independente e o app compila contra uma versão específica (definida em `BuildConfig.API_BASE_URL`). Isso permite que `v1` e `v2` coexistam no servidor.

**Estratégia para descontinuação de versões antigas:**

Quando uma versão da API precisa ser descontinuada, seguimos este ciclo:

| Fase | Período | Ação no Servidor | Ação no App |
|------|---------|------------------|-------------|
| 1. Depreciação | 90 dias antes do shutdown | Endpoints retornam header `Deprecation: true` e `Sunset: <data>` | App exibe banner não-bloqueante "Atualize para continuar recebendo novidades" |
| 2. Modo degradado | 30 dias antes | Endpoints respondem com dados reduzidos + warning | App mostra alerta persistente com link direto para a Play Store |
| 3. Bloqueio | Data final | Endpoints retornam HTTP 410 Gone com campo `min_version_code` | App bloqueia uso e redireciona para atualização obrigatória |

**App desatualizado vs. API nova:**
- O `min_version_code` é checado pelo servidor no header de cada requisição. Se o `versionCode` do app for menor que o mínimo exigido, o servidor retorna **HTTP 426 Upgrade Required** com a URL da Play Store no corpo. O interceptor OkHttp captura esse código e dispara um fluxo de "atualização forçada" na UI.

**Migração de banco de dados local (Room):**
- Usamos `fallbackToDestructiveMigration()` como estratégia de fallback segura: se o schema mudar e a migração não for fornecida, o banco é recriado. Como os dados críticos estão na nuvem, a perda do cache local não é catastrófica.
- Para dados do usuário (watchlist), implementaríamos migrações manuais com `Migration(x, y)` no futuro.

**Trade-offs:**
- Manter versões antigas da API por 90 dias consome recursos do servidor, mas preserva a experiência de usuários que demoram a atualizar.
- `fallbackToDestructiveMigration` é seguro para cache, mas perigoso para dados do usuário — mitigamos isso mantendo a watchlist sincronizada com o backend.

### 4. Arquitetura de Apresentação (MVVM vs. Outros Padrões)

**Decisão: Manter MVVM como padrão arquitetural.**

O CineTrack foi construído com **MVVM (Model-View-ViewModel)** usando os seguintes componentes oficiais do Android:

- **View:** Jetpack Compose (`@Composable` functions)
- **ViewModel:** `androidx.lifecycle.ViewModel` com `StateFlow` para expor estado
- **Model:** Repositories + Room Database + Retrofit API

**Justificativa para manter MVVM:**

| Critério | MVVM no CineTrack | Alternativas consideradas |
|----------|-------------------|--------------------------|
| Observabilidade reativa | `StateFlow` + `collectAsState()` integram-se nativamente com Compose | MVI adicionaria complexidade desnecessária para telas simples |
| Testabilidade | ViewModels são testáveis com injeção de dependência (Hilt) e corrotinas | MVP exige interfaces View mockáveis extras |
| Curva de aprendizado | Padrão já dominado pela equipe (vem da base do FilmeFlix) | Redux/MVI exigiria reeducação do time |
| Integração com Hilt | `@HiltViewModel` injeta dependências automaticamente | Padrões sem DI integrada exigem fábricas manuais |
| Suporte Google | Componente de primeira classe no Android Architecture Components | — |

**Por que NÃO usar MVI (Model-View-Intent):**
- MVI brilha em telas com múltiplos efeitos colaterais concorrentes (ex.: chat em tempo real). No CineTrack, as interações são majoritariamente lineares (carregar catálogo → clicar filme → adicionar à lista), então MVI adicionaria boilerplate de `Reducer` e `SideEffect` sem benefício proporcional.

**Por que NÃO usar MVP (Model-View-Presenter):**
- MVP com Compose exigiria `remember` + lambdas para comunicação View↔Presenter, perdendo a reatividade nativa do `collectAsState()`. O ViewModel já ocupa o papel do Presenter com ciclo de vida gerenciado automaticamente.

**Evolução prevista:** se o app crescer para incluir features como chat em tempo real sobre filmes ou recomendações colaborativas, consideraríamos um **MVVM + MVI híbrido**, onde telas simples mantêm MVVM e telas complexas adotam MVI com `Channel` para efeitos únicos (one-shot events).

### 5. Fluxo de Dados e Single Source of Truth (SSOT)

**Decisão: Manter Single Source of Truth (SSOT) com o banco local como fonte de verdade.**

No CineTrack, o **Room Database é a única fonte de verdade para a UI**, e a API serve exclusivamente para **atualizar o banco local**. Implementamos isso no `MovieRepository`:

```kotlin
fun getPopularMovies(): Flow<Resource<List<Movie>>> = flow {
    emit(Resource.Loading)
    // Room emite dados cacheados via Flow
    movieDao.getAllMovies().collect { localMovies ->
        if (localMovies.isNotEmpty()) {
            emit(Resource.Success(localMovies.map { it.toDomain() }))
        }
    }
}

suspend fun refreshPopularMovies(): Resource<List<Movie>> {
    // API atualiza o banco, que por sua vez atualiza a UI
    val response = apiService.getPopularMovies()
    movieDao.insertMovies(response.body()!!.results.map { it.toEntity() })
}
```

**Fluxo completo:**
```
API → DTO → Entity → Room DB → Flow<List<Entity>> → Repository → Domain Model → ViewModel → StateFlow → Compose UI
```

**Prós do SSOT no contexto do CineTrack:**

1. **Consistência:** a UI sempre reflete o estado do banco local, nunca tendo "duas verdades" (cache em memória vs. dados da API).
2. **Offline-first por construção:** como a UI observa o Room, os dados já estão disponíveis antes mesmo de qualquer chamada de rede. Se a API falhar, o usuário ainda vê o catálogo cacheado.
3. **Reatividade automática:** quando a API atualiza o banco, o `Flow` do Room notifica automaticamente o Repository → ViewModel → UI, sem necessidade de callbacks manuais.
4. **Resiliência a falhas de rede:** o cache local sobrevive a erros de rede, quedas de servidor e rate limiting.

**Contras e mitigações:**

| Contra | Mitigação |
|--------|-----------|
| Dados podem ficar stale (desatualizados) | Implementamos TTL de 7 dias no cache (`deleteOldCache()`). Além disso, o `PullToRefreshBox` permite ao usuário forçar atualização manual. |
| Dupla fonte de dados aumenta complexidade | A complexidade é encapsulada no Repository. ViewModels e telas consomem apenas `StateFlow<UiState>`. |
| Conflitos de escrita offline | A fila `sync_queue` registra ações pendentes. Quando a conexão retorna, o `ConnectivityRepository` processa a fila em ordem. |

**Alternativa considerada: API como fonte de verdade + cache em memória**
- Rejeitada porque exigiria lógica manual de cache/invalidação em cada ViewModel, violando DRY e dificultando o modo offline.

### 6. Resiliência e Offline-First (Conexão Instável)

**Estratégia: Offline-First com sincronização otimista.**

O CineTrack foi projetado assumindo que a **conexão é a exceção, não a regra** — especialmente relevante no Brasil, onde quedas de sinal são comuns em transporte público e áreas rurais.

**Comportamento quando o usuário fica offline:**

| Ação do usuário | Comportamento offline |
|----------------|----------------------|
| Navegar catálogo de filmes | Dados cacheados do Room são exibidos normalmente |
| Ver detalhes de filme já visto | Detalhes cacheados disponíveis |
| Ver detalhes de filme novo | Tenta carregar da API → exibe mensagem "Indisponível offline" |
| Adicionar/remover da watchlist | **Funciona offline!** A ação é aplicada ao Room e enfileirada no `sync_queue` |
| Buscar filmes | Busca apenas no cache local (`LIKE '%query%'` no SQLite) |
| Login | Indisponível (requer rede para validar credenciais) |

**Sincronização quando a conexão retorna:**

O `ConnectivityRepository` registra um `NetworkCallback` no `ConnectivityManager`. Quando a rede volta:

1. O callback dispara `processSyncQueue()`
2. A fila `sync_queue` (tabela Room) é processada em ordem FIFO
3. Cada ação é executada contra a API remota
4. Itens com sucesso são removidos da fila
5. Itens que falham têm `retryCount` incrementado; após 3 tentativas, são descartados com log de erro

**Monitoramento de conectividade na UI:**

- O `ConnectivityRepository.isOnline: StateFlow<Boolean>` é observado pelo `HomeViewModel`
- Um banner sutil "Você está offline. Exibindo dados salvos." aparece no topo da tela
- O ícone de watchlist reflete o estado local imediatamente (UX otimista), e potenciais conflitos são resolvidos na sincronização (last-write-wins)

**Trade-offs:**
- **Vantagem:** experiência contínua, sem telas de "sem conexão" que bloqueiam o uso.
- **Desvantagem:** sincronização otimista pode causar conflitos (ex.: usuário removeu da watchlist em outro dispositivo). Como o CineTrack é principalmente single-device, aceitamos last-write-wins como estratégia de resolução.

### 7. Observabilidade e Monitoramento

**Ferramentas e estratégias para monitorar o app em produção:**

#### 7.1 Crash Reporting — Firebase Crashlytics

- Captura crashes fatais e não-fatais com stack traces completas
- Agrupa crashes por similaridade, facilitando priorização
- Registra eventos-chave personalizados: `login_success`, `login_failure`, `api_error`, `sync_conflict`
- Logs de breadcrumbs permitem reconstruir a sequência de ações do usuário antes do crash

#### 7.2 Performance Monitoring — Firebase Performance

- Monitora tempo de startup do app (crítico para retenção — apps que demoram >3s perdem 50%+ de usuários)
- Rastreia latência de requisições de rede (percentis p50, p90, p99)
- Screen rendering time para telas Compose

#### 7.3 Análise de Rede — OkHttp EventListener + Custom Metrics

- O `OkHttpClient` já está configurado com interceptor de logging (nível `BODY` em debug, `NONE` em release)
- Para produção, adicionaríamos um `EventListener` que reporta:
  - Tempo de DNS resolution
  - Tempo de TLS handshake
  - Tempo de request/response
  - Códigos HTTP retornados (para detectar taxa de erros)

#### 7.4 Métricas de negócio — Analytics (Firebase/Amplitude)

- Eventos: `movie_viewed`, `added_to_watchlist`, `removed_from_watchlist`, `search_performed`
- Funis de conversão (gratuito → trial → assinante)
- Retenção D1, D7, D30

#### 7.5 Configuração dinâmica — Firebase Remote Config

- Feature flags para rollout gradual de novas funcionalidades
- Kill switch para desabilitar endpoints problemáticos sem deploy
- A/B testing de variações de UI

**Como saberíamos de problemas antes dos usuários reclamarem:**

| Problema | Detecção | Alerta |
|----------|----------|--------|
| Crash generalizado | Crashlytics velocity alert | Slack/email automático quando crash-free rate < 99% |
| API lenta (>2s p95) | Performance Monitoring | Alerta quando latência excede threshold |
| Erro 5xx em massa | OkHttp EventListener → métricas de erro | Dashboard com taxa de erro por endpoint |
| Watchlist não sincroniza | Evento `sync_failure` no Analytics | Investigação manual se >5% dos usuários |

**Trade-offs:**
- Firebase (Crashlytics + Performance + Analytics) é a escolha pragmática por ser nativo do ecossistema Google e gratuito para a escala inicial.
- Para usuários preocupados com privacidade, o app ofereceria opt-out de analytics (conforme GDPR/LGPD), desabilitando a coleta de eventos não-essenciais.

---

## Resumo da Stack Tecnológica

| Camada | Tecnologia | Justificativa |
|--------|------------|---------------|
| UI | Jetpack Compose + Material 3 | Toolkit declarativo moderno, reduz boilerplate vs XML, integração nativa com StateFlow |
| Arquitetura | MVVM | Padrão consolidado, suporte oficial do Google, testável |
| DI | Hilt (Dagger) | Compile-time, integrado com ViewModel e Navigation |
| Banco Local | Room (SQLite) | Type-safe, integrado com Flow (reativo), migrations gerenciáveis |
| Rede | Retrofit + OkHttp + kotlinx.serialization | Leve, maduro, interceptors para auth/logging |
| Imagens | Coil (Compose) | Carregamento assíncrono com cache em memória/disco, suporte nativo a Compose |
| Navegação | Navigation Compose | Type-safe com argumentos, integrado com Hilt |
| Monitoramento | Firebase Crashlytics + Performance + Analytics | Ecossistema integrado, gratuito para escala inicial |
| Pagamento | Google Play Billing v6 | Obrigatório pela política da loja |

---

## Conclusão

O CineTrack representa uma evolução natural dos conceitos trabalhados no projeto FilmeFlix, elevando o padrão arquitetural de um app de catálogo simples para uma plataforma completa com:

- **Autenticação segura** com suporte híbrido email/social
- **Modelo de negócios freemium** integrado ao ecossistema Google Play
- **Gestão profissional de versionamento** de API com estratégia clara de depreciação
- **MVVM com SSOT** garantindo consistência de dados e testabilidade
- **Offline-first** por construção, reconhecendo a realidade de conectividade do usuário brasileiro
- **Observabilidade completa** com ferramentas de mercado

Cada decisão arquitetural foi ponderada em seus trade-offs, evitando o dogma de "bala de prata" e reconhecendo que arquitetura de software é o exercício constante de balancear requisitos conflitantes com os recursos disponíveis.
