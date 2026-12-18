# Play Console — respostas dos formulários (Conteúdo do app)

Respostas conferidas com o código em 15/12/2026 (master `7fd9e88`). Se o app
passar a usar internet, analytics, anúncios, login ou compras, refazer tudo.

Base: para a Google, "coletar" é enviar dados para fora do aparelho; dado
processado só no celular não precisa ser declarado, mas a política de
privacidade é obrigatória mesmo assim.

## Política de privacidade

URL pública de [`docs/privacy-policy.md`](privacy-policy.md). O repositório é
público, então serve o link do arquivo no GitHub
(`https://github.com/marciacrisrs/unhas-de-que-cor-app/blob/master/docs/privacy-policy.md`).
Opcional: GitHub Pages para um endereço mais limpo.

## Acesso ao app

- **Todas as funcionalidades estão disponíveis sem restrições de acesso.**
  (Sem login, sem assinatura.)

## Anúncios

- **Não, meu app não contém anúncios.**

## Classificação de conteúdo (questionário IARC)

- E-mail de contato: o mesmo da política.
- Categoria: **Todos os outros tipos de app** (não é jogo, não é rede social).
- Violência: Não · Medo: Não · Sexualidade: Não · Linguagem imprópria: Não
- Substâncias controladas (drogas, álcool, tabaco): Não
- Jogos de azar / apostas / caça-níqueis: Não
- Interação entre usuários ou conteúdo gerado por usuários compartilhado no
  app: **Não** (o "Compartilhar" só abre o seletor do Android com um texto).
- Compartilha a localização do usuário: Não
- Compras digitais: Não
- Navegador ou mecanismo de busca irrestrito: Não (o link do GitHub abre no
  navegador do celular).

Resultado esperado: Livre (L) / PEGI 3 / Everyone.

## Público-alvo e conteúdo

- Faixas etárias: **18 anos ou mais** (sugerido; também pode marcar 13–15 e
  16–17). Não marcar faixas abaixo de 13: isso põe o app nas regras de
  Famílias, com exigências extras.
- O app pode atrair crianças sem querer? **Não.**

## Segurança dos dados

1. **Seu app coleta ou compartilha algum dos tipos de dados do usuário
   obrigatórios?** → **Não.**
   - Motivo: o manifesto remove a permissão de internet; fotos, câmera ao
     vivo, histórico, favoritos e preferências ficam no armazenamento
     interno do app; não há analytics, crash remoto, anúncios ou login.
2. Com "Não", a Play pula as perguntas de criptografia em trânsito e de
   exclusão de dados. Se aparecerem:
   - Dados criptografados em trânsito: não se aplica (nada é transmitido).
   - Forma de pedir exclusão de dados: não se aplica (não há conta nem dados
     no servidor); os dados somem ao limpar os dados do app ou desinstalar.
3. Na prévia, a ficha deve mostrar "Nenhum dado coletado" e "Nenhum dado
   compartilhado com terceiros".

Itens que **não** contam como coleta aqui, e por quê:

| Item | Por que não declarar |
|------|----------------------|
| Foto da mão, quadros da câmera ao vivo | Processados e guardados só no celular |
| Histórico, favoritos, estilos | Ficam no Room/DataStore do app |
| Backup automático do Android | Feito pela Google na conta da usuária, não pelo app |
| Compartilhar (texto) | Ação da usuária, que escolhe o destino |

## Outros formulários

- App de notícias: **Não**.
- App governamental: **Não**.
- Recursos financeiros: **Não tem recursos financeiros**.
- Saúde: **Não**.
- Declaração de ID de publicidade: **Não** usa ID de publicidade.
