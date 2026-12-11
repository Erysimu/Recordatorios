# Recordatorios – Programación Mobile (Actividad 4 · versión final candidata)

App Android de recordatorios **local-first** con **Firebase**: Kotlin, Jetpack Compose, Material 3,
Navigation, ViewModel + StateFlow, DataStore, **Room**, **Firebase Authentication** y **Cloud Firestore**.

Versión: **4.0.0-rc1** (versionCode 4).

## Configurar Firebase
1. Crear un proyecto en https://console.firebase.google.com y agregar una app Android con el paquete
   `cl.mlopez.recordatorios`.
2. Descargar `google-services.json` y copiarlo en la carpeta `app/` (está en `.gitignore`).
3. Authentication → habilitar **Correo electrónico/contraseña**.
4. Firestore Database → crear la base en **modo producción** y pegar en la pestaña **Reglas** el contenido
   de `firestore.rules` (cada usuario solo accede a `users/{su uid}/reminders`).

## Compilar y ejecutar (debug)
File → Open → carpeta `Recordatorios` → esperar el Gradle sync → **Run ▶**.

## Generar la release firmada
- **Opción A (recomendada):** Build → *Generate Signed App Bundle or APK* → crear o elegir el keystore
  (`.jks`) **fuera del repositorio** → variante `release` → generar **APK** y luego **Android App Bundle**.
- **Opción B (Gradle):** copiar `keystore.example.properties` como `keystore.properties`, completar los datos y
  ejecutar `./gradlew assembleRelease bundleRelease`.
- Salidas: `app/release/app-release.apk` y `app/release/app-release.aab` (asistente) o `app/build/outputs/...` (Gradle).

`keystore.properties`, `*.jks` y `google-services.json` no se suben al repositorio.

## Estructura
- `data/auth` – `AuthRepository` + `FirebaseAuthRepository`.
- `data/remote` – `FirestoreDataSource` (`users/{uid}/reminders/{id}`), `ResultadoRemoto`.
- `data/local` – Room (`uid` por fila), `data/preferencias` – DataStore, `data/mapper` – mapeos.
- `data/RecordatorioRepositoryLocalFirst` – coordina Room, DataStore y Firestore.
- `firestore.rules` – reglas de seguridad.
