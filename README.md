# ChambApp

App para Android que anota tus días trabajados y calcula cuánto debes recibir.

**[Descargar ChambApp.apk](../../raw/main/ChambApp.apk)** (versión 1.4, Android 8 o superior)

<img src="capturas/dia.png" width="240" alt="Vista del día"> <img src="capturas/semana.png" width="240" alt="Vista de la semana"> <img src="capturas/ajustes.png" width="240" alt="Ajustes">

## Qué hace

- Confirma tu asistencia y anota la hora de salida.
- Calcula el pago del día y las horas extra.
- Muestra cuánto debes recibir por semana, mes y año.
- Deja elegir qué día empieza tu semana de pago y marcarla como pagada.
- Permite anotar también a otras personas.
- Guarda notas por día, semana, mes y año.
- Tiene 12 temas, colores y letra a elección.
- Está en español, inglés, portugués y francés.

## Widgets

Seis widgets para la pantalla de inicio: este mes, esta semana, marcar asistencia, horas extra, resumen y calendario del mes.

<img src="capturas/widgets.png" width="640" alt="Ejemplos de los seis widgets">

## Instalar

1. Descarga el APK en tu celular y ábrelo.
2. Permite instalar apps de esa fuente si Android lo pide.
3. Para actualizar, instala la versión nueva encima, sin desinstalar la anterior.

Play Protect puede avisar que no conoce la app, porque no está en Play Store.

SHA-256 del APK: `d7e885305d39eb056fa2c231f7366aa6fbdc1676eaaf31bec278a1b6b9e71df2`

## Tus datos

La app no pide permiso de internet y guarda todo en el celular. Si la desinstalas, los datos se pueden perder: usa Ajustes > Copia de mis datos para guardar un respaldo.

Los cálculos son una ayuda y no reemplazan tu liquidación de sueldo.

## Armar el APK

En Ubuntu, instala los paquetes que indica `armar.sh` y ejecuta `bash armar.sh`. La app está en `assets/index.html` y la parte de Android en `src/`.

Las letras incluidas usan la licencia SIL Open Font License; los textos están en `licencias-letras/`.
