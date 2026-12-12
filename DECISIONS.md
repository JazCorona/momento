# Decisiones

| Fecha | Decisión | Por qué |
|---|---|---|
| 2026-12-12 | MVP camera-first, sin IA, sin cuentas, sin nube, sin monetización | Validar primero si Jaz la usa en lugar de la cámara nativa. |
| 2026-12-12 | Sin Hilt, inyección manual | Pocas dependencias; Hilt no se justifica todavía. |
| 2026-12-12 | Compartir y Conservar entran al MVP | El caso del pizarrón se comparte por WhatsApp. |
| 2026-12-12 | Triage de fotos de la galería: no se construye aún | Requiere permiso amplio de fotos sujeto a revisión de Google Play; primero se valida a mano 7 días. |
| 2026-12-12 | Métrica principal: fotos temporales tomadas con Momento / fotos que Jaz habría querido borrar (meta ≥ 60 %) | Acordado con ChatGPT. Apertura → visor: mediana ≤ 1 s, p95 ≤ 2 s. |
| 2026-12-12 | Dispositivo de referencia: Samsung S23 Ultra | Es el teléfono de Jaz. |
| 2026-12-12 | "Guardar en galería" crea una copia permanente y la temporal sigue en Momento | Decisión de ChatGPT (líder de producto). |
| 2026-12-12 | Extender suma tiempo al vencimiento actual | Decisión de ChatGPT. |
| 2026-12-12 | Compartir no toma el lock del repositorio: si la foto vence mientras otra app lee el URI, esa lectura puede fallar | Aceptado provisionalmente para el MVP. |
| 2026-12-12 | La métrica de arranque usa STREAMING de PreviewView como aproximación | En modo PERFORMANCE puede adelantarse a la primera imagen visible; se valida aparte. |
| 2026-12-12 | Inter pendiente | Los paquetes accesibles desde el entorno solo traen woff2; se integra con los TTF del paquete de recursos de ChatGPT. |
| 2026-12-12 | Paleta verde pino + lima; se descarta el azul | Decisión de ChatGPT con Jaz. `TextMuted` provisional hasta recibir el valor "muted". |
| 2026-12-12 | Detalle: ícono sobre etiqueta corta (Compartir · Guardar · Extender · Eliminar) | Las etiquetas largas se partían en el S23 Ultra; aprobado por ChatGPT. |
| 2026-12-12 | Íconos de acción estilo Lucide como vectores locales | Sin dependencia de una librería de íconos. |
| 2026-12-12 | Widget con RemoteViews (sin Glance) | Tres botones fijos no justifican una dependencia nueva. |
| 2026-12-12 | v0.2.0: nueva dirección visual aprobada por Jaz (Cámara/Fotos de iPhone + Halide): carbón, porcelana, acento arena solo para el tiempo, coral para destructivo, tipografía del sistema, componentes propios en lugar de Material | Jaz: "se sigue viendo Android". La paleta verde queda descartada. |
| 2026-12-12 | v0.1.3 se conserva como referencia en la rama `ref/v0.1.3` | Pedido de ChatGPT para comparar ambas experiencias. (No se pueden empujar etiquetas desde el entorno de Claude.) |
| 2026-12-12 | Exportar la bitácora: mantener presionado el título "Momentos" | Saca el botón de depuración de la interfaz visible. |
