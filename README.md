# ChambApp

App para Android que anota tus días trabajados y calcula cuánto debes recibir.

**[Descargar ChambApp.apk](../../raw/main/ChambApp.apk)** (versión 1.8, Android 8 o superior)

<img src="capturas/dia.png" width="240" alt="Vista del día"> <img src="capturas/semana.png" width="240" alt="Vista de la semana"> <img src="capturas/lugares.png" width="240" alt="Lista de lugares y personas">

## Qué hace

- Confirma tu asistencia y anota la hora de salida.
- Calcula el pago del día y las horas extra.
- Muestra cuánto debes recibir por semana, mes y año.
- Deja elegir qué día empieza tu semana de pago y marcarla como pagada o pendiente.
- Permite marcar un día como pagado aparte, para no sumarlo a la semana.
- Separa varios lugares de trabajo, cada uno con su pago, su horario y sus personas.
- Permite anotar también a otras personas.
- Guarda notas con fotos por día, semana, mes y año.
- Tiene 24 temas, colores y letra a elección.
- Está en español, inglés, portugués y francés.

## Widgets

Seis widgets para la pantalla de inicio: este mes, esta semana, marcar asistencia, horas extra, resumen y calendario del mes.

<img src="capturas/widgets.png" width="640" alt="Ejemplos de los seis widgets">

## Instalar

1. Descarga el APK en tu celular y ábrelo.
2. Permite instalar apps de esa fuente si Android lo pide.
3. Para actualizar, instala la versión nueva encima, sin desinstalar la anterior.

Play Protect puede avisar que no conoce la app, porque no está en Play Store.

SHA-256 del APK: `a83a2d23cca388067ede4dee757712bf5878b81cfdcb97b4d0d1c1d1af00cc6c`

## Tus datos

La app no pide permiso de internet y guarda todo en el celular. Si la desinstalas, los datos se pueden perder: usa Ajustes > Copia de mis datos > Guardar en archivo para guardar un respaldo con tus notas y fotos.

Los cálculos son una ayuda y no reemplazan tu liquidación de sueldo.

## Armar el APK

En Ubuntu, instala los paquetes que indica `armar.sh` y ejecuta `bash armar.sh`. La app está en `assets/index.html` y la parte de Android en `src/`.

Las letras incluidas usan la licencia SIL Open Font License; los textos están en `licencias-letras/`.
