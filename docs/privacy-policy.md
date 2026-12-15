# Política de Privacidade — Unhas de Que Cor?

**Última atualização:** 2026-12-15  
**Aplicativo:** Unhas de Que Cor? (`br.com.unhasdequecor`)

Esta política descreve como o app trata dados. É um rascunho pronto para publicar em uma URL pública (GitHub Pages, site próprio ou doc do Play Console).

## Resumo

O app funciona **offline**. Não enviamos suas fotos, preferências ou histórico para nossos servidores — o processamento de recomendação e try-on ocorre **no dispositivo**.

## Dados que o app pode armazenar localmente

| Dado | Onde | Finalidade |
|------|------|------------|
| Preferências de estilo / tema | DataStore | Personalizar recomendações e aparência |
| Histórico de recomendações | Room | Reabrir sugestões anteriores |
| Favoritos | Room | Guardar cores que você curtiu |
| Foto da mão (opcional) | armazenamento interno do app | Prévia try-on na recomendação |
| Resumo de uso (dia do primeiro uso, dias em que abriu o app, nº de sugestões vistas, de favoritos e de try-on ao vivo) | DataStore | Mostrar seu resumo em Sobre. Não sai do aparelho; só é enviado se **você** tocar em "Enviar resumo" e escolher para onde |

A foto da mão **não entra no backup** automático do Android (ver regras de backup do app). Histórico, favoritos e preferências podem ser incluídos no backup do sistema.

## Permissões

- **Câmera** (opcional): só se você escolher capturar a foto da mão. O app não exige câmera para funcionar (há amostras e galeria).
- **Internet:** o manifesto remove a permissão de rede transitiva de bibliotecas. O app não precisa de conexão para o fluxo principal.

## Serviços de terceiros

Não usamos analytics, crash reporting remoto nem login com conta neste MVP. O resumo de uso é contado só no aparelho, sem identificador, sem foto e sem conexão.

## Compartilhamento

O app pode gerar conteúdo para você compartilhar (ex.: texto/imagem da recomendação) via intent do sistema. Isso só acontece quando **você** toca em compartilhar.

## Crianças

O app não é direcionado a menores de 13 anos e não coleta dados pessoais intencionalmente de crianças.

## Seus controles

- Remover a foto da mão nas configurações/cadastro de mão do app.
- Limpar dados do app nas configurações do Android (apaga histórico, favoritos e preferências locais).
- Desinstalar o app remove os dados locais do dispositivo.

## Contato

Para dúvidas sobre privacidade: **marciacrisrs@gmail.com**

## Alterações

Podemos atualizar esta política; a data no topo indica a versão vigente. Alterações relevantes serão refletidas nesta página e, quando necessário, nas notas da loja.
