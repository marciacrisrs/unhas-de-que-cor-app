# Unhas de Que Cor?

Assistente de estilo para unhas: transforma a dúvida “que cor eu passo?” em uma escolha simples, divertida e personalizada.

## Visão

Menos dúvida. Mais unha bonita.

O app recomenda cores considerando ocasião, humor e estilo — ou escolhe por você. Não existe cor certa ou errada: existe uma sugestão que combina com aquele momento.

## Fase 1 — Fundação (MVP)

- Identidade visual e design system (tema claro + escuro)
- Navegação com bottom bar + CTA central
- Tela inicial, escolha por contexto / por mim, preferências de estilo
- Motor de recomendação + tela de resultado com **try-on em foto real** (MediaPipe + máscara)
- Cadastro de **minha mão** (câmera/galeria) ou amostras curadas
- Try-on em foto real **e ao vivo** (câmera traseira, com botão para trocar, a partir do Resultado)
- "Parecido com": o esmalte real mais próximo da cor, num catálogo de 100 cores de Risqué, Impala, Colorama, Vult e Avon
- Histórico e favoritos locais (Room + DataStore), schema exportado e migrações
- Result idempotente (SavedStateHandle + `idempotencyKey`); Histórico/Favoritos restauram sem novo save
- Release com R8/minify + checklist Play (`docs/release.md`, `docs/play-listing.md`)

## Identidade visual

Paleta (contraste em pontos estratégicos):

| Token | Hex | Uso |
|-------|-----|-----|
| Base | `#FCF1EE` | Fundo |
| Superfície suave | `#ECB2C8` | Cards e áreas calmas |
| Diversão | `#F590B6` | FAB, tabs selecionadas, acentos (texto usa `onSecondary`) |
| Ação | `#A4082B` | CTAs primários |
| Identidade | `#400113` | Texto forte / marca |

Princípios de UI: cards grandes e arredondados, muito respiro no `#FCF1EE`, prévia try-on na recomendação (foto, sem ilustração vetorial). Tipografia: **Playfair Display** (títulos) + **Poppins** (UI). Guia: [`docs/visual-guide.md`](docs/visual-guide.md).

## Como contribuir

TDD é obrigatório (Red → Green → Refactor). Regras em [`CONTRIBUTING.md`](CONTRIBUTING.md) e [`AGENTS.md`](AGENTS.md); guia para agentes em [`.github/copilot-instructions.md`](.github/copilot-instructions.md).

## Stack

- Kotlin + Jetpack Compose (Material 3)
- Clean Architecture + MVVM + UDF
- Hilt, Navigation, Room, DataStore, MediaPipe Hand Landmarker
- Testes com JUnit / MockK / Truth

## Como rodar

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

Requer Android SDK (compileSdk 36) e JDK 17+.

## CI / qualidade

O mesmo conjunto do GitHub Actions:

```bash
./gradlew verifyCi
```

Isso executa, em sequência:

1. **Detekt** (`:app:detekt`) — análise estática Kotlin  
2. **Android Lint** (`:app:lintDebug`)  
3. **Testes unitários** (`:app:testDebugUnitTest`)  
4. **Cobertura do domínio** (`:app:jacocoDomainCoverageVerification`) — ≥80% linhas  
5. **Assemble debug + release**

Relatórios HTML locais:
- Domain: `app/build/reports/jacoco/jacocoDomainReport/html/index.html`
- App (Sonar): `app/build/reports/jacoco/jacocoAppReport/html/index.html`

### SonarCloud

Com token configurado:

```bash
./gradlew sonar
```

O CI não roda o Sonar; a análise é local, com o comando acima.  
Setup completo: [`docs/sonar.md`](docs/sonar.md).  
Avaliação dos especialistas (painel + backlog): [`docs/avaliacao-especialistas.md`](docs/avaliacao-especialistas.md).

Configurações em `config/detekt/detekt.yml` e `config/lint/lint.xml`.  
Workflow: `.github/workflows/ci.yml` (roda em qualquer PR e em push para `master`/`main`).

Para atualizar o baseline do Detekt após dívida conhecida:

```bash
./gradlew :app:detektBaseline
```

## Princípios

| Princípio | Decisão |
|-----------|---------|
| Simples | Escolher precisa ser rápido |
| Pessoal | A recomendação considera a pessoa |
| Visual | Cor precisa ser vista, não só descrita |
| Divertido | “Escolha por mim” faz parte da personalidade |
| Sem julgamento | Não existe escolha errada |

## Créditos de terceiros

Modelo de unhas, MediaPipe, TensorFlow Lite e fontes: autores e licenças em [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) e na tela "Sobre o app".
