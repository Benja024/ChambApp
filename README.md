# ChambApp

App para Android que anota tus días trabajados y calcula cuánto debes recibir.

**[Descargar ChambApp.apk](../../raw/main/ChambApp.apk)** (versión 2.5, Android 8 o superior)

<img src="capturas/dia.png" width="240" alt="Vista del día"> <img src="capturas/semana.png" width="240" alt="Vista de la semana"> <img src="capturas/lugares.png" width="240" alt="Lista de lugares y personas con liquid glass">

## Qué hace

- Confirma tu asistencia y anota la hora de salida.
- Calcula el pago del día y las horas extra, al minuto.
- Muestra cuánto debes recibir por semana, mes y año.
- Deja elegir qué día empiezan tu semana y tu mes de pago, y marcarlos como pagados o pendientes.
- Avisa, si quieres, con notificaciones o alarmas para marcar la entrada, la salida y los pagos.
- Permite marcar un día como pagado aparte, para no sumarlo a la semana.
- Separa varios lugares de trabajo, cada uno con su pago, su horario y sus personas. Se pueden ordenar y mover arrastrando.
- Permite anotar también a otras personas.
- Guarda notas con fotos por día, semana, mes y año.
- Tiene 24 temas, colores y letra a elección.
- Incluye efectos blur y liquid glass opcionales.
- Está en español, inglés, portugués y francés.

## Widgets

Seis widgets para la pantalla de inicio: este mes, esta semana, marcar asistencia, horas extra, resumen y calendario del mes.

<img src="capturas/widgets.png" width="640" alt="Ejemplos de los seis widgets">

## Instalar

1. Descarga el APK en tu celular y ábrelo.
2. Permite instalar apps de esa fuente si Android lo pide.
3. Para actualizar, instala la versión nueva encima, sin desinstalar la anterior.

Play Protect puede avisar que no conoce la app, porque no está en Play Store.

SHA-256 del APK: `fbe89d5e63e5371a1cf3f0fd8dd397a120fc1b11f602c7bf7489c3db0caa8d9e`

## Tus datos

La app no pide permiso de internet y guarda todo en el celular. Si la desinstalas, los datos se pueden perder: usa Ajustes > Copia de mis datos > Guardar en archivo para guardar un respaldo con tus notas y fotos.

Los cálculos son una ayuda y no reemplazan tu liquidación de sueldo.

## Armar el APK

En Ubuntu, instala los paquetes que indica `armar.sh` y ejecuta `bash armar.sh`. La app está en `assets/index.html` y la parte de Android en `src/`.

Las letras incluidas usan la licencia SIL Open Font License; los textos están en `licencias-letras/`.
