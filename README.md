# Permuta Openboard

Aplicativo gratuito e de código aberto para escrita à mão e matemática no Windows e Android.

## Baixar e usar

- **[Baixar para Windows](https://github.com/PERMUTAmat/Permuta-openboard/releases/latest)**: baixe o arquivo `Permuta-Openboard-Windows-*.zip`, extraia **todos os arquivos** e abra **Permuta Openboard.exe** na pasta extraída.
- **[Baixar para Android](https://github.com/PERMUTAmat/Permuta-openboard/releases/latest)**: baixe o arquivo `Permuta-Openboard-Android-*.apk` no aparelho e instale. As próximas atualizações devem ser instaladas por cima, sem desinstalar.
- **[Todas as versões e notas](https://github.com/PERMUTAmat/Permuta-openboard/releases)**.

O ZIP de código-fonte é para quem quer estudar ou modificar o programa. Não é necessário baixá-lo para usar.

## Versão 0.1.84

Versão de lançamento com páginas e exportação PDF/PNG, pastas e lixeira, hexágono regular, prioridade para retas e roda de cores suavizada com brilho em porcentagem.

## Recursos

Tela infinita, canetas com pressão, marca-texto, borracha, laço, camadas, imagens, texto e LaTeX offline, reconhecimento e edição de formas e construção de polígonos.

Windows 10/11 com Microsoft Edge e .NET Framework 4.x. Android 8 ou superior. A fluidez depende do aparelho e da complexidade do quadro.

## Seus quadros

No Windows, a biblioteca fica na pasta `dados` junto do programa. Preserve essa pasta ao atualizar. No Android, os dados ficam no armazenamento privado do aplicativo. Use a exportação e o backup de arquivos `.permuta` regularmente.

Os arquivos pessoais e as chaves de assinatura Android não fazem parte deste repositório.

## Compilar

Windows: execute `Compilar.ps1` no PowerShell. O código do iniciador está em `Launcher.cs`.

Android: consulte os scripts e instruções da pasta `Android`. Use `Preparar ferramentas.ps1` e `Compilar Android.ps1`. Uma compilação própria usa sua própria assinatura; não substitui o APK oficial se a assinatura for diferente.

Para reconstruir o pacote de geometria e MathJax: `node "Recriar geometria.cjs"`.
Teste de geometria: `node --test tests/geometry.test.cjs`.

## Atualizações do repositório

O GitHub conectado permite que o Codex publique alterações quando solicitado nesta conversa. Alterar arquivos no computador não os envia sozinho ao GitHub.

O workflow de verificação executa testes a cada envio de código. O workflow de importação recupera uma única vez o código completo da versão 0.1.38 já publicada, verifica seu SHA-256 e preserva este README e os workflows.

As versões oficiais para download ficam em **Releases**. Testar código não publica automaticamente um novo APK. A chave oficial de assinatura permanece fora do repositório.

## Licença

MIT, conforme [LICENSE](LICENSE). MathJax usa Apache 2.0, conforme [LICENSE-MathJax.txt](LICENSE-MathJax.txt).

## Compatibilidade e suporte

Android 8.0 ou superior, com Android System WebView/Chrome atualizado. Caneta ativa e pressão dependem do suporte do aparelho; canetas capacitivas podem ser tratadas como dedo. A versão Android não instala em iPad/iPhone.

No Windows 10/11, use Microsoft Edge atualizado e extraia todos os arquivos do ZIP antes de abrir o executável. Não execute dentro do ZIP.

Consulte [a validação de lançamento](VALIDACAO-LANCAMENTO.md). Em caso de problema, informe modelo, versão do Android/Windows, versão do app e passos para reproduzir. Não desinstale para tentar corrigir sem exportar seus quadros primeiro.

## Trocar notas com outros apps e atalhos

Use **Importar** para PDF, imagens ou backups .permuta. No Samsung Notes, escolha Salvar como → Arquivo PDF → PDF padrão; depois abra/compartilhe com Permuta ou selecione o arquivo no importador. As páginas são importadas como imagens com sua aparência preservada; escreva por cima e exporte PDF/PNG. Arquivos .sdocx/.sdoc não são intercambiáveis: exporte PDF no aplicativo de origem.

Em Configurações → Atalhos, habilite o botão lateral da caneta e escolha a ação. Dois cliques podem abrir a roda de ferramentas. As opções novas vêm desativadas; o botão depende dos eventos disponibilizados pelo aparelho/driver. Gestos com os dedos e duplo clique do mouse ficam separados.

Na versão 0.1.82, o botão da caneta também é recebido durante o hover e por eventos de tecla compatíveis. Borracha temporária restaura a ferramenta ao soltar. Um e dois cliques podem executar ações fixas ou alternar entre duas ferramentas independentes. No Windows, escolha o botão direito/do meio e grave combinações de teclado na aba Atalhos. O toque com dois dedos tolera pequenos desvios sem confundir arrasto ou pinça.

Na 0.1.83, o apagamento temporário trata contato da ponta mesmo quando o botão já estava pressionado e o navegador entrega apenas movimentos. O Android recebe também as bordas de contato e reconhece o toque com dois dedos nativamente. Opções de dedo ficam apenas no Android; o Windows mantém caneta, mouse e teclado.

Na 0.1.84, desfazer/refazer por dois dedos funciona em toda a área da tela do app enquanto um quadro está aberto, sem depender da posição do último traço. Em novas instalações os atalhos vêm desmarcados e o reconhecimento de formas vem ligado. As escolhas salvas dos usuários são preservadas nas atualizações.
