# Play Console — ficha da loja (1.0.17+)

Use com [`docs/privacy-policy.md`](privacy-policy.md) e
[`docs/play-console-formularios.md`](play-console-formularios.md).
Textos conferidos com o código em 15/12/2026 (master `7fd9e88`).

## Identidade

| Campo | Valor |
|-------|--------|
| Nome do app (até 30) | `Unhas de Que Cor?` (17 caracteres) |
| Alternativa com palavra de busca | `Unhas de Que Cor? Esmaltes` (26 caracteres) |
| Application ID | `br.com.unhasdequecor` |
| Idioma padrão | Português (Brasil) — pt-BR |
| Tipo / categoria | App · Beleza |
| Tags sugeridas | Beleza, Estilo de vida |
| E-mail de contato | o mesmo da política de privacidade |

O nome com "Esmaltes" ajuda na busca, mas a Google recusa nome que repete
palavra-chave sem motivo; "Esmaltes" descreve o app, então é aceitável.

## Descrição curta (até 80)

Principal (74 caracteres):

```text
A cor certa para o seu momento. Veja o esmalte na sua mão antes de pintar.
```

Alternativa (65 caracteres):

```text
A cor certa para o seu momento, com prévia do esmalte na sua mão.
```

## Descrição completa (até 4.000)

```text
A cor certa para o seu momento.

Vai trabalhar, sair num encontro, viajar ou ficar em casa? Está romântica, tranquila, criativa ou cheia de energia? Conte o momento e o Unhas de Que Cor? sugere um esmalte que combina com ele. Sem cor certa ou errada: existe a cor que faz sentido para hoje.

VEJA ANTES DE PINTAR
• Prévia da cor numa foto da sua mão, tirada na hora ou escolhida da galeria, ou numa mão de exemplo.
• Prova ao vivo com a câmera: mexa a mão e veja a cor nas unhas.
• A cor fica só na unha, no formato dela.

ESCOLHA DO SEU JEITO
• Por contexto: ocasião e humor.
• "Escolhe por mim": uma surpresa quando bate a dúvida.
• Inspiração do dia na tela inicial.
• Estilos preferidos (clássico, delicado, ousado, minimalista e outros) para afinar as sugestões.

GUARDE O QUE GOSTOU
• Favoritos e histórico das cores que você viu.
• Cores parecidas e dica de combinação em cada sugestão.
• Compartilhe a sua cor do momento com quem quiser.

SEU CELULAR, SEUS DADOS
O app funciona sem internet. A foto da sua mão, a câmera ao vivo, o histórico e os favoritos ficam só no seu celular; nada é enviado para servidores. Sem cadastro, sem anúncios.

Temas claro e escuro.
```

(Cerca de 1.200 caracteres. Sem emoji e sem "melhor app": a Google pode
recusar promessas e símbolos em excesso.)

## O que há de novo

Usar `distribution/whatsnew/whatsnew-pt-BR` (gerado pelo release).

## Imagens

| Asset | Especificação da Play | Onde está |
|-------|------|--------|
| Ícone | 512×512 PNG, 32 bits | `loja/icone-512.png` (pasta do projeto no Claude Duet) |
| Gráfico de recursos | 1024×500 PNG ou JPG | `loja/grafico-recursos-1024x500.png` |
| Capturas de celular | 2 a 8; lado maior no máximo 2× o menor | `loja/capturas/` (1080×1920) |

As capturas do emulador saem em 1080×2400 (20:9), o que passa do limite de
2:1; por isso vão numa moldura 1080×1920 com uma frase no topo
(`tools/store_assets.py`, que também gera o ícone e o gráfico).

Ordem sugerida: 1 Resultado com a cor na mão · 2 Ao vivo (print do celular,
o emulador não tem mão na câmera) · 3 Por contexto · 4 Início · 5 Histórico
e favoritos · 6 tema escuro.

## Conta e assinatura

Ver [`docs/release.md`](release.md).
