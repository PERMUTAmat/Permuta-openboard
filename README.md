<p align="center"><img src="icone-permuta.png" width="88" alt="Ícone do Permuta Openboard"></p>
<h1 align="center">Permuta Openboard</h1>
<p align="center"><strong>Um espaço para escrever, desenhar e estudar PDFs.</strong><br>Gratuito, de código aberto e sem assinatura. Windows · Android · Linux.</p>
<p align="center"><a href="https://github.com/PERMUTAmat/Permuta-openboard/releases/latest"><img alt="Versão estável" src="https://img.shields.io/github/v/release/PERMUTAmat/Permuta-openboard?label=est%C3%A1vel&color=397969"></a> <a href="LICENSE"><img alt="Licença MIT" src="https://img.shields.io/badge/licen%C3%A7a-MIT-397969"></a> <a href="https://github.com/PERMUTAmat/Permuta-openboard/issues"><img alt="Sugestões e problemas" src="https://img.shields.io/github/issues/PERMUTAmat/Permuta-openboard"></a></p>
<p align="center"><a href="https://github.com/PERMUTAmat/Permuta-openboard/releases/latest"><strong>Baixar versão estável</strong></a> · <a href="CHANGELOG.md">Novidades</a> · <a href="docs/VERSOES.md">Estável e beta</a> · <a href="https://github.com/PERMUTAmat/Permuta-openboard/issues/new">Enviar sugestão</a></p>

![Visão ilustrativa das funções do Permuta](docs/images/apresentacao.svg)

## Novidades da 1.2.0

Exportação SVG, encaixe de ângulos com cadeados manuais, novas formas e melhorias em notas/PDF. [Notas completas](docs/NOTAS-1.2.0.md).

## Escreva do seu jeito

- **Reels/Shorts:** enquadramento 1080 × 1920 em 100%, com rolagem contínua para baixo e zoom mínimo de 100%. No Windows, use a roda para zoom e Shift + roda para rolagem.

- **Caneta e desenho:** diferentes pontas, pressão em dispositivos compatíveis, marca-texto, borracha, laço e laser temporário com cores e tempo ajustáveis.
- **Matemática e geometria:** formas editáveis, sólidos, reconhecimento de formas ao segurar a caneta, polígonos regulares, ângulos e texto com LaTeX offline.
- **Estudo de PDFs:** escreva e grife nas páginas; mantenha notas e rascunhos ao lado do material. Pesquise notas, navegue por miniaturas e marque páginas favoritas.
- **Organização:** camadas, imagens, múltiplos quadros, busca, pastas e lixeira. Tela infinita ou formatos de folha, com fundos e cores personalizáveis.
- **Seus arquivos:** exportação em PDF e PNG, backup editável `.permuta` e exportação de PDF com notas clicáveis. A abertura dessas notas depende do leitor de PDF utilizado.

O trabalho fica no dispositivo e não exige conta. **Não há sincronização automática entre aparelhos.** Faça backups regulares.

## Baixe e comece

Na [última release estável](https://github.com/PERMUTAmat/Permuta-openboard/releases/latest), abra **Assets** e escolha o arquivo da sua plataforma:

| Plataforma | Download | Como abrir |
| --- | --- | --- |
| Windows 10/11 | `Permuta-Openboard-Windows-1.2.0.zip` | Extraia tudo e abra `Permuta Openboard.exe`. Requer Microsoft Edge e .NET Framework 4.x. |
| Android 8+ | `Permuta-Openboard-Android-1.2.0.apk` | Abra o APK no aparelho e autorize a instalação pela origem utilizada, se solicitado. |
| Linux | `Permuta-Openboard-Linux-1.2.0.zip` | Extraia e execute `sh "Abrir Permuta.sh"`. Requer Python 3.9+ e navegador atualizado. |

O ZIP de código-fonte é opcional; você não precisa dele para usar o app. `SHA256SUMS.txt` permite conferir a integridade dos downloads.

**Ao atualizar:** faça um backup antes. No Windows, feche o programa e preserve a pasta `dados`. No Android, instale o APK oficial por cima da versão anterior, sem desinstalar nem limpar os dados. No Linux, preserve o diretório de dados indicado no guia incluído no pacote.

## Versões e novidades

**1.2.0** acrescenta Reels/Shorts, referência para a caneta no Windows e fundos geométricos nítidos ao ampliar. Veja o [changelog](CHANGELOG.md).

- **Estável:** release marcada como **Latest**; recomendada para uso regular.
- **Beta:** quando disponível, será marcada como **Pre-release**, com nome `X.Y.Z-beta.N`. É uma versão de teste e não substitui a estável automaticamente.
- **Histórico:** as [releases anteriores](https://github.com/PERMUTAmat/Permuta-openboard/releases) permanecem disponíveis com suas notas.

Não existe beta publicada apenas por haver código novo no repositório. Leia a [política de versões](docs/VERSOES.md) para entender o marco 1.0 e os próximos números.

## Ajude a melhorar

Encontrou um problema? [Abra uma issue](https://github.com/PERMUTAmat/Permuta-openboard/issues/new) com versão do app, sistema, dispositivo e passos para reproduzir. Imagens ou vídeos ajudam; evite incluir documentos e dados pessoais. Sugestões de funções também são bem-vindas.

Para trabalhar no código, veja o [guia de desenvolvimento](docs/DESENVOLVIMENTO.md). Alterações no desenho devem preservar os testes de regressão e também ser verificadas em aparelho real.

## Licença

[MIT](LICENSE). As dependências mantêm suas próprias licenças; consulte também [MathJax](LICENSE-MathJax.txt) e [PDF-Lib](LICENSE-PDFLib.txt). Compatibilidade e fluidez variam com o dispositivo; a versão estável não é uma promessa de ausência de bugs.
