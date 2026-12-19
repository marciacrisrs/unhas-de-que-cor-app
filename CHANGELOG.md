# Changelog

## Unreleased

### Qualidade
- Benchmark de segmentação por categoria de mão, com a pior primeiro, e meta de curto prazo de no máximo 5% da tinta fora da unha (#194)

### Sobre o app
- Nova seção "Créditos de terceiros" com o modelo de unhas (nail-color-studio, de Ferri Krisdiantoro), MediaPipe, TensorFlow Lite e as fontes; o repositório ganha `THIRD_PARTY_NOTICES.md` (#195)

### Documentação
- Primeira comparação do modelo YOLOv8 de unhas com o atual, só em teste: melhor nas fotos públicas, mas espalha mais na pele das amostras do app e a licença do YOLOv8 (AGPL-3.0) ainda precisa ser resolvida; nada muda no app (`docs/nail-segmentation-candidate.md`)

### Ao vivo
- As mensagens de falha deixam de falar em "foto" no ao vivo, como "Não consegui identificar uma unha nesta foto" (#193)

## 1.0.25 — (versionCode 26) · teste fechado, 19/12/2026

### Foto e ao vivo
- O polegar fica fora do preenchimento de buracos do #189: visto de lado, ele juntava a pele de cima à unha (#191)

## 1.0.24 — (versionCode 25) · teste fechado, 19/12/2026

### Foto e ao vivo
- Buracos e "mordidas" que o modelo deixava dentro da unha passam a ser pintados, dentro do próprio contorno da máscara; não pinta fora dele nem junta pedaços separados (#189)

## 1.0.23 — (versionCode 24) · teste fechado, 19/12/2026

### Ao vivo
- Ao abrir, os primeiros quadros sem mão mantêm "Preparando prévia"; "Mão não detectada" só aparece no 6º quadro seguido sem mão (#187)
- Mão perto e borrada: unha com máscara maior que 1,5 × a placa estimada fica sem tinta naquele quadro, no lugar de uma mancha na ponta do dedo; na foto nada muda (#187)

### Documentação
- Volta a regra de TDD (Red → Green → Refactor) em `AGENTS.md` e `CONTRIBUTING.md`, apagada sem querer no squash do #124; o guia `.github/copilot-instructions.md` aponta para ela

### Resultado
- As 5 cores da Vult passam a usar a amostra de cor da marca (Beleza na Web, 19/12/2026) e deixam de ser estimadas; "Morango" virou "Rosa Morango", o nome na loja. Com o tom certo, o Elogiar (rosa) deixa de ser sugerido para o Vermelho Cereja, que passa a mostrar Risqué "Padrãozinho Para Quem?". Impala, Colorama e Avon continuam estimadas: não achamos amostra de cor dessas marcas

## 1.0.22 — (versionCode 23) · teste fechado, 19/12/2026

### Ao vivo
- Polegar visto de lado: a tinta fica dentro de uma faixa em volta do eixo da unha quando a máscara passa de 1,5 × a placa estimada (#183)

## 1.0.21 — (versionCode 22) · teste fechado, 19/12/2026

### Resultado
- Abaixo do nome da cor, "Parecido com: Risqué Duna": o esmalte real mais próximo, do catálogo de 61 cores da Risqué (tom aproximado, tirado do simulador do site da marca). Nada aparece quando nenhum esmalte é parecido o bastante (#170)
- O "Parecido com" também sugere 39 cores mais vendidas de Impala (16), Colorama (15), Vult (5) e Avon (3). Essas marcas não publicam o tom, então ele foi estimado pela foto do frasco na loja, e o app só sugere quando a cor é bem próxima (ΔE até 8, contra 13 das cores com tom oficial) (#177)

### Teste fechado
- Resumo de uso guardado só no celular, para medir o teste fechado (#169)

## 1.0.20 — (versionCode 21) · teste fechado, 18/12/2026

### Detecção / ao vivo
- Na foto, unhas que a janela do dedo não achou são recuperadas pela foto inteira (todas as unhas em 36 de 53 fotos de teste, antes 19) (#175)
- Ao vivo: a tinta é desenhada no próprio quadro analisado, com o MediaPipe em modo vídeo; o aviso de mão só aparece depois de 3 quadros sem mão (#176)

### Visual
- A unha é a estrela no Resultado e no Início (#168)
- Mãos de exemplo com máscara das unhas em quatro tons de pele (#172)
- Estado vazio com unhas pintadas e Perfil com ícones (#173)
- Ícone e tela de abertura com a marca (#174)

## 1.0.19 — (versionCode 20) · teste fechado, 15/12/2026

### Ao vivo
- Mais leve (uma passada do MediaPipe por quadro), só a tinta sobre a câmera e borda suave (#166)

### Resultado
- Botões sem corte; Compartilhar inteiro (#166)

## 1.0.17 — (versionCode 18) · teste fechado, 15/12/2026

### Ao vivo
- Volta a achar as unhas e a cor segue o formato da unha, polegar incluído (#163)

## 1.0.16 — (versionCode 17) · teste fechado, 14/12/2026

- Ao vivo abre na câmera traseira, com botão para trocar (#157)
- Release escolhe a faixa da Play: teste interno ou fechado (#160)
- Visual etapa 2: Início e Resultado no layout do guia (#161)

## 1.0.15 — (versionCode 16) · teste interno, 14/12/2026

- Atalho do ao vivo no topo e detecção da mão funcionando no build de release (#154)
- Visual etapa 1: paleta do guia, pílulas e ícones de linha (#159)

## 1.0.14 — (versionCode 15) · teste interno, 13/12/2026

### Try-on / unha humana
- Calibração da placa não extrapola a tip landmark; a ponta do esmalte termina no limite observado da unha
- Largura do centro do almond ficou conservadora para reduzir spill nas pregas periungueais
- Nova barreira final recorta qualquer alpha do feather que tenha escapado do polígono anatômico antes do recolor
- Testes de regressão cobrem ponta da placa e alpha fora da placa
- Cada dedo escolhe o componente da máscara pela placa calibrada e pela ponta do dedo, não mais "o maior do recorte"; o polegar deixa de pintar a unha do indicador
- Uma mesma placa nunca é pintada por dois dedos; o dedo que perde aparece no diagnóstico como `plate_claimed_by_closer_finger`
- Download do modelo de segmentação confere o SHA-256 antes de entrar no build
- A região onde o modelo procura a unha cobre a borda livre da unha; o overlay ao vivo continua na placa anatômica
- O polegar volta a usar o eixo MCP→TIP na busca: o eixo IP→TIP pintava pele em fotos de unhas curtas

## 1.0.13 — (versionCode 14)

### Unha humana / honestidade
- Foto e Live nunca pintam elipse/adesivo: sem máscara de placa, a prévia some e o rótulo não diz “na sua mão”
- Máscaras elipse (`retinta_vinho`, `morena_nude`, `morena_clara_coral`, `media_rosa`, `retinta_polegar`) saíram do APK; só `clara_vermelho` permanece em `MASK_SAMPLES`
- Chrome do Live em chips (não barra opaca cobrindo unhas)

## 1.0.12 — (versionCode 13)

### Correções
- Live Try-On: recorte da máscara na borda do frame (sem crash/`getPixels` OOB)
- Foto da mão: save serializado e persistência confirmada sobrevive se a tela for fechada
- Resultado: a mesma sessão não sorteia outra cor após morte do processo
- Favoritos: cores salvas pelo coração aparecem mesmo sem linha no histórico
- Meu estilo: toques rápidos nos chips não perdem seleção

### Unha humana / Live
- Tracker esquece placa quando o dedo some; geometria inválida e predição fora do quadro desaparecem em vez de pintar pele
- Almond mais estreito, cutícula mais curta, unha curta squoval; segmenter não restaura almond cheio na pele
- Pipeline de foto não pinta elipse quando a máscara falha
- Resultado → Minha mão volta ao Resultado (não à Home)
- Aba Favoritos com chrome de aba (coração), distinto do Histórico

### Qualidade
- Especialista de anatomia da unha (`human-nail-anatomy-reviewer`) separado de visão e de render
- `keystore.b64` ignorado no git

## 1.0.11 — (versionCode 12)

### Try-on
- Entrada navegável de Live Try-On (câmera)
- Crash ao sair do Live ou sem câmera frontal
- Inferência Live mais barata; métricas de pipeline

### Acessibilidade / release
- Auditoria de a11y (chips 48dp, anúncio de loading/erro)
- Checklist de release do MVP

## 1.0.8 — (versionCode 9)

### Try-on / visão
- Floor de confiança centralizado (`DetectionConfidenceFloor`)
- Detecção mais robusta em luz difícil (flash, contraluz, tip-glare)
- Feedback tipado de falha (`DetectionFailureReason`) com mensagens amigáveis
- CTA “Tentar outra foto” quando a prévia é aproximada ou não detectada
- Claim FULL só com presence forte, tip-span aberto e ≥3 unhas de qualidade

### Qualidade
- Matriz de testes de visão documentada (`docs/vision-test-matrix.md`)
- Checklist de device real (`docs/device-testing.md`)
- Keystores ignorados no git

## 1.0.1 — release Play (versionCode 2)

- Mesmo conteúdo da 1.0.0; bump obrigatório porque o `versionCode 1` já foi usado na Play.

## 1.0.0 — em preparação

### App
- Recomendação de cores por contexto / “por mim” / estilo
- Histórico e favoritos locais (Room)
- Cadastro de mão (câmera, galeria ou amostras) + try-on na foto
- Temas claro e escuro; identidade Playfair + Poppins

### Qualidade
- CI: Detekt, Lint, unit tests, JaCoCo domain/app, assemble debug/release
- SonarCloud via Gradle com Quality Gate bloqueante (`SONAR_QUALITY_GATE_WAIT=true`)
- R8/minify no release; workflow `Release AAB` automático em tags `v*` (+ dispatch manual)

### Notas de loja (quando publicar)
- App offline (sem permissão INTERNET no manifesto mesclado)
- Câmera opcional; foto da mão fica no armazenamento local do app
- Textos: `docs/play-listing.md` · Privacidade: `docs/privacy-policy.md`
