# Testar o Permuta em aparelhos remotos do Google

O serviço é **Android Device Streaming, powered by Firebase**, acessado pelo Android Studio. Ele oferece aparelhos físicos de laboratórios do Google e de parceiros, incluindo Xiaomi. A disponibilidade de um modelo ou tablet específico deve ser conferida no catálogo; não há garantia de que um modelo esteja livre.

## Cadastro e acesso

1. Entre em [console.firebase.google.com](https://console.firebase.google.com/) com sua conta Google e crie um projeto, por exemplo `Permuta testes`.
2. Use o plano **Spark**, gratuito. A tabela consultada informa **30 minutos por projeto por mês**, e não 30 minutos por aparelho ou por sessão. Spark não exige cartão. Não migre para Blaze para esta primeira etapa: no plano pago, o excedente informado é US$ 0,15 por minuto.
3. Instale a versão estável atual do [Android Studio](https://developer.android.com/studio). Abra um projeto Android; pode ser um projeto de teste vazio, pois usaremos o APK já compilado do Permuta.
4. Abra **View → Tool Windows → Device Manager** e o botão do Firebase/Device Streaming. Faça login em **Log in to Google** e escolha o projeto criado.
5. Abra **+ → Select Remote Devices**. Filtre pelo laboratório Xiaomi e confira os modelos disponíveis. Se solicitado, habilite esse laboratório no projeto pelo link exibido. O proprietário do projeto pode habilitá-lo.
6. Conecte o aparelho somente quando o APK e os testes estiverem prontos. Confira a cota restante exibida antes de iniciar.
7. Após conectar, o aparelho aparece no ADB. Instale o APK pelo terminal, usando o serial daquele aparelho:

   ```powershell
   adb devices -l
   adb -s SERIAL_REMOTO install -r "Permuta Openboard Android.apk"
   ```

8. Ao terminar, use **Return and Erase Device**. Fechar apenas a aba pode deixar a reserva ativa. Exporte os resultados antes de devolver: o dispositivo será limpo.

O plano do Firebase Test Lab também tem cotas de testes automatizados. Elas são diferentes dos minutos de **Device Streaming**, que é o serviço de controle interativo que interessa aqui.

## Roteiro para aproveitar a cota

- Primeiro minuto: modelo, Android, WebView, abertura do app e modo de entrada detectado.
- 2–6 min: escrever, apagar, marca-texto livre/retangular, formas e texto comum.
- 6–10 min: seleção, mover, redimensionar, rotação e camadas.
- 10–14 min: pinça, navegação com dois dedos, cadeado e A4.
- 14–18 min: importar PDF/imagem, marcar texto no PDF e exportar.
- 18–22 min: salvar, fechar/reabrir, retrato/paisagem e LaTeX.
- Final: exportar logs e devolver o aparelho. Reserve margem para repetir falhas.

O controle remoto permite testar o sistema e eventos de entrada. **Não garante uma caneta física sendo movimentada nem alguém pressionando os botões dela.** Podemos simular eventos compatíveis para testar o código, mas a confirmação dos botões, pressão e rejeição da palma ainda depende de um tablet Xiaomi com a caneta real. Um POCO sem digitalizador ativo também não substitui esse teste.

## Fontes oficiais consultadas

- [Instruções e laboratórios parceiros](https://developer.android.com/studio/run/android-device-streaming)
- [Cotas e preços — seção Test Lab / Android Device Streaming](https://firebase.google.com/pricing)

Confira a cota no console antes de reservar: preços, versões e catálogo podem mudar.
