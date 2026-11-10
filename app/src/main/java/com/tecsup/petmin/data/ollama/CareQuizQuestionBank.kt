package com.tecsup.petmin.data.ollama

import java.text.Normalizer
import kotlin.random.Random

/** Banco revisado de preguntas de cuidado. La selección local no depende de que Ollama genere JSON. */
object CareQuizQuestionBank {
    val questions: List<OllamaQuizQuestion> = listOf(
        q("Agua", "¿Qué debe tener siempre tu mascota para beber?", listOf("Agua fresca y limpia", "Jugo", "Leche con chocolate"), 0, "El agua fresca y limpia debe estar disponible para perros y gatos."),
        q("Agua", "Si el recipiente de agua está sucio, ¿qué puedes hacer?", listOf("Taparlo", "Pedir ayuda para lavarlo y poner agua limpia", "Añadir tierra"), 1, "Un recipiente limpio ayuda a que el agua se mantenga en buenas condiciones."),
        q("Agua", "¿Dónde conviene colocar el agua de una mascota?", listOf("En un lugar difícil de alcanzar", "Junto a productos de limpieza", "En un sitio limpio y accesible"), 2, "El recipiente debe estar en un lugar limpio y fácil de alcanzar."),
        q("Agua", "Notas que queda poca agua en el recipiente. ¿Qué haces?", listOf("Avisas a un adulto para que lo rellene", "Lo escondes", "Esperas varios días"), 0, "Pide ayuda a una persona adulta para que siempre tenga agua disponible."),
        q("Agua", "¿Qué recipiente es mejor para el agua de tu mascota?", listOf("Uno con restos de jabón", "Uno limpio y estable", "Una caja de cartón"), 1, "Usa un recipiente limpio y apropiado para tu mascota."),
        q("Alimentación", "¿Quién puede ayudar a elegir la porción adecuada de comida?", listOf("Un amigo que no conoce a la mascota", "Una persona adulta siguiendo la guía veterinaria", "La mascota por sí sola"), 1, "La porción depende de cada mascota; un adulto puede consultar la guía del alimento y al veterinario."),
        q("Alimentación", "Antes de darle un premio a tu mascota, ¿qué conviene hacer?", listOf("Darle cualquier alimento", "Preguntar a una persona adulta si es seguro", "Darle muchos premios"), 1, "Algunos alimentos pueden ser peligrosos; pregunta antes a un adulto."),
        q("Alimentación", "¿Qué ayuda a mantener una rutina de comida?", listOf("Cambiarla cada día sin preguntar", "Dejar comida en cualquier lugar", "Seguir el horario acordado con un adulto"), 2, "Una persona adulta organiza la rutina adecuada para la mascota."),
        q("Alimentación", "Si se quiere cambiar el alimento de tu mascota, ¿qué haces?", listOf("Lo conversas con un adulto", "Mezclas cualquier comida", "Dejas de darle agua"), 0, "Los cambios de alimento deben revisarse con una persona adulta y, si hace falta, con un veterinario."),
        q("Alimentación", "¿Es seguro darle chocolate a perros o gatos?", listOf("Sí, todos los días", "No, puede hacerles daño", "Solo si tienen sed"), 1, "El chocolate puede ser tóxico para perros y gatos. Avísale a un adulto si lo comen."),
        q("Alimentación", "¿Qué haces si tu mascota come algo que no conoces?", listOf("Le das más para probar", "No dices nada", "Avisas pronto a una persona adulta"), 2, "Un adulto puede revisar qué comió y consultar al veterinario si es necesario."),
        q("Alimentación", "¿Qué es mejor hacer con los restos de comida de la mesa?", listOf("Preguntar antes de compartirlos", "Dárselos todos", "Mezclarlos con sus medicinas"), 0, "No todos los alimentos humanos son seguros para las mascotas."),
        q("Alimentación", "¿Qué haces si tu mascota no quiere comer su alimento?", listOf("La obligas", "Se lo cuentas a un adulto", "Le das medicamentos"), 1, "Una persona adulta puede observarla y pedir orientación veterinaria si hace falta."),
        q("Alimentación", "¿Cuál es una buena forma de guardar el alimento?", listOf("En el suelo junto a químicos", "Abierto al aire libre", "En su envase cerrado y lejos de químicos"), 2, "Mantén el alimento cerrado y separado de productos de limpieza."),
        q("Alimentación", "¿Qué haces si encuentras una uva o pasa cerca de tu perro?", listOf("La apartas y avisas a un adulto", "Se la das como premio", "La escondes en su plato"), 0, "Las uvas y pasas pueden ser peligrosas para los perros."),
        q("Salud", "Si tu mascota parece sentirse mal, ¿qué debes hacer?", listOf("Esperar sin contárselo a nadie", "Avisar a una persona adulta", "Darle una medicina tuya"), 1, "Un adulto puede buscar ayuda veterinaria. No le des medicinas por tu cuenta."),
        q("Salud", "¿Quién debe decidir si una mascota necesita medicina?", listOf("Un niño sin consultar", "Cualquier persona que la visite", "Un veterinario con su responsable adulto"), 2, "Las medicinas y las dosis deben indicarlas profesionales veterinarios."),
        q("Salud", "¿Para qué sirven las visitas de revisión veterinaria?", listOf("Para cuidar la salud de la mascota", "Para enseñarle trucos", "Para cambiar su nombre"), 0, "El veterinario puede revisar su salud y orientar a su familia."),
        q("Salud", "¿Qué haces si tu mascota tiene una herida?", listOf("La cubres con cualquier producto", "Avisas enseguida a un adulto", "La ignoras"), 1, "Un adulto debe revisar la situación y contactar a un veterinario cuando corresponda."),
        q("Salud", "¿Qué haces si una mascota tiene dificultad para respirar?", listOf("Le das comida", "Esperas hasta mañana", "Avisas a un adulto para buscar ayuda veterinaria urgente"), 2, "La dificultad para respirar requiere ayuda adulta y veterinaria inmediata."),
        q("Salud", "¿Qué ayuda a prevenir algunos problemas de salud?", listOf("Seguir los cuidados que recomienda el veterinario", "Compartir medicinas", "Evitar siempre las revisiones"), 0, "El veterinario orienta sobre los cuidados preventivos adecuados."),
        q("Salud", "Ves que tu mascota se rasca mucho. ¿Qué haces?", listOf("Le pones un producto cualquiera", "Se lo cuentas a un adulto", "La bañas con detergente"), 1, "Un adulto puede observarla y consultar al veterinario antes de usar productos."),
        q("Salud", "¿Qué haces si tu mascota está muy acalorada y débil?", listOf("La dejas al sol", "La obligas a correr", "Avisas rápidamente a un adulto"), 2, "El calor y la debilidad pueden ser urgentes; un adulto debe buscar orientación veterinaria."),
        q("Higiene", "¿Qué haces antes de volver a usar un plato sucio?", listOf("Pides ayuda para lavarlo", "Lo llenas encima", "Lo cubres con papel"), 0, "Los recipientes de comida deben mantenerse limpios."),
        q("Higiene", "Después de ayudar a limpiar el espacio de tu mascota, ¿qué haces?", listOf("Te tocas la cara", "Te lavas las manos", "Compartes el paño"), 1, "Lavarse las manos después de limpiar es un buen hábito de higiene."),
        q("Higiene", "¿Quién debe ayudarte a limpiar la caja de arena de un gato?", listOf("Un gato desconocido", "Nadie", "Una persona adulta"), 2, "Pide a una persona adulta que supervise la limpieza de la caja de arena."),
        q("Higiene", "Si ves desechos de tu perro durante un paseo, ¿qué haces?", listOf("Avisas a un adulto para recogerlos", "Los pateas", "Los dejas en el camino"), 0, "Una persona adulta puede recogerlos y lavarse las manos después."),
        q("Higiene", "¿Cómo cepillas a tu mascota?", listOf("Tirando fuerte del pelo", "Con suavidad y ayuda si la necesita", "Usando un cepillo roto"), 1, "El cepillado debe ser suave y con un cepillo apropiado."),
        q("Higiene", "¿Qué producto se debe usar para bañar a una mascota?", listOf("Limpiador de pisos", "Jabón para platos", "Uno adecuado para mascotas y elegido por un adulto"), 2, "Los productos de limpieza de casa pueden irritar o hacer daño a una mascota."),
        q("Higiene", "¿Quién debe ayudar a cortar las uñas de una mascota?", listOf("Una persona adulta que sepa hacerlo", "Un niño con tijeras de papel", "Un compañero de clase"), 0, "Pide ayuda adulta; cortar las uñas requiere cuidado."),
        q("Higiene", "¿Qué haces si encuentras un producto de limpieza abierto cerca de tu mascota?", listOf("Lo dejas ahí", "Avisas a un adulto y alejas a la mascota", "Lo pones en su recipiente"), 1, "Los productos de limpieza deben mantenerse fuera del alcance de las mascotas."),
        q("Juego seguro", "¿Qué juguete es más apropiado para una mascota?", listOf("Uno con piezas pequeñas sueltas", "Una bolsa de plástico", "Un juguete adecuado a su tamaño, elegido por un adulto"), 2, "Un adulto puede elegir juguetes resistentes y apropiados para evitar riesgos."),
        q("Juego seguro", "¿Cómo juegas con tu mascota?", listOf("Con suavidad y sin asustarla", "Tirándole de la cola", "Gritándole en la cara"), 0, "El juego amable ayuda a que ambos estén seguros y tranquilos."),
        q("Juego seguro", "Tu mascota está comiendo. ¿Qué haces?", listOf("Le quitas el plato", "La dejas comer tranquila", "La abrazas fuerte"), 1, "Es mejor no molestar a una mascota mientras come."),
        q("Juego seguro", "¿Qué haces si tu mascota se esconde y no quiere jugar?", listOf("La sacas a la fuerza", "La persigues", "Le das espacio y avisas a un adulto"), 2, "Respetar su espacio y pedir ayuda es una forma amable de cuidarla."),
        q("Juego seguro", "¿Qué haces antes de acariciar a un perro que no conoces?", listOf("Preguntas a su responsable y a un adulto", "Lo abrazas de inmediato", "Le quitas su juguete"), 0, "Pregunta primero y respeta la respuesta del responsable del animal."),
        q("Juego seguro", "¿Cómo pasea un perro de forma más segura?", listOf("Solo por la calle", "Con una persona adulta que lo lleva con correa", "Persiguiendo bicicletas"), 1, "Los paseos deben ser supervisados por una persona adulta."),
        q("Juego seguro", "¿Qué haces si un perro desconocido se acerca y no hay adulto contigo?", listOf("Lo persigues", "Lo abrazas", "Mantienes distancia y buscas a un adulto"), 2, "Mantén la calma, no te acerques y busca a una persona adulta."),
        q("Juego seguro", "¿Qué necesita un gato para jugar con un cordón?", listOf("Supervisión de una persona adulta", "Jugar solo con cordones largos", "Dejarlo en el suelo todo el día"), 0, "Los cordones pueden enredarse o tragarse; el juego debe supervisarse."),
        q("Juego seguro", "¿Qué puede ayudar a un gato a rascar en un lugar apropiado?", listOf("Las cortinas", "Un rascador", "Los cables"), 1, "Un rascador ofrece un lugar adecuado para que el gato rasque."),
        q("Juego seguro", "¿Dónde debe ir una mascota durante un viaje en auto?", listOf("En el regazo del conductor", "Suelta por el vehículo", "En un transportador o sistema seguro indicado por un adulto"), 2, "Una persona adulta debe asegurar a la mascota durante el viaje."),
        q("Bienestar", "¿Qué haces cuando tu mascota está durmiendo?", listOf("La dejas descansar tranquila", "La despiertas cada minuto", "Le gritas"), 0, "El descanso tranquilo es importante para las mascotas."),
        q("Bienestar", "¿Cómo notas si tu mascota quiere alejarse?", listOf("Nunca puede alejarse", "Se aparta o intenta esconderse", "Pide más comida"), 1, "Si se aparta, dale espacio y cuéntaselo a un adulto."),
        q("Bienestar", "¿Qué haces si tu mascota se asusta con un ruido?", listOf("Haces más ruido", "La persigues", "Le das un lugar tranquilo y avisas a un adulto"), 2, "Un sitio tranquilo y el apoyo adulto pueden ayudarla a sentirse segura."),
        q("Bienestar", "¿Cómo puedes mostrar cariño a una mascota?", listOf("Respetando su espacio y tratándola con suavidad", "Molestándola mientras duerme", "Quitándole sus cosas"), 0, "El cariño también significa respetar lo que la hace sentir segura."),
        q("Bienestar", "¿Qué puede hacer una familia para que su mascota se sienta acompañada?", listOf("Dejarla sola siempre", "Compartir tiempo de forma tranquila", "Asustarla para jugar"), 1, "Compartir momentos tranquilos puede ayudar al bienestar de la mascota."),
        q("Bienestar", "Si tu mascota no quiere que la carguen, ¿qué haces?", listOf("La sujetas más fuerte", "La levantas de sorpresa", "Respetas su espacio y pides ayuda"), 2, "No todas las mascotas disfrutan que las carguen; respeta sus señales."),
        q("Bienestar", "¿Qué lugar es bueno para que descanse?", listOf("Un rincón limpio y tranquilo", "Junto a productos tóxicos", "En medio de una escalera"), 0, "Un espacio limpio y tranquilo ayuda a que descanse con comodidad."),
        q("Pedir ayuda", "¿A quién avisas si tu mascota se lastima?", listOf("A nadie", "A una persona adulta responsable", "A una mascota vecina"), 1, "Un adulto responsable puede ayudar y contactar al veterinario."),
        q("Pedir ayuda", "¿Qué haces si no sabes si una planta es segura para tu gato?", listOf("Dejas que la muerda", "La pruebas tú", "Preguntas a un adulto y mantienes al gato lejos"), 2, "Algunas plantas pueden ser peligrosas; consulta con un adulto."),
    )

    fun chooseFive(history: QuizQuestionHistory, random: Random = Random.Default): List<OllamaQuizQuestion> {
        val recentPrompts = history.load().takeLast(questions.size).map(::normalize).toSet()
        val notRecentlyUsed = questions.filter { normalize(it.prompt) !in recentPrompts }
        val selected = if (notRecentlyUsed.size >= QUIZ_SIZE) {
            notRecentlyUsed.shuffled(random).take(QUIZ_SIZE)
        } else {
            val used = notRecentlyUsed.toSet()
            (notRecentlyUsed + questions.filterNot { it in used }.shuffled(random).take(QUIZ_SIZE - notRecentlyUsed.size))
                .shuffled(random)
        }
        history.save(selected.map(OllamaQuizQuestion::prompt))
        return selected
    }

    private fun normalize(value: String): String = Normalizer.normalize(value.lowercase(), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
        .trim()

    private fun q(topic: String, prompt: String, options: List<String>, correctAnswer: Int, explanation: String) =
        OllamaQuizQuestion(topic, prompt, options, correctAnswer, explanation)

    private const val QUIZ_SIZE = 5
}
