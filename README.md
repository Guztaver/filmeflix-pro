# CineTrack

> App mobile de descoberta e curadoria pessoal de filmes — projeto da disciplina de Programação para Dispositivos Móveis.

---

## Sobre

O **CineTrack** resolve a paralisia de escolha dos usuários de streaming ao oferecer descoberta inteligente de filmes via [TMDB API](https://www.themoviedb.org/) e curadoria pessoal offline-first. Monte sua watchlist, descubra lançamentos e avalie filmes — tudo com uma interface escura moderna em Jetpack Compose.

### Funcionalidades

- **Descobrir**: navegue por filmes populares, mais votados e lançamentos
- **Buscar**: pesquisa textual no catálogo do TMDB
- **Watchlist**: salve filmes para assistir depois (funciona offline)
- **Detalhes**: sinopse, nota, data de lançamento e pôster em alta resolução
- **Login**: autenticação por email/senha ou Google

---

## Stack

| Camada | Tecnologia |
|--------|-----------|
| Linguagem | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Arquitetura | MVVM + Single Source of Truth |
| DI | Hilt |
| Banco local | Room (SQLite) |
| Rede | Retrofit + OkHttp + kotlinx.serialization |
| Imagens | Coil |
| Navegação | Navigation Compose |

---

## Arquitetura

```
API (TMDB) → DTO → Room DB (SSOT) → Repository → ViewModel → Compose UI
```

O banco local é a única fonte de verdade para a interface. A API alimenta o banco, e a UI reage automaticamente via `Flow`. Consulte o [Documento de Visão Arquitetural](docs/visao-arquitetural.md) para as decisões detalhadas de engenharia.

---

## Pré-requisitos

- Android Studio Hedgehog (2024.1+) ou superior
- JDK 17+
- Android SDK 35

---

## Configuração

### 1. Clonar

```bash
git clone https://github.com/gustavomarcel/filmeflix-pro.git
cd filmeflix-pro
```

### 2. Chave da API TMDB

Crie uma conta gratuita em [themoviedb.org](https://www.themoviedb.org/settings/api) e obtenha uma chave de API.

Adicione a chave em `~/.gradle/gradle.properties`:

```properties
TMDB_API_KEY=sua_chave_aqui
```

### 3. Build

```bash
./gradlew assembleDebug
```

O APK será gerado em `app/build/outputs/apk/debug/app-debug.apk`.

---

## Estrutura do Projeto

```
filmeflix-pro/
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/filmeflix/pro/
│       │   ├── CineTrackApp.kt              # Application (Hilt)
│       │   ├── MainActivity.kt              # Activity principal + BottomNav
│       │   ├── data/
│       │   │   ├── local/                   # Room: AppDatabase, DAOs, Entities
│       │   │   ├── remote/                  # Retrofit: ApiService, DTOs
│       │   │   └── repository/              # MovieRepository, AuthRepository
│       │   ├── domain/model/                # Movie, User, Resource<T>
│       │   ├── di/AppModule.kt              # Hilt module
│       │   └── ui/
│       │       ├── navigation/NavGraph.kt
│       │       ├── theme/                   # Cores, tipografia, tema escuro
│       │       └── screens/
│       │           ├── home/                # Catálogo com grid de filmes
│       │           ├── detail/              # Detalhes do filme
│       │           ├── watchlist/           # Lista pessoal
│       │           └── login/               # Autenticação
│       └── res/                             # Strings, cores, ícone
├── docs/
│   └── visao-arquitetural.md                # Documento da OAT
├── build.gradle.kts
└── settings.gradle.kts
```

---

## Documentação

- [Documento de Visão Arquitetural](docs/visao-arquitetural.md) — responde todas as questões da OAT: autenticação, pagamentos, versionamento de API, MVVM vs alternativas, SSOT, offline-first e observabilidade.

---

## Licença

MIT
