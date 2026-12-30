# FitTrackMobile y la API común

Usar el mismo backend de Fitness Tracker que la web. El contrato detallado está en AUTENTICACION.md del repositorio web. El perfil y los permisos proceden de auth/me/. El nombre de usuario de Django queda interno. El correo se envía en el cuerpo JSON. No hay cuentas, claves de servidor ni tokens incluidos en el APK de la aplicación.

## Entornos

Configurar mediante variables de entorno, propiedades Gradle del usuario o -P al compilar, sin modificar el repositorio. Las URL deben terminar en /api/ con barra final.

| Propiedad | Valor predeterminado |
| --- | --- |
| FITTRACK_DEBUG_URL | obligatoria: https://rigores.pythonanywhere.com/api/ para producción, o http://10.0.2.2:18981/api/ para pruebas locales |
| FITTRACK_RELEASE_URL | https://rigores.pythonanywhere.com/api/ |
| FITTRACK_DEBUG_GOOGLE_ID | ID público web de producción si se usa la API de producción; vacío en local |
| FITTRACK_RELEASE_GOOGLE_ID | ID público web de producción si se usa la API de producción; vacío en otros entornos |

Debug usa el paquete com.example.fittrackmobile.debug. Permite la URL HTTPS exacta de producción si se configura explícitamente, o una URL local; solo permite HTTP en 10.0.2.2 o 127.0.0.1. El modo producción comparte cuentas, entrenamientos y favoritos reales con la web, sin arrancar Django en el Mac. Las pruebas instrumentadas siguen bloqueadas fuera del entorno aislado. En un dispositivo de pruebas se puede usar adb reverse y una URL local con 127.0.0.1. Release exige HTTPS y el paquete com.example.fittrackmobile. No activar release hasta desplegar y verificar el contrato nuevo con respaldo y verificación de que la clave activa es privada.

Los dos campos de Google son el **ID público del cliente web** que verifica el servidor de cada entorno. Registrar aparte los clientes Android con el nombre del paquete de cada variante y el SHA-1 de su certificado de firma, incluido el certificado de distribución cuando corresponda. Usar el mismo proyecto OAuth que el cliente web y un dispositivo compatible con Play Services. Nunca incluir un secreto OAuth. Credential Manager pide un ID token únicamente al pulsar el botón y lo intercambia en auth/google/. Sin configuración se oculta Google. Un conflicto de correo requiere entrar por el método anterior y vincular desde la web con contraseña y consentimiento.

## Sesiones y pantallas

- Las altas, reenvíos y recuperaciones usan auth/register/, auth/verify/resend/ y auth/reset/. Una respuesta 202 solo acepta la solicitud. Abrir el enlace de correo en la web configurada con FRONTEND_URL para confirmar la contraseña o elegir una nueva. Volver a iniciar sesión en la app. Android App Links requiere verificar el dominio web y queda pendiente.
- El JWT de acceso solo vive en memoria. El de renovación se cifra con AES-GCM y Android Keystore en noBackupFilesDir, ligado a la URL de API. Al volver a abrir la app se intenta renovar. Ante 401 se permite una renovación y un reintento. Cerrar sesión elimina el estado local. No hay endpoint para revocación remota del refresh.
- La carga consulta perfil, catálogo, entrenamientos con registros anidados y estadísticas. Se actualiza al volver al inicio, al guardar y con Actualizar datos en el menú. Las métricas muestran totales del usuario, días activos de las cuatro semanas recientes según Django (UTC) y ranking. Los nombres del catálogo se conservan como los escribió el entrenador.
- En Entrenamientos, crear una sesión indicando fecha y hora locales y lugar. Tocar la tarjeta o un registro para editar o eliminar. Añadir ejercicio abre tarjetas del catálogo con búsqueda por nombre o categoría y filtro Favoritos. Los ya incluidos quedan marcados. Elegir una tarjeta abre series, cantidad según unidad, peso y descanso. Desde el catálogo se puede elegir una sesión ya creada. Entrenadores y administradores pueden además crear y editar ejercicios. Solo el administrador puede solicitar borrado y Django protege ejercicios con historial. Gestionar roles en el administrador Django.
- Favoritos consulta GET favoritos/ y escribe mediante PUT o DELETE favoritos/{id}/ con el JWT de la cuenta. Se actualiza al abrir Favoritos, volver a la app o actualizar los datos. El prototipo solo conservaba marcas en memoria durante la sesión, sin fichero local que importar. No hay endpoint de plantillas reutilizables, duración total por sesión, instrucciones técnicas, preferencias o notificaciones. Contacto sigue marcado como demostración y abre aplicaciones externas únicamente por iniciativa del usuario. No se inventan estadísticas, sesiones ni instrucciones.

## Comprobación local

Con JDK de Android Studio, SDK 36 y un emulador desechable, ejecutar desde la raíz del proyecto móvil.

```sh
FITTRACK_DEBUG_URL=http://10.0.2.2:18991/api/ ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease
```

Para las pruebas instrumentadas opcionales, usar una copia temporal de Django sin .env y con SECRET_KEY efímera, SQLite nueva, correo locmem, GOOGLE_CLIENT_ID vacío y DEBUG=True. Aplicar migraciones solo en esa copia y arrancar en 127.0.0.1:18991. Crear los usuarios sintéticos demo, coach y api con correos del mismo nombre en example.com, contraseña de prueba de LocalApiTest, VerifiedEmail y un entrenamiento propio por cuenta. Añadir coach al grupo Entrenadores. Incluir Caminar (unidad km) y Remo (reps), con nombres únicos, y crear por API otra sesión de api con lugar From API. No usar estos datos fuera del entorno aislado.

```sh
./gradlew -PFITTRACK_DEBUG_URL=http://10.0.2.2:18991/api/ :app:assembleDebug :app:assembleDebugAndroidTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -e isolated yes com.example.fittrackmobile.debug.test/androidx.test.runner.AndroidJUnitRunner
```

La suite local solo se habilita en la URL de prueba exacta y con la bandera isolated. Crea registros reales en esa base desechable. Verificar From Android desde la cuenta api del frontend local con VITE_API_URL apuntando a http://127.0.0.1:18991/api/. El APK release se compila sin firmar y no se instala.

Para la prueba cruzada, marcar Remo en la web con la cuenta api antes de instrumentar, añadir -e web yes además de -e isolated yes y comprobar después que Caminar figura como favorito y Remo ya no. La prueba crea Android UI, busca Caminar, recrea la actividad, registra 2,5 km y edita a 3,5 km.

## Series y descanso en Android

Desde Entrenamientos, añade un ejercicio del catálogo o toca un registro. Cada fila permite indicar cantidad (repeticiones enteras, minutos o km), peso en kg y descanso en segundos. Un descanso vacío equivale a null. Añadir copia los valores de la última serie. Debe quedar una como mínimo. Pulsa Descansar en una serie con segundos positivos para iniciar o sustituir la cuenta atrás. El reloj se puede pausar, reanudar y finalizar en el editor o en Entrenamientos. Utiliza elapsedRealtime, conserva el estado en el ViewModel y actualiza el aviso visual al volver a la pantalla. No emite notificaciones de sistema ni sobrevive al cierre del proceso.

La lectura usa detalle_series en orden de numero. Ausente o vacío, se repite el resumen antiguo. Antes de guardar se consulta OPTIONS registros/ con autenticación. La API nueva debe anunciar actions.POST.detalle_series como campo escribible. POST incluye entrenamiento, ejercicio y detalle_series con cantidad, peso y descanso. PATCH envía únicamente detalle_series. La respuesta debe confirmar la lista completa. Si la API solo anuncia campos antiguos se guardan únicamente series iguales mediante el formato de resumen. Si el servidor no confirma una escritura, actualizar los datos antes de repetirla para evitar duplicados.

Prueba aislada con MockWebServer y Robolectric sin credenciales ni datos de producción:

```sh
./gradlew -PFITTRACK_DEBUG_URL=http://10.0.2.2:18991/api/ :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug
```
