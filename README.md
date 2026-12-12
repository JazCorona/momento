# Momento

Cámara de fotos temporales para Android. Tomas la foto, eliges cuánto la necesitas (1 h, 24 h, 7 días) y se borra sola del teléfono.

Equipo: Jaz (dirección y decisión final), ChatGPT (producto, diseño, revisión) y Claude (desarrollo y revisión crítica).

## Sprint 1 (MVP de validación)

- Abre directo en la cámara (CameraX), 24 h por defecto.
- Tile en ajustes rápidos para abrir la cámara desde cualquier lado.
- Galería de fotos temporales con tiempo restante.
- Detalle: zoom, compartir, conservar (pasa a la galería en Pictures/Momento), extender, eliminar.
- Expiración lógica (lo vencido deja de verse aunque no se haya borrado) + borrado físico al abrir y cada 15 min con WorkManager.
- Fotos en almacenamiento privado, excluidas de respaldos.
- Bitácora local de eventos para la prueba de 7 días ("Exportar datos" en la galería).

## Compilar

Cada push a `main` compila el APK en GitHub Actions (artefacto `momento-debug-apk`).
Local: `./gradlew assembleDebug` (requiere Android SDK, JDK 17).

El build de depuración se instala como `com.jazcorona.momento.dev` y usa una llave de depuración fija (`keystore/debug.keystore`) para poder actualizar sin desinstalar. No es una llave de publicación.
