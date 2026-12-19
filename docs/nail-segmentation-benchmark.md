# Nail segmentation benchmark

## Objetivo

Impedir que a precisão do Try-On seja avaliada por uma única foto ou por ajustes manuais de constantes.

## Pipeline avaliado

```text
MediaPipe Hand Landmarks
        ↓
Nail ROI
        ↓
NailSegmenter
        ↓
NailMask + boundaryPolygon
        ↓
color application
```

MediaPipe localiza a mão/dedos. Ele não é a ground truth da lâmina ungueal.

## Dataset mínimo

Manter de 20 a 30 cenas anotadas, cobrindo:

- diferentes tons de pele;
- unhas curtas, médias e longas;
- esmalte claro, escuro e sem esmalte;
- polegar;
- dedos parcialmente sobrepostos;
- rotação/inclinação;
- iluminação boa, baixa e com highlights;
- fundos com objetos próximos;
- diferentes distâncias da câmera.

Cada cena deve ter uma máscara binária da lâmina ungueal. A anotação é feita uma vez e não é alterada pelo algoritmo.

## Gate de precisão

| Métrica | Gate |
|---|---:|
| IoU | ≥ 0,85 |
| erro médio de borda | ≤ 3 px |
| falso positivo | ≤ 2% |

A implementação em `NailSegmentationBenchmark` calcula IoU, precision, recall, erro de borda simétrico e falso positivo.

## Regra de decisão

Uma alteração só pode substituir o segmentador atual se:

1. passar o gate no conjunto inteiro;
2. não regredir nenhum cenário crítico;
3. melhorar ou manter o tempo de segmentação;
4. passar os testes automatizados.

Uma melhoria visual em uma única fotografia não é evidência suficiente.

## Performance

Para o modo Live, a meta posterior à precisão é:

- preview ≥ 15 FPS;
- segmentação pesada somente quando necessária;
- ROI pequena em vez da imagem inteira;
- tracking entre inferências;
- evitar alocações de `Bitmap` por frame.

A performance não deve ser otimizada antes de existir uma segmentação correta; depois disso ela passa a ser um gate de produção.

## Seleção da unha por dedo (dez/2026)

`tools/benchmark_nail_component_selection.py` roda o modelo TFLite do app nas 6 fotos de `hand_samples`, com a mesma ROI, o mesmo recorte de contexto (×1,75) e os mesmos limiares do `TfliteNailPlateSegmenter`, e compara como cada dedo escolhe o componente da máscara. Mede só a escolha do componente, antes dos refinadores (`StrictNailPlateBoundaryRefiner`, `NailContourEdgeSpecialist`), que dependem de `Bitmap` e não rodam fora do Android.

| Foto | Antes: dedos com máscara / pares pintando a mesma unha | Depois |
|---|---|---|
| clara_vermelho | 5 / 1 (IoU da imagem 0,778) | 5 / 0 (IoU 0,841) |
| media_rosa | 5 / 1 | 4 / 0 (polegar fica sem pintura) |
| morena_clara_coral | 5 / 1 | 5 / 0 |
| morena_nude | 5 / 1 | 5 / 0 |
| retinta_polegar | 5 / 0 | 5 / 0 |
| retinta_vinho | 5 / 1 | 5 / 0 |

Causa: o ponto-semente era o meio do eixo DIP→TIP, que nessas poses cai na pele; sem componente sob a semente, a regra pegava o maior componente do recorte, quase sempre a unha do indicador. O polegar pintava a unha do indicador e a unha real do polegar ficava sem cor.

Correção: `NailComponentSelector` pontua cada componente pela sobreposição com o polígono da placa e pela distância até a ponta do dedo, e nunca cai para "o maior"; `NailMaskConflictResolver` garante que uma placa fique com um dedo só (o de ponta mais próxima). A versão Kotlin do seletor foi conferida contra o protótipo Python nos 30 recortes (30/30).

Observação para a Etapa 3 da #114: nas 6 fotos o polígono calibrado da placa fica deslocado para trás (em direção à articulação) e é mais curto que unhas longas. O modelo compensa porque o recorte tem contexto ×1,75; a calibração não foi alterada aqui.

## Posição da placa estimada (Etapa 3 da #114, dez/2026)

O polígono que guia a segmentação (`NailRoi.polygon`) agora sai de `NailPlateCalibration.segmentationPlate`, não mais da placa anatômica. Ele define o recorte do modelo, o componente escolhido por `NailComponentSelector` e até onde `StrictNailPlateBoundaryRefiner` deixa a máscara crescer.

Medição nas 6 fotos de `hand_samples`, contra a máscara de referência (`clara_vermelho`) e as máscaras do modelo já sem duplicatas (demais fotos):

| | Placa anatômica | Placa de busca |
|---|---|---|
| IoU médio placa × unha, dedos | 0,43 | 0,60 (mínimo 0,40) |
| IoU médio placa × unha, polegar (eixo IP→TIP, revertido depois; ver abaixo) | 0,03 | 0,19 |
| Dedos pintados / pares duplicados (6 fotos) | 30 / 0 | 30 / 0 |
| IoU da imagem em `clara_vermelho` | 0,843 | 0,855 (0,860 com o polegar no eixo MCP→TIP) |

Causa: nas fotos a unha passa da landmark TIP (borda livre de unhas longas) e a placa anatômica para exatamente na TIP; o polegar usava o eixo MCP→TIP, que aponta para a base do dedo.

Mudança:

- dedos abertos: a placa de busca avança 0,40 × o eixo além da TIP, é 1,20× mais longa e 1,08× mais larga (`SEARCH_TIP_SHIFT`, `SEARCH_LENGTH_SCALE`, `SEARCH_WIDTH_SCALE`); os valores vieram de uma grade e se mantiveram melhores em cada foto deixada de fora (leave-one-out);
- polegar: mantém o eixo MCP→TIP e recebe a mesma extensão da ponta (o eixo IP→TIP da primeira versão foi revertido; ver "Unhas curtas");
- dedo de frente (unha voltada para a câmera): placa anatômica, sem mudança;
- o overlay ao vivo (`NailLandmarkMapper`) e a decisão de qual dedo é usável continuam com a placa anatômica.

No script, o polegar usava os índices 1–4 (CMC) em vez dos do app (`Finger.THUMB`: 2, 3, 3, 4); corrigido. `NAIL_PRIOR=anatomical` reproduz os números da placa anatômica.

Limite conhecido: as 6 fotos têm unhas longas. Unhas curtas não foram medidas; nelas a placa de busca fica maior que a unha e quem limita a pintura é a máscara do modelo.

## Unhas curtas (dez/2026)

As fotos de `hand_samples` só têm unhas longas. Para unhas curtas foi usada uma base pública CC0 (`vpapenko/nails-segmentation-dataset`, 52 fotos com máscara, quase todas de unhas naturais curtas), só para medir; nada dela entra no repositório. A mão foi detectada em 33 fotos. A máscara final foi aproximada como componente escolhido ∩ polígono da placa dilatado (~12% da largura), no lugar do `StrictNailPlateBoundaryRefiner` + `NailPlateMaskBoundaryGuard`, que dependem de `Bitmap`.

| 33 fotos | Placa anatômica | Busca com polegar IP→TIP (#151) | Busca com polegar MCP→TIP (atual) |
|---|---|---|---|
| IoU médio | 0,508 | 0,660 | 0,696 |
| Precisão (pintado que é unha) | 0,859 | 0,816 | 0,873 |
| Recall | 0,536 | 0,726 | 0,739 |
| Precisão só do polegar | 0,796 | 0,678 | 0,902 |
| IoU nas 5 fotos em que a unha termina até 0,2 do eixo além da TIP | 0,457 | 0,400 | 0,485 |

Mesmo em unhas curtas a unha costuma passar da landmark TIP (mediana de 0,30 do eixo DIP→TIP), por isso a extensão da ponta ajuda também nelas. O eixo IP→TIP no polegar fazia a placa cobrir a polpa do dedo em fotos de mão aberta ou de lado e pintava pele; voltou para MCP→TIP.

A medição reutilizou as funções de `tools/benchmark_nail_component_selection.py` (com `NAIL_PRIOR=anatomical` e sem ele) sobre as fotos e máscaras da base; o script de comparação em si não entrou no repositório.

## Pipeline Kotlin real e ao vivo (15/dez/2026, depois da 1.0.16)

Na 1.0.16 o ao vivo dizia "não consegui identificar uma unha" com a mão visível, e a foto pintava 3 unhas com a borda torta. As medições acima eram do port em Python, sem os refinadores. Desta vez o código Kotlin do pacote `data/vision/nail` rodou como está numa JVM, com o mesmo modelo TFLite e stubs mínimos de `android.graphics` (o harness não entrou no repositório). Mesmas 52 fotos CC0 de unhas curtas mais as 6 de `hand_samples`; a mão foi detectada em 34, e 29 têm gabarito.

Causas encontradas:

- ao vivo: `NailGeometryValidator` exigia que a máscara começasse no mesmo pixel da ROI. A máscara do TFLite vem no recorte com contexto (ROI × 1,75), então toda unha era descartada como `MASK_ROI_MISMATCH` e o quadro ficava vazio. Num quadro 480×640 (resolução padrão da análise do CameraX), 5 quadros seguidos: 0 unhas antes, 5 unhas depois. Agora a máscara precisa conter a ROI e ter no máximo 2× o tamanho dela;
- forma: o `StrictNailPlateBoundaryRefiner` estendia a pintura até o polígono geométrico (canto reto sobre a pele na cutícula, ponta da unha sem cor) e às vezes devolvia nada para uma unha que o modelo tinha achado. Agora a máscara é o componente do modelo, cercado pelo próprio casco convexo;
- polegar: com o eixo MCP→TIP a placa de busca caía longe da unha em polegares de lado. Com a máscara do modelo o eixo IP→TIP encontra muito mais polegares.

| 34 fotos (29 com gabarito) | Antes (1.0.16) | Máscara do modelo, polegar MCP→TIP | Máscara do modelo, polegar IP→TIP (este PR) |
|---|---|---|---|
| Unhas pintadas | 131 | 137 | 153 |
| Fotos com polegar pintado | 6 | 6 | 22 |
| IoU médio | 0,500 | 0,697 | 0,707 |
| Precisão (pintado que é unha) | 0,622 | 0,924 | 0,866 |
| Recall | 0,719 | 0,743 | 0,808 |

O polegar IP→TIP custa precisão: em 3 fotos de polegar de lado a cor passa da unha para a pele do dedo, e em algumas o gabarito da base não marca o polegar, o que conta como erro mesmo quando a cor está na unha. Mesmo assim a tinta fora da unha cai de ~38% para ~13%.

## Por categoria (19/dez/2026, master da 1.0.25)

A média geral esconde categorias piores. `NailSegmentationBenchmark.byCategory` agrupa os resultados e põe primeiro a categoria com mais tinta fora da unha. Meta de curto prazo: no máximo 5% da tinta fora da unha em cada categoria (`SHORT_TERM_MAX_OUTSIDE_RATIO`). A meta de longo prazo (2%) continua em `NailSegmentationScore`.

Medido com o código Kotlin do pacote `data/vision/nail` numa JVM (harness fora do repositório), nas 58 fotos (52 públicas de unhas curtas mais as 6 de `hand_samples`) em 7 condições geradas a partir de cada foto. Só entram fotos com gabarito em que o app pintou alguma unha.

| Condição | Fotos | IoU | Fora da unha |
|---|---:|---:|---:|
| jpeg forte | 48 | 0,56 | 26,7% |
| escura | 48 | 0,61 | 24,6% |
| estourada | 39 | 0,60 | 21,7% |
| pequena (480 px) | 47 | 0,64 | 19,8% |
| girada | 46 | 0,67 | 17,6% |
| luz quente | 43 | 0,68 | 15,2% |
| normal | 46 | 0,69 | 14,8% |

Nenhuma condição está na meta de 5%. O erro vem quase todo das fotos públicas de unhas curtas e de perto.

Tom de pele, só nas 4 fotos de `hand_samples` que têm máscara em `assets/hand_nail_masks` (uma foto por tom, então serve de alerta e não de média):

| Foto | Normal: IoU / fora | Escura: IoU / fora | JPEG forte: IoU / fora |
|---|---|---|---|
| clara, vermelho | 0,85 / 3,5% | 0,85 / 3,0% | 0,86 / 4,2% |
| média, rosa | 0,88 / 1,7% | 0,90 / 1,8% | 0,84 / 3,9% |
| morena clara, coral | 0,92 / 0,6% | 0,91 / 2,6% | 0,88 / 5,9% |
| retinta, vinho | 0,89 / 1,6% | 0,65 / 1,1% | 0,85 / 1,3% |

Na foto escura, a pele retinta perde cobertura (IoU 0,89 → 0,65) sem pintar mais pele. `morena_nude` e `retinta_polegar` não têm máscara, e as fotos públicas não dizem o tom de pele: medir por tom de pele de verdade pede mais fotos marcadas à mão.
