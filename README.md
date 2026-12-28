# Control LED

App de Android que convierte el teléfono en el control remoto de una tira LED por infrarrojos. Sin anuncios, sin suscripción y sin permiso de internet.

- Rueda con los 20 colores del mando de 44 teclas: 15 colores y 5 blancos. Encendido en el centro.
- Brillo, pausa, efectos y velocidad. Brillo y velocidad se repiten al mantener pulsado.
- Foto de fondo y color de la app a elegir.
- Tres mandos: 24 teclas A, 24 teclas B y 44 teclas.

| Rueda de color | Colores por nombre | Foto de fondo |
|---|---|---|
| ![Rueda de color con el turquesa elegido, brillo y efectos](capturas/rueda.png) | ![Botones con los 20 colores y su nombre](capturas/botones.png) | ![La rueda con una imagen de fondo](capturas/fondo.png) |

## Instalar

Descarga `ControlLED.apk` en el teléfono y ábrelo. Hace falta Android 13 o posterior y un teléfono con emisor infrarrojo.

Elige tu mando arriba a la derecha y apunta al receptor de la tira. Probado con una tira de 44 teclas; los dos mandos de 24 teclas no se han probado con luces reales.

## Compilar

En Windows, con Git Bash, Android Studio y el SDK (build-tools 36.0.0 y plataforma android-36):

```sh
bash compilar.sh
```

No usa Gradle. El script comprueba la tabla de códigos, compila y firma `ControlLED.apk`. Si no existe `clave.jks`, crea una nueva; una app firmada con otra clave no se instala encima de la anterior, hay que desinstalar primero.

## Código

- `Codigos.java`: teclas, códigos y trama NEC a 38 kHz.
- `Rueda.java`: la rueda de color.
- `Main.java`: la pantalla y el envío.

Los códigos coinciden con la tabla pública de [WLED](https://github.com/wled/WLED) (`ir_codes.h`).

## Licencia

[MIT](LICENSE)
