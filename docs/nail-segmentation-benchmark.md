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
