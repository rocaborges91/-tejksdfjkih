# Tendón Diario (v3.0)

Interfaz oscura con 3 secciones (Inicio, Historial, Ajustes), 6 zonas con rutinas,
temporizadores de ejercicios, racha, calendario, logros, recordatorio diario y widget.

## Generar el APK con GitHub
1. Sube TODO el contenido de esta carpeta a tu repositorio (reemplaza los archivos existentes).
2. Pestaña "Actions": espera a que termine "Build APK".
3. Descarga el artefacto TendonDiario-apk y descomprímelo: dentro está app-debug.apk.

## Editar ejercicios
app/src/main/java/com/tendondiario/app/Routines.kt
(workSec = 0 significa ejercicio por repeticiones, sin temporizador)
