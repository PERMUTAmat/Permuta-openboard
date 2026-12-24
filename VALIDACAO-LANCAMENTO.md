# Validação de lançamento — Permuta Openboard 0.1.80

Esta validação não é uma garantia de funcionamento em todos os aparelhos nem de ausência de bugs.

## Requisitos

- Android 8.0 (API 26) ou superior, com Android System WebView/Chrome atualizado. O APK não contém bibliotecas nativas específicas de processador: não está limitado a uma ABI ARM particular. Isso não elimina dependências do sistema e do WebView.
- Caneta ativa, pressão e rejeição de palma dependem do hardware/driver. Uma caneta capacitiva pode ser reconhecida como dedo; nesse caso use a opção de escrita com o dedo.
- Windows 10/11 com Microsoft Edge e .NET Framework 4.x. Extraia todos os arquivos do ZIP antes de abrir o executável.
- iPhone/iPad não instalam este APK.

## Verificações executadas

- 48 testes automatizados de geometria, curvas, retas, sólidos, hexágono regular, inércia, organização e integridade dos objetos: passaram.
- Armazenamento Android assíncrono, propagação de erros e round trip: passou.
- 31 cenários no navegador: seleção mista, redimensionamento, rotação, cópia/colagem, canetas, marca-texto, texto/LaTeX, páginas, exportação, pastas, lixeira, restauração e persistência: passaram.
- Layout/zoom/organização simulados em 600×960, 800×1280, 1280×800 e 1920×1200 pixels. Testes desktop em 1920×1080. São simulações de viewport, não testes físicos em outros modelos.
- Pacote web Android com ponte nativa simulada em retrato e paisagem: passou, incluindo pressão, salvamento, exportação, LaTeX offline, abas e navegação.
- Iniciador Windows: salvamento atômico, backup anterior, isolamento dos arquivos, rejeição de JSON inválido, porta ocupada, segunda instância e recuperação do registro de porta: passaram.
- APK: assinatura v2/v3 e integridade dos caminhos/assets verificadas. Mesmo certificado utilizado nas versões anteriores.
- Instalação e abertura no tablet Samsung SM-X520 conectado, Android 17, WebView 159.0.8154.107. Nenhum resultado aqui deve ser interpretado como benchmark de 60 fps em todos os aparelhos.
- Pacotes gerados por lista explícita de arquivos: dados pessoais, backups e chave de assinatura excluídos.

## Limites e suporte

Outras marcas, versões antigas do Android/WebView, canetas e aparelhos com menos memória ainda precisam de testes físicos. O consumo de memória e a fluidez variam com a resolução e a quantidade de imagens/traços do quadro. Não foi fixado requisito de RAM sem evidência de testes.

Antes de atualizar, exporte um backup .permuta. Para atualizar normalmente, instale sobre a versão anterior. Desinstalar Android remove os dados privados do app.

Ao relatar problema, inclua modelo, Android/Windows, versão do WebView/Edge, versão do Permuta e passos para reproduzir. Não envie quadros pessoais sem revisar seu conteúdo.

## Complemento — 0.1.84

49 testes unitários passaram, incluindo sequências nativas de dois dedos. Regressões do navegador verificaram desfazer/refazer em toda a tela (cantos, área fora da página, zoom e conteúdo distante), etapas vazias de seleção e padrões de nova instalação. Foram preservados os testes de contato da borracha temporária, mouse/teclado e isolamento de campos de texto. A importação/reexportação de PDF foi exercitada com Samsung Notes no tablet durante o desenvolvimento da 0.1.81. Não há promessa de teste físico em todas as marcas ou canetas.
