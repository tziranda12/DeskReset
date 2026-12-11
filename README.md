<div align="center">

<p>
  <img src="https://www.sites.upiicsa.ipn.mx/plataformas/ipn.png" alt="Logo del Instituto Politécnico Nacional" height="64" />
  &nbsp;&nbsp;&nbsp;&nbsp;
  <img src="https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTycce_VRm7-xfcPu9AbQ7HEDzUBL7iWfdKv7tDri1SGCg4W0r4255AOjM&s=10" alt="Logo de UPIICSA" height="64" />
</p>

# DeskReset
**Pausas activas inteligentes y bienestar digital frente al escritorio**

[![Kotlin](https://img.shields.io/badge/Kotlin-100%25-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-UI-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Android](https://img.shields.io/badge/Android-SDK-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com/)
[![Release](https://img.shields.io/badge/Release-v1.0.0-2E7D32?style=for-the-badge&logo=github)](https://github.com/tziranda12/DeskReset/releases/tag/v1.0.0)

*Proyecto Final — Unidad de Aprendizaje: Programación Móvil*  
**Instituto Politécnico Nacional (IPN) · UPIICSA**

</div>

---

## Sobre el Proyecto

**DeskReset** (`com.tziranda.deskreset`) es una aplicación móvil nativa para Android enfocada en el bienestar digital y la prevención del sedentarismo prolongado frente al escritorio. Combina temporizadores persistentes, validación física mediante sensores del dispositivo y reconocimiento visual con cámara para verificar que la pausa activa se realice de forma efectiva.

### Características Principales
- **Temporizador Persistente:** Ejecución continua en segundo plano mediante servicio en primer plano (`TimerService`).
- **Validación por Sensores:** Seguimiento de pasos y variación de elevación en tiempo real (`MovementRules`).
- **Verificación con Cámara y ML Kit:** Análisis de entorno y captura con cámara, además de foto de perfil almacenada exclusivamente en el almacenamiento interno del dispositivo.
- **Resiliencia Offline-First:** Persistencia local mediante Jetpack DataStore Preferences sin requerir conexión continua a internet.

---

## Descarga y Enlaces del Proyecto

| Recurso | Enlace | Descripción |
| :--- | :--- | :--- |
| **Release v1.0.0** | [Ver versión v1.0.0](https://github.com/tziranda12/DeskReset/releases/tag/v1.0.0) | Paquete firmado para Android (`app-release.apk`) |
| **Repositorio de Código** | [Explorar código fuente](https://github.com/tziranda12/DeskReset/tree/main/DeskReset) | Proyecto completo en Android Studio (`Kotlin` y `Compose`) |
| **Aviso de Privacidad** | [Consultar política](https://tziranda12.github.io/DeskReset/privacidad.html) | Tratamiento local de sensores, cámara y foto de perfil |

---

## Información Académica

| Campo | Detalle |
| :--- | :--- |
| **Institución** | Instituto Politécnico Nacional (IPN) – UPIICSA |
| **Unidad de Aprendizaje** | Programación Móvil |
| **Secuencia** | `5CM50` |
| **Profesor** | Angel Aguilar Garcia |

### Integrantes del Equipo
- Garcia Hernandez Rodrigo
- Gonzalez Paredes David
- Herrera Quiroz Aolani Tziranda
- Mitre Davila Ingrid Polette

---

## Stack Tecnológico

- **Lenguaje:** Kotlin
- **Interfaz de Usuario:** Jetpack Compose y Material Design
- **Cámara y Visión:** CameraX y Google ML Kit
- **Persistencia:** Jetpack DataStore Preferences
- **Arquitectura y Pruebas:** Diseño modular con reglas de dominio (`MovementRules`) y pruebas unitarias en JUnit
