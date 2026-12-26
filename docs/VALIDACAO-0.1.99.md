# Validação local — 0.1.99

- Nova suíte --study-split em Edge e no pacote web Android real: valores iniciais de navegação iguais aos quadros, preferências independentes/salvas, dois cadeados desligados inicialmente, escrita e marca-texto no PDF com rascunho aberto, editor de texto na área correta, zoom independente, área de seleção contida, copiar/colar, desfazer isolado e cancelamento ao cruzar áreas.
- Windows: eventos de mouse, rolagem por roda, Ctrl+roda, sequência de colagem (atalho e evento de área de transferência). Android: sensibilidade aplicada separadamente, movimentos de alta frequência, pinça no PDF e bloqueio total do movimento com o cadeado exclusivo.
- Teste numérico de inércia: PDF e quadro com os mesmos parâmetros produzem o mesmo deslocamento; configuração independente muda somente o alvo. Preservados os testes de pausa antes de soltar, ausência de ricochete e equivalência a 60/90/120 Hz.
- Persistência durante tela dividida conserva a visualização normal do PDF. Fechar restaura os canvases e controles originais. Mudar de área conserva o histórico de cada uma.
- Samsung SM-X520: instalação por cima, rascunho do livro real aberto, zoom exclusivo do PDF, cadeado de navegação e traço via ADB/stylus seguido de desfazer; retorno ao PDF verificado. A injeção de eventos não substitui teste com uma caneta física.
- Regressões: opacidade por ferramenta, LaTeX, preenchimento na primeira seleção, imagem/escrita redimensionadas juntas, cadeado comum, compositor de pinça, PDF de 2.005 páginas, notas/rascunhos v2/v3 e servidor Linux.
- Windows recompilado e instalado. APK assinado; fontes compartilhadas e pacotes Windows/Android/Linux sincronizados. Sem publicação GitHub nesta etapa.

A interface Linux não foi testada em um computador Linux físico; o servidor passou nos testes automatizados e o motor compartilhado passou no navegador. O sistema pode limitar a frequência de atualização. Não há garantia de ausência de bugs.

- Ajuste visual final: cadeados e zoom em faixa cinza acima da área do PDF, conferido por teste geométrico em Windows/Android e capturas do layout.
