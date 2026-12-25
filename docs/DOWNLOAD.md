# Permuta Openboard 0.1.94

Aplicativo gratuito para escrita, matemática e anotações.

## Baixar

Desça até **Assets** abaixo e escolha:

- **Windows:** `Permuta-Openboard-Windows-0.1.94.zip` — extraia tudo e abra **Permuta Openboard.exe**.
- **Android:** `Permuta-Openboard-Android-0.1.94.apk` — baixe no aparelho e instale por cima da versão anterior.

- **Linux:** `Permuta-Openboard-Linux-0.1.94.zip` — extraia tudo e execute `sh "Abrir Permuta.sh"`. Requer Python 3.9+ e navegador atualizado.

O arquivo de código-fonte é opcional.

## Novidades

- Publicação para validar o aviso de atualização da versão 0.1.93. Mantém as funções e correções anteriores.

- Aviso visível na tela inicial quando uma nova versão está disponível no GitHub, com acesso direto ao download. A versão instalada também aparece no início.
- Primeiro porte Linux, com o mesmo motor de desenho, salvamento local e backups compatíveis.
- Verificação dos bugs de LaTeX, opacidades e preenchimento no Microsoft Edge e na bateria Linux; atualização das cópias locais do Windows e reinicialização das janelas antigas.

- Correção de formas que desapareciam ao alterar cor, opacidade ou ativação do preenchimento na seleção inicial. A alteração aparece imediatamente, com desfazer preservado.

- Opacidades independentes para caneta, formas, texto e laser, preservadas ao trocar de ferramenta e reabrir o aplicativo.
- Formas reconhecidas a partir da caneta usam a opacidade do traçado configurada em Formas; escrita comum mantém a opacidade da caneta.
- Padrões: caneta e contorno em 100%, preenchimento de novas formas ativado em 40%. Configurações já escolhidas são preservadas.

- LaTeX: fontes grandes deixam de encolher ao digitar valores como 150; prévia mantém o tamanho real, inclusive ao mudar rapidamente a fonte.
- Textos novos começam com opacidade de 100%, sem herdar a transparência da caneta; a prévia respeita a opacidade configurada do próprio texto.

- Android: correção da escrita, borracha e texto com o dedo em aparelhos sem caneta ativa, incluindo o POCO X5 Pro testado. Aparelhos com S Pen mantêm o dedo para navegação.
- Novo modo de entrada em Configurações → Escrita: automático, caneta ou toque.
- Compatibilidade com códigos de botões de canetas Xiaomi/Redmi; os botões físicos ainda precisam de confirmação com a caneta real. Atalhos continuam desativados por padrão.
- Cabeçalho e editor de texto adaptados às telas de celulares.

- Cadeado: bloqueia zoom e arrasto com um dedo; dois dedos movem a tela sem alterar a escala.
- Opção para ocultar a barra de zoom em Configurações → Fundos.
- Guia de uso em Configurações → Atalhos.
- Android: Abrir PDF ao lado de Inserir do álbum, com acesso a Recentes e pastas. As páginas entram como imagens no quadro, prontas para anotar e marcar sem encobrir letras escuras.

Ao atualizar, preserve a pasta `dados` no Windows; no Android, instale por cima. Faça backup dos seus quadros.

Windows 10/11 com Edge · Android 8 ou superior com WebView atualizado.
