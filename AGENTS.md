# Instrucciones para el desarrollo de PetMin

1. PetMin es una aplicación Android educativa, desarrollada con Kotlin, Jetpack Compose y Material 3, que promueve el cuidado responsable de perros y gatos reales.
2. Conserva el código existente de Room, MVVM, repositorios, ViewModels y navegación.
3. No recrees el proyecto ni modifiques componentes funcionales sin una necesidad concreta.
4. Trabaja por etapas: primero verifica y mantén Room/MVVM; después integra Ollama; finalmente integra ESP32. Respeta el alcance de la etapa solicitada.
5. Después de modificar código, ejecuta las pruebas correspondientes y corrige los errores detectados.
6. No inventes nombres de mascotas, horarios, cantidades, mediciones ni estados del dispensador.
7. No afirmes que el dispensador está conectado ni que dispensó alimento sin confirmación real del dispositivo.
8. La IA educativa nunca debe controlar directamente el dispensador.
9. Mantén una interfaz moderna, adaptada a móviles, en español, con Material 3 y la paleta celeste/cian del proyecto.
10. Antes de realizar cambios importantes, revisa los archivos y la implementación existentes.
11. Al terminar cada tarea, informa qué archivos modificaste, qué pruebas ejecutaste y qué errores quedan pendientes.
12. No avances a una nueva etapa hasta que la etapa actual haya sido verificada.

## Rúbrica oficial de evaluación

- Mantén un historial de más de 20 commits descriptivos a lo largo del desarrollo, solo cuando representen cambios reales y revisables. No inventes commits ni dividas cambios artificialmente para alcanzar la cantidad.
- Mantén `.gitignore` actualizado para excluir salidas de compilación, cachés, configuraciones locales, credenciales y otros archivos generados. Revisa los archivos staged antes de cada commit y nunca incluyas secretos.
- Conserva MVVM: las vistas observan `StateFlow` o `LiveData`; los ViewModels gestionan estado y lógica de presentación usando coroutines y `viewModelScope`; los repositorios median el acceso a datos y servicios.
- La IA debe formar parte del flujo educativo principal, usar respuestas reales del servicio y mostrar estados de carga y errores. No sustituyas fallos del servicio por respuestas simuladas.
- Accede a Room y servicios externos de forma asíncrona, con Repository Pattern, manejo de errores y protección de credenciales fuera del código fuente.
- Mantén Material 3 personalizado, componentes adecuados y estados de carga, vacío y error. Verifica los flujos principales y casos extremos para evitar cierres inesperados.
- Completa un README claro y un video narrado de 3 a 5 minutos que muestre el funcionamiento real de la IA como parte de la entrega final.
