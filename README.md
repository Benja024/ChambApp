# ChambApp

App para Android que anota tus días trabajados y calcula cuánto debes recibir.

**[Descargar ChambApp.apk](../../raw/main/ChambApp.apk)** (versión 1.2, Android 8 o superior)

<img src="capturas/dia.png" width="240" alt="Vista del día"> <img src="capturas/mes.png" width="240" alt="Vista del mes"> <img src="capturas/ajustes.png" width="240" alt="Ajustes">

## Qué hace

- Confirma tu asistencia y anota la hora de salida.
- Calcula el pago del día y las horas extra.
- Muestra cuánto debes recibir por semana, mes y año.
- Permite anotar también a otras personas.
- Guarda notas por día, semana, mes y año.
- Tiene 12 temas, colores y letra a elección.
- Está en español, inglés, portugués y francés.

## Instalar

1. Descarga el APK en tu celular y ábrelo.
2. Permite instalar apps de esa fuente si Android lo pide.
3. Para actualizar, instala la versión nueva encima, sin desinstalar la anterior.

Play Protect puede avisar que no conoce la app, porque no está en Play Store.

SHA-256 del APK: `a7710e5fc8e23c470f6555c43d973b6891725e7abf5c85a5dec1189c9bc62ec1`

## Tus datos

La app no pide permiso de internet y guarda todo en el celular. Si la desinstalas, los datos se pueden perder: usa Ajustes > Copia de mis datos para guardar un respaldo.

Los cálculos son una ayuda y no reemplazan tu liquidación de sueldo.

## Armar el APK

En Ubuntu, instala los paquetes que indica `armar.sh` y ejecuta `bash armar.sh`. La app está en `assets/index.html` y la parte de Android en `src/`.

Las letras incluidas usan la licencia SIL Open Font License; los textos están en `licencias-letras/`.
