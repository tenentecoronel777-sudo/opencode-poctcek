# opencode-pocket

App Android (Expo + React Native + TypeScript) para rodar o OpenCode no proprio celular como assistente pessoal completa.

## Status
- [x] Passo 1: base do projeto (scaffold Expo, template blank-typescript)
- [x] Passo 2: estrutura de pastas + navegacao + tema (dark/light)
- [x] Passo 3: provedores/modelos + controle de dados (local, sem motor)
- [x] Passo 4: chats/sessoes locais (historico salvo no aparelho, sem motor)
- [x] Passo 5: motor/conexao (remoto agora; local via Termux/endpoint 127.0.0.1:4096; runtime embutido no APK em preparo)
- [x] Passo 6: webview interno + extras (navegador, biblioteca de arquivos, voz, integracoes, permissoes do aparelho, diagnostico)
- [x] Passo 7: design da interface (inspirado em cl0udly-mobile)
- [x] Passo 8: novass telas de assistente (imagem, calendario, agent actions)

## MVP (nucleo)
- Motor OpenCode rodando no celular (sem PC)
- Chat com resposta em tempo real (streaming)
- Sessoes (criar/listar/reabrir/renomear/fixar/excluir)
- Provedores/modelos com API key guardada com seguranca
- Workspace/pasta local basica
- Aparencia basica (tema escuro/claro)

## Novas funcionalidades (assistente pessoal)
- **Gerar imagem** — cria imagens por IA com prompt, estilos (realista, ilustracao, anime, 3d, esboço) e historico
- **Meu dia (calendario)** — tarefas, compromissos e lembretes com solicitacao de permissao ao calendario nativo
- **Agent Actions** — a assistente executa acoes em sites: cadastros, preenchimento de formularios, navegacao, com historico e status
- **Provedores fáceis** — tela para adicionar novos provedores/APIs rapidamente

## Rodar (dev)
```bash
npm run android
```
Requer Android SDK/adb configurado para instalar no aparelho/emulador.

## Design da interface

A interface segue o estilo **cl0udly-mobile**, sem mascote (bichinho removido):

- **Tela inicial limpa** — cabecalho com status do motor, acoes rapidas (Nova conversa, Gerar imagem, Meu dia), sessoes recentes
- **Drawer lateral** — navegacao deslizante com avatar, chats, provedores, uso de tokens, ajustes
- **Chat** — mode line "OpenCode · Modelo · Provedor", chat bubbles arredondadas, composer com moldura fina embaixo
- **Sessoes** — fixadas no topo, lista limpa com acoes de fixar/renomear/excluir
- **Engine status badge** — indicador de conexao
- **Paleta "calm paper"** — tons neutros de papel (light) e preto AMOLED (dark), com accent violeta
- **Dark/Light mode** — persistido em AsyncStorage, acompanha o sistema do Android
- **Bottom tab bar** — 4 tabs: Chat, Sessoes, Ferramentas, Ajustes

## Próximos passos (bloqueados por ambiente)
- Build de APK via EAS: `npx eas build --platform android` (requer Java/JDK + Android SDK, nao disponivel neste computador)
- Teste real em dispositivo Android (permissoes, webview nativo, TTS, SMS, integracoes OAuth)
