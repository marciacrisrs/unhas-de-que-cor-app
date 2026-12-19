# Changelog

## Unreleased

### Resultado
- Abaixo do nome da cor, "Parecido com: Risqué Duna": o esmalte real mais próximo, do catálogo de 61 cores da Risqué (tom aproximado, tirado do simulador do site da marca). Nada aparece quando nenhum esmalte é parecido o bastante
- O "Parecido com" também sugere 39 cores mais vendidas de Impala (16), Colorama (15), Vult (5) e Avon (3). Essas marcas não publicam o tom, então ele foi estimado pela foto do frasco na loja, e o app só sugere quando a cor é bem próxima (ΔE até 8, contra 13 das cores com tom oficial)
- As 5 cores da Vult passam a usar a amostra de cor da marca (Beleza na Web, 19/12/2026) e deixam de ser estimadas; "Morango" virou "Rosa Morango", o nome na loja. Com o tom certo, o Elogiar (rosa) deixa de ser sugerido para o Vermelho Cereja, que passa a mostrar Risqué "Padrãozinho Para Quem?". Impala, Colorama e Avon continuam estimadas: não achamos amostra de cor dessas marcas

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
