# Jornal

App para Android que anota tus días trabajados y calcula cuánto debes recibir. Antes se llamaba ChambApp.

**[Descargar Jornal.apk](../../raw/main/Jornal.apk)** (versión 3.0, Android 8 o superior)

<img src="capturas/dia.png" width="240" alt="Vista del día"> <img src="capturas/semana.png" width="240" alt="Vista de la semana"> <img src="capturas/lugares.png" width="240" alt="Lista de lugares y personas con liquid glass"> <img src="capturas/alarma.png" width="240" alt="Alarma a pantalla completa">

## Qué hace

- Confirma tu asistencia y anota la hora de salida.
- Calcula el pago del día y las horas extra, al minuto.
- Muestra cuánto debes recibir por semana, mes y año.
- Deja elegir qué día empiezan tu semana y tu mes de pago, y marcarlos como pagados o pendientes.
- Avisa, si quieres, para marcar la entrada y la salida: con notificación, con alarma a pantalla completa o con las dos, cada una a su hora.
- Deja elegir el tono y la vibración de la notificación y de la alarma.
- Puede dejar de avisar la entrada y la salida cuando la semana ya está pagada.
- Recuerda marcar los pagos de la semana y del mes.
- Permite marcar un día como pagado aparte, para no sumarlo a la semana.
- Separa varios lugares de trabajo, cada uno con su pago, su horario y sus personas. Se pueden ordenar y mover arrastrando.
- Permite anotar también a otras personas.
- Mantiene los mismos datos en varios celulares, si entras con tu cuenta de Google.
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
3. Para actualizar, instala la versión nueva encima, sin desinstalar la anterior. Si tienes ChambApp, Jornal la reemplaza y conserva tus datos.

Play Protect puede avisar que no conoce la app, porque no está en Play Store.

SHA-256 del APK: `84d34a89dca297668db3dbcb1e01bee9d093b13d9692abbad2b6b84495e2c041`

`ChambApp.apk` es una copia del mismo archivo, para que los enlaces antiguos sigan funcionando.

## Tus datos

Todo se guarda en tu celular. Entrar con Google es opcional: si lo haces, tus días, notas, pagos, lugares y personas también se guardan en una carpeta oculta de tu propio Google Drive, para tenerlos en tus otros celulares. Las fotos, los recordatorios, el tema y el idioma no se suben. La app solo usa internet para esa sincronización, y quien la hizo no recibe tus datos.

Lee la [política de privacidad](https://benja024.github.io/Jornal/privacidad.html) y las [condiciones de uso](https://benja024.github.io/Jornal/terminos.html).

Si no usas una cuenta y desinstalas la app, los datos se pueden perder. Usa Ajustes > Copia de mis datos > Guardar en archivo para guardar un respaldo con tus notas y fotos.

Los cálculos son una ayuda y no reemplazan tu liquidación de sueldo.

## Armar el APK

En Ubuntu, instala los paquetes que indica `armar.sh` y ejecuta `bash armar.sh`. La app está en `assets/index.html` y la parte de Android en `src/`. Un APK firmado con otra llave no puede entrar con Google, a menos que registres tu propio proyecto en Google Cloud.

Las letras incluidas usan la licencia SIL Open Font License; los textos están en `licencias-letras/`.
