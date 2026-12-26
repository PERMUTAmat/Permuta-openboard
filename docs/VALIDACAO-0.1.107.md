# Validação 0.1.107

- Canvas Android sincronizado: a reprodução confirmou bitmap correto que não era exibido pelo compositor desynchronized. Captura real da tela confirmou o fundo após a correção.
- Mudanças consecutivas de cor e padrão testadas em quadro, rascunho e nota. Fundo de teste azul em nota confirmado no framebuffer real: RGB 39,59,135.
- Imagem com seis faixas atravessando os tiles durante arrasto: seis cores conferidas no framebuffer real, sem cortes. Referência do snapshot de arraste corrigida.
- Teclado Android aberto e fechado num PDF temporário: 667 frames observados, viewport de 823 para 440 CSS px, backing estável de 1269 px, zero frames com canvas vazio. Contextos sincronizados e backing preservado em mudanças de altura.
- Testes Windows e bundle Android: Espaço com Texto e imagens; menu Android acima; barra das notas com contraste; fundos repetidos; navegação por página em PDF de 36 páginas, nos dois sentidos; liberdade para navegar manualmente na lateral.
- Regressões de pinça, estudo dividido, marca-texto, exportação original, texto/camadas, cadeado e opacidades passaram.
- Linux validado pelo pipeline antes da publicação. Quadros temporários não foram salvos na biblioteca. Compilação de diagnóstico não publicada.

O desempenho depende do dispositivo, documento e conteúdo. Não há garantia de ausência de qualquer defeito.
