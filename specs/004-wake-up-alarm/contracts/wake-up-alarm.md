# Contract: `WakeUpAlarm` + `WakeUpStage`

**Layer**: `domain/wakeup/`

Ver `data-model.md` para definiciones exactas.

## Reglas de oro

1. **UN solo despertador**: `WakeUpAlarmId(1L)` siempre. El `WakeUpAlarmRepository` rechaza intentos de crear otro.
2. **El despertador NO es un Routine**: no tiene pasos, no entra en `ExecutionRepository`. Es categoría aparte.
3. **El dismiss SOLO reusa variantes existentes** de `DismissMethod`: ButtonTap (etapa 1) y QrScan (etapa 2). NO hay variante "WakeUpStageTwo" en el sealed — Principio IV.
4. **El gap es fijo en 15 min** (esta versión). Validado por Hilditch 2017. Configurable en feature posterior si feedback real lo pide.
5. **Cancelar/desactivar el despertador cancela AMBAS alarmas** en AlarmManager atómicamente.
