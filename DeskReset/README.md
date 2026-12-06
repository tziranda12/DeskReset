# DeskReset – Monitor de Pausa Activa Real

Kotlin · Jetpack Compose · MVVM · Foreground Service · SensorManager (acelerómetro + barómetro) · CameraX · ML Kit

## Abrir en Android Studio
1. Descomprime y usa **File ▸ Open** sobre la carpeta `DeskReset` (Android Studio Ladybug o más nuevo).
2. Deja que haga **Gradle Sync** (descarga Gradle 8.11.1 y dependencias; si pide actualizar AGP, acepta el Upgrade Assistant).
3. Conecta un celular REAL (los sensores y la cámara no se prueban bien en emulador) y pulsa Run.
4. Para la demo activa **Ajustes ▸ Modo demo** (10 s de enfoque).

## Flujo
Iniciar sesión → cuenta regresiva (Foreground Service) → suena la alarma →
Fase 1: caminar N pasos + cambio de elevación (barómetro) → Fase 2: cámara detecta QR u objeto → alarma se apaga → nuevo ciclo.

## Arquitectura (MVVM)
- `domain/` DeskResetEngine (StateFlow con el estado de la sesión)
- `data/` SettingsRepository (DataStore)
- `sensors/` MovementTracker · `vision/` TargetAnalyzer · `service/` TimerService + AlarmController
- `ui/` MainViewModel, CameraViewModel y pantallas Compose

## Notas
- Lleva el celular en el bolsillo al levantarte: si lo dejas en el escritorio no cuenta pasos.
- Sin barómetro el equipo solo valida pasos (se avisa en pantalla).
- Etiquetas de objetos: usa "Probar cámara" en Ajustes para ver las que ML Kit devuelve (p. ej. Cup) y elegirla.
