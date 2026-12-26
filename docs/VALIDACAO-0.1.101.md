# Validação local 0.1.101

Sem publicação no GitHub.

- Desfazer exclusivo do PDF no modo lateral, sem alterar o rascunho.
- Notas abertas ao lado do PDF; faixa verde de posicionamento mais visível.
- Seleção por dedo e laço misto preservam formas, imagens e traços no motor compartilhado.
- Destino de imagem e colagem capturado antes das operações assíncronas.
- Recorte exige indicar a área de origem; resultado entra no rascunho/nota.
- Passagem nos dois sentidos com resistência roxa e desfazer atômico; sombra removida.
- Contagem por miniatura; lista pesquisável de notas, página atual destacada, editar/renomear/excluir.
- Repintura de fundo do PDF adiada durante gestos no quadro lateral.

Verificações: suites study-split, study-v4, study-v2, study-v3, image-ink-group, selection-scale-all; study-split e study-v4 também executadas com o pacote Android real e ponte nativa simulada. 53 testes unitários e quatro testes do servidor Linux passaram. Interface Android e capturas Windows/Android verificadas. APK assinado instalado no Samsung SM-X520; lista de notas e PDF real de 835 páginas conferidos. Linux: pacote e servidor verificados, sem teste interativo de hardware Linux nesta sessão.

Limpeza: aproximadamente 20,24 GB → 5,29 GB, redução de 73,9%. Removidos perfis de navegador descartáveis de testes. Bibliotecas pessoais, backups, ferramentas e chave de assinatura preservados. O executor passa a remover seus perfis temporários após fechar o navegador.

A fluidez depende do hardware e da complexidade do documento; estes testes não demonstram ausência absoluta de atraso ou de qualquer bug.
