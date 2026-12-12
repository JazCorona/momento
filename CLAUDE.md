# Momento: notas para agentes

- Kotlin + Jetpack Compose, sin Hilt (inyección manual en `MomentoApp`). No añadir dependencias sin justificarlo en DECISIONS.md.
- Todo lo que borra o mueve fotos pasa por `MomentRepository` y su `Mutex`. No tocar archivos de `filesDir/moments` desde otro lado.
- Expiración: la UI filtra por `expiresAt > now` (expiración lógica); `cleanup()` hace el borrado físico. Nunca prometer exactitud de borrado.
- Capturas se escriben como `.tmp` y solo se registran al terminar; `cleanup()` recoge `.tmp` viejos y huérfanos.
- Textos de UI en español. Cero "AI slop": nada de degradados decorativos, tarjetas dentro de tarjetas ni animaciones que retrasen la captura.
- No hay Android SDK en el contenedor de Claude: el APK se compila en GitHub Actions.
