# Mãos de exemplo e treino (try-on)

## Catálogo (`HandSampleCatalog`)

Ordem no picker: **pele retinta primeiro** (treino / prioridade mãe), depois morena, clara, etc.

| ID | Tom | Uso |
|----|-----|-----|
| `retinta_vinho` | Retinta | Treino prioridade · máscara calibrada · unhas com base clara (ver abaixo) |
| `retinta_polegar` | Retinta | Treino · pose diversa |
| `morena_nude` | Morena | Referência |
| `clara_vermelho` | Clara | Máscara calibrada (`MASK_SAMPLES`) + default do app |
| `morena_clara_coral` | Morena clara | Unhas curtas · máscara calibrada |
| `media_rosa` | Média | Unhas longas · máscara calibrada |

Fotos: `app/src/main/assets/hand_samples/`.  
Máscaras: `app/src/main/assets/hand_nail_masks/`.

## Máscara calibrada

Só IDs em `NailOverlayAnchors.MASK_SAMPLES` usam PNG de máscara.  
Hoje, uma por tom de pele: `clara_vermelho`, `media_rosa`, `morena_clara_coral`, `retinta_vinho`.  
`morena_nude` (esmalte quase do tom da pele) e `retinta_polegar` (unha natural) seguem com **MediaPipe** na foto.

Como as três máscaras novas (2026-12) foram feitas:

- Semente por unha a partir da máscara anterior; dentro de uma janela em volta dela, separação esmalte × pele por distância de cor em Lab (peso baixo para L, para o brilho não virar pele).
- Dedos: casco convexo do componente da unha + 1 px, para cobrir a borda do esmalte original.
- Polegar (visto de lado): sem casco convexo, componente preenchido e limitado à máscara anterior + 6 px, para não pegar pele.
- Borda suave (gaussiana σ 1,2). Cobertura: 2,8% a 4,5%.
- Conferido unha a unha em zoom 2x com contorno sobre a foto, e recolorindo para um tom distante (azul) para ver sobras do esmalte original.

Foto `retinta_vinho` com base clara (2026-12): a foto original tinha esmalte vinho bem escuro. Como a recoloração usa a luz relativa à média da unha, o vinho (mediana de luminância ~23 contra média ~49, puxada pelos brilhos) deixava quase toda a unha com sombra baixa, e as cores claras saíam escuras (rosa virava malva, branco virava cinza). A foto agora tem, dentro da máscara, um esmalte nude claro com a luz da original comprimida (log da luminância × 0,42) e os brilhos mantidos; restos do vinho logo fora da máscara foram preenchidos com o entorno (inpaint). A máscara não mudou. O id continua `retinta_vinho` para não quebrar preferências salvas.

Para adicionar uma máscara nova:

1. Matte pixel-accurate (placa só, soft edge, cobertura ≤ 18%) — automação de cor **não** passou na revisão de unha.
2. Regenerar âncoras pelos centróides.
3. Incluir o id em `MASK_SAMPLES` + `HandSampleMaskAssetTest`.
4. Revisar com `human-nail-anatomy-reviewer` **e** `vision-tryon-reviewer`.

## Treino JVM (pele retinta)

`HandTrainingScenes` — cenas sintéticas (RGB) para segmentação/luminância sem fotos grandes no git.  
Prioridade: `retinta_natural_plate`, `retinta_wine_polish`, `retinta_underexposed`.

## Captura da foto da usuária

Checklist em `HandCaptureGuidance` (tela Minha mão + confirmação):

- Luz frontal (janela/lâmpada); evitar contraluz e flash direto  
- Unhas de frente, dedos abertos  
- Mão preenchendo o quadro  
- Em pele retinta: luz natural ou lâmpada **na frente** da mão  

Pipeline: variantes `deepSkinLift` cedo quando a luminância média está em faixa de pele profunda subexposta (`HandInferenceVariants`).
