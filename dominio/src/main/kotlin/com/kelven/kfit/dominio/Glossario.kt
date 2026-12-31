package com.kelven.kfit.dominio

// Português da academia -> inglês do Free Exercise DB.

val MUSCULOS = mapOf(
    "abdominals" to "abdômen", "abductors" to "abdutores", "adductors" to "adutores", "biceps" to "bíceps",
    "calves" to "panturrilha", "chest" to "peito", "forearms" to "antebraço", "glutes" to "glúteo",
    "hamstrings" to "posterior da coxa", "lats" to "costas (dorsal)", "lower back" to "lombar", "middle back" to "costas (meio)",
    "neck" to "pescoço", "quadriceps" to "quadríceps", "shoulders" to "ombro", "traps" to "trapézio",
    "triceps" to "tríceps",
)

val EQUIPAMENTOS = mapOf(
    "body only" to "peso do corpo", "machine" to "aparelho", "other" to "outro", "foam roll" to "rolo",
    "kettlebells" to "kettlebell", "dumbbell" to "halteres", "cable" to "cabo / polia", "barbell" to "barra",
    "bands" to "elástico", "medicine ball" to "medicine ball", "exercise ball" to "bola", "e-z curl bar" to "barra W",
)

/** Sem acento e em minúsculas. Frases maiores ganham das menores. */
internal val TERMOS = mapOf(
    "crucifixo inverso" to "reverse fly", "fly inverso" to "reverse fly", "voador inverso" to "reverse fly",
    "crucifixo no voador" to "butterfly", "elevacao lateral" to "lateral raise", "elevacao frontal" to "front raise",
    "elevacao pelvica" to "hip thrust", "levantamento terra" to "deadlift", "pulley frente" to "lat pulldown",
    "puxada frente" to "lat pulldown", "puxada alta" to "lat pulldown", "triceps pulley" to "triceps pushdown",
    "triceps corda" to "triceps pushdown rope", "triceps testa" to "triceps lying extension", "triceps frances" to "triceps extension",
    "cadeira extensora" to "leg extension", "banco extensor" to "leg extension", "mesa flexora" to "lying leg curl",
    "cadeira flexora" to "seated leg curl", "banco flexor" to "leg curl", "cadeira abdutora" to "abductor",
    "cadeira adutora" to "adductor", "prancha lateral" to "side bridge", "rosca scott" to "preacher curl",
    "rosca martelo" to "hammer curl", "rosca direta" to "barbell curl", "rosca concentrada" to "concentration curl",
    "rosca inversa" to "reverse curl", "remada alta" to "upright row", "remada baixa" to "seated cable row",
    "remada curvada" to "bent over row", "remada cavalinho" to "t-bar row", "barra fixa" to "pullup",
    "barra guiada" to "smith", "barra w" to "e-z", "peck deck" to "butterfly",
    "em pe" to "standing", "leg press" to "leg press", "supino reto" to "bench press",
    "agachamento hack" to "hack squat", "peso do corpo" to "corpo", "flexao de braco" to "pushup",
    "supino" to "bench press", "agachamento" to "squat", "remada" to "row",
    "puxada" to "pulldown", "pulley" to "cabo", "extensora" to "leg extension",
    "extensor" to "leg extension", "flexora" to "leg curl", "flexor" to "leg curl",
    "abdutora" to "abductor", "adutora" to "adductor", "crucifixo" to "fly",
    "voador" to "butterfly", "desenvolvimento" to "shoulder press", "rosca" to "curl",
    "prancha" to "plank", "terra" to "deadlift", "afundo" to "lunge",
    "avanco" to "lunge", "passada" to "lunge", "mergulho" to "dip",
    "paralela" to "dip", "flexao" to "pushup", "halter" to "dumbbell",
    "smith" to "smith", "maquina" to "aparelho", "polia" to "cabo",
    "sentado" to "seated", "sentada" to "seated", "deitado" to "lying",
    "inclinado" to "incline", "declinado" to "decline", "inverso" to "reverse",
    "invertido" to "reverse", "coice" to "kickback", "encolhimento" to "shrug",
    "bicicleta" to "bicycl", "bike" to "bicycl", "esteira" to "treadmill",
    "ponte" to "bridge", "corda" to "rope", "alongamento" to "stretch",
    "abdominal" to "abdomen", "perna" to "leg", "unilateral" to "one arm",
    "frontal" to "front", "bulgaro" to "split squat",
)
