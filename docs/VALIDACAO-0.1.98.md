# Validação local — 0.1.98

## Escopo executado

- Windows: motor compartilhado em Edge, executável nativo recompilado e servidor real isolado. Livro real de 78.659.063 bytes e 835 páginas abriu por armazenamento binário e leitura HTTP parcial; estado do quadro ficou abaixo de 500 KB. Leitura do cabeçalho por Range e renderização foram verificadas.
- Samsung SM-X520 conectado: atualização por cima preservando a biblioteca; cópia do mesmo livro pelo seletor nativo, leitura dos blocos inicial e final e abertura/renderização de suas 835 páginas. Um teste revelou deslocamento de Range duplicado pelo WebView; corrigido e coberto por teste Java. Notas, retorno ao zoom anterior, ferramentas normais, seis álbuns com seis capas carregadas, Voltar e ausência de nomes undefined foram conferidos no WebView real.
- Android: pacote web real executou estudo v2/v3, 2.005 páginas, álbuns, opacidade, LaTeX, primeira seleção e controles deslizantes. APK compilado e assinatura v2/v3 verificada. A compilação final desativa depuração do WebView.
- Rolagem no Samsung: arrastos ADB no documento e painel, medição rAF durante oito segundos: 362 intervalos, mediana 16,6 ms, percentil 95 em 33,4 ms e 16 intervalos acima de 33,4 ms. O sistema estava operando a 60 Hz, embora o painel suporte 90 Hz. O app solicita a maior taxa disponível na resolução atual; o sistema e o modo de energia podem limitá-la. Isso é uma medição local, não garantia de 60/90 FPS em toda carga.
- Linux: quatro testes do servidor Python (incluindo leitura parcial/armazenamento binário), pacote com scripts LF/permissões Unix e motor compartilhado testado no navegador. Não houve teste de interface em uma instalação Linux física neste computador; o workflow de publicação inclui os testes em Ubuntu.

## Regressões

- Notas: formatos imediatos para novas notas/rascunhos, herança de formato ao converter, visualização original preservada, nenhuma abertura automática após fixar, cabeçalho móvel, alças inferiores, tela cheia, ferramentas normais, duplicar/mover/apagar, arrasto do marcador e toque versus arrasto durante escolha de posição.
- PDF: marca-texto por multiplicação preserva texto escuro, seleção recortada ao papel, RGB/opacidade externos, miniaturas não reiniciam a cena, worker separado, cache limitado, 2.005 páginas e última página exportável, backup binário portátil e rejeição de arquivo corrompido.
- Galeria: Recentes padrão no Android, capas visuais com Voltar, escolha de origem explícita, Windows preserva seletor nativo, mini galeria com paginação/rolagem e PDFs/backups compatíveis.
- Suítes de geometria, curvas, retas, sólidos, inércia, biblioteca, teclas de caneta e dois dedos; armazenamento Android e interface compacta.
- LaTeX 60–300, independência de opacidade, preenchimento na primeira seleção, imagem com escrita redimensionada em conjunto, traços/formas selecionados, texto e camadas, cadeado, pinça, importação/exportação PDF e controles deslizantes.

## Limites conhecidos

O POCO não estava conectado nesta etapa; a suíte de compatibilidade Xiaomi passou no motor, mas não substitui teste de botão com uma caneta Xiaomi física. ADB injeta eventos; isso não mede a experiência da ponta física. PDFs têm limite de 512 MB/20.000 páginas por arquivo; memória e tempo dependem da complexidade. PDF/PNG são formatos de intercâmbio; notas flutuantes editáveis são preservadas no backup .permuta. Não há garantia de ausência de bugs. Esta entrega é local; não constitui publicação no GitHub.
