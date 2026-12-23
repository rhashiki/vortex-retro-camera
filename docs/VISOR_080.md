# Vortex Retro Camera 0.8.0 Alpha

A versão de depuração aparece como **Vortex Lab** e instala o pacote `com.vortex.retrocamera.lab`. Isso permite manter a 0.7.1 assinada por outra chave de depuração. O pacote de produção continua `com.vortex.retrocamera`. As duas instalações têm preferências e registros de combinações separados.

## Fotografar

1. Escolha **Câmera** para definir o formato. VX-1 usa a proporção padrão 3:4, Rua 35 usa 2:3, Quadra usa 1:1 e Scope usa 9:16. Na horizontal, os formatos acompanham a orientação. A imagem é recortada pelo centro.
2. Abra **Lente** para simular uma resposta de cor e contraste. Cristal mantém o perfil do filme. Bruma suaviza o contraste. Solar aquece a cena e escurece as bordas. Polar reforça o contraste e os azuis. Use a pinça para o zoom real oferecido pelo CameraX.
3. Toque em **Filme** ou **Retrô** para comparar miniaturas da cena. Pressione uma miniatura por alguns instantes ou toque na estrela para alternar o favorito. A preferência fica no aparelho.
4. Use o disparador mesmo com o painel aberto. O contador avança a cada JPEG salvo e recomeça a cada 36 fotos. O app não limita os disparos por rolo.
5. Abra uma fotografia nova na galeria e toque em **Usar esta combinação**. Esse comando recupera câmera, lente e filme. Zoom, exposição, data e ajustes finos continuam independentes.

## Implementação

- `film/CameraKit.kt` define o recorte, os perfis digitais, a ordenação e a serialização. O catálogo de 17 filmes mantém os índices da 0.7.1.
- `ui/CameraScreen.kt` mantém o mesmo PreviewView ao abrir os painéis. `ui/KitPanel.kt` e `ui/KitArt.kt` desenham os seletores e as miniaturas. O painel abre sobre parte do visor e preserva o disparador.
- `MainActivity.kt` congela os parâmetros na hora do clique. O processamento recorta a imagem antes de aplicar o perfil e a textura. A impressão de data acontece depois. VX-1 com Cristal, Original, ajustes neutros e sem data conserva o caminho rápido do JPEG nativo na captura simples.
- A combinação é associada ao URI do arquivo em preferências privadas da instalação. Ela não acompanha o compartilhamento do JPEG. Reinstalar o app ou limpar os dados pode remover os registros locais.

## Verificação em aparelho físico

Confira o enquadramento do JPEG com linhas retas nas bordas. Compare o zoom com a pinça e o foco por toque nas câmeras frontal e traseira. Faça duas fotos seguidas no modo Noite e confira se o disparador volta a responder. Teste uma gravação com e outra sem microfone.

O visor aproxima a cor com uma matriz. Grão, vazamentos e data aparecem no JPEG. O modo Vídeo grava MP4 sem filtro de filme. O visor de vídeo usa a referência 16:9 e a resolução final depende do dispositivo.
