package com.example.data

import android.content.Context
import com.example.model.ClubTimetableEntry
import com.example.model.EntBankQuestion
import com.example.model.EntBankSection
import com.example.model.EntBankVariant
import com.example.model.EntGeneralTrack
import com.example.model.EntProfilePair
import com.example.model.LocalizedText
import com.example.model.OlympiadTrack
import com.example.model.PisaOjsbTask
import com.example.model.PrepQuizQuestion
import com.example.model.PrepSubject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ClubsDataRepository {

  @Volatile private var cachedEntBank: List<EntBankSection>? = null

  val entProfilePairs: List<EntProfilePair> =
    listOf(
      EntProfilePair(
        id = "math_physics",
        firstSubjectId = "math",
        secondSubjectId = "physics",
        title = LocalizedText("Математика + Физика", "Математика + Физика"),
      ),
      EntProfilePair(
        id = "math_informatics",
        firstSubjectId = "math",
        secondSubjectId = "informatics",
        title = LocalizedText("Математика + Информатика", "Математика + Информатика"),
      ),
      EntProfilePair(
        id = "math_geography",
        firstSubjectId = "math",
        secondSubjectId = "geography",
        title = LocalizedText("Математика + География", "Математика + География"),
      ),
      EntProfilePair(
        id = "physics_chemistry",
        firstSubjectId = "physics",
        secondSubjectId = "chemistry",
        title = LocalizedText("Физика + Химия", "Физика + Химия"),
      ),
      EntProfilePair(
        id = "chemistry_biology",
        firstSubjectId = "chemistry",
        secondSubjectId = "biology",
        title = LocalizedText("Химия + Биология", "Химия + Биология"),
      ),
      EntProfilePair(
        id = "biology_geography",
        firstSubjectId = "biology",
        secondSubjectId = "geography",
        title = LocalizedText("Биология + География", "Биология + География"),
      ),
      EntProfilePair(
        id = "geography_english",
        firstSubjectId = "geography",
        secondSubjectId = "english",
        title = LocalizedText("География + Ағылшын тілі", "География + Английский язык"),
      ),
      EntProfilePair(
        id = "geography_world_history",
        firstSubjectId = "geography",
        secondSubjectId = "world_history",
        title = LocalizedText("География + Дүниежүзі тарихы", "География + Всемирная история"),
      ),
      EntProfilePair(
        id = "world_history_english",
        firstSubjectId = "world_history",
        secondSubjectId = "english",
        title = LocalizedText("Дүниежүзі тарихы + Ағылшын тілі", "Всемирная история + Английский язык"),
      ),
      EntProfilePair(
        id = "world_history_law",
        firstSubjectId = "world_history",
        secondSubjectId = "law",
        title = LocalizedText("Дүниежүзі тарихы + Адам. Қоғам. Құқық", "Всемирная история + Человек. Общество. Право"),
      ),
      EntProfilePair(
        id = "kazakh_lit_world_history",
        firstSubjectId = "kazakh_lit",
        secondSubjectId = "world_history",
        title = LocalizedText("Қазақ тілі мен әдебиеті + Дүниежүзі тарихы", "Казахский язык и литература + Всемирная история"),
      ),
      EntProfilePair(
        id = "kazakh_lit_english",
        firstSubjectId = "kazakh_lit",
        secondSubjectId = "english",
        title = LocalizedText("Қазақ тілі мен әдебиеті + Ағылшын тілі", "Казахский язык и литература + Английский язык"),
      ),
    )

  fun scoreQuestion(question: EntBankQuestion, selectedIndices: Set<Int>): Int {
    if (selectedIndices.isEmpty()) return 0
    val correctSet = question.correctIndices.ifEmpty { listOf(question.correctIndex) }.toSet()
    if (!question.isMultipleChoice || question.points <= 1) {
      return if (selectedIndices.size == 1 && selectedIndices.first() in correctSet) question.points else 0
    }
    if (selectedIndices == correctSet) return question.points
    val diffCount = (selectedIndices - correctSet).size + (correctSet - selectedIndices).size
    return if (diffCount == 1 && selectedIndices.any { it in correctSet }) 1 else 0
  }

  fun isQuestionExactMatch(question: EntBankQuestion, selectedIndices: Set<Int>): Boolean {
    if (selectedIndices.isEmpty()) return false
    val correctSet = question.correctIndices.ifEmpty { listOf(question.correctIndex) }.toSet()
    return selectedIndices == correctSet
  }

  fun buildGeneralEntVariant(
    sections: List<EntBankSection>,
    track: EntGeneralTrack,
    pair: EntProfilePair?,
    variantNumber: Int,
  ): EntBankVariant {
    val byId = sections.associateBy { it.id }

    fun sliceFromSection(sectionId: String, targetCount: Int): List<EntBankQuestion> {
      val sec = byId[sectionId] ?: return emptyList()
      val variant =
        sec.variants.firstOrNull { it.variantNumber == variantNumber }
          ?: sec.variants.firstOrNull()
          ?: return emptyList()
      val scopePrefix = "gen_${track.name.lowercase()}_${pair?.id ?: "creative"}_v$variantNumber"
      return variant.questions.take(targetCount).mapIndexed { idx, q ->
        q.copy(
          id = "${scopePrefix}_${sec.id}_${idx + 1}_${q.id}",
          subjectId = sec.id,
          subjectTitleKk = sec.title.kk,
          subjectTitleRu = sec.title.ru,
        )
      }
    }

    val combinedQuestions =
      when (track) {
        EntGeneralTrack.CREATIVE ->
          sliceFromSection("reading_lit", 10) + sliceFromSection("history_kz", 20)
        EntGeneralTrack.STANDARD -> {
          val resolvedPair = pair ?: entProfilePairs.first()
          sliceFromSection("reading_lit", 10) +
            sliceFromSection("math_lit", 10) +
            sliceFromSection("history_kz", 20) +
            sliceFromSection(resolvedPair.firstSubjectId, 40) +
            sliceFromSection(resolvedPair.secondSubjectId, 40)
        }
      }

    return EntBankVariant(variantNumber = variantNumber, questions = combinedQuestions)
  }

  suspend fun loadEntBank(context: Context): List<EntBankSection> {
    cachedEntBank?.let { return it }
    val loaded =
      withContext(Dispatchers.IO) {
        val raw =
          context.assets.open("ent_bank.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        parseEntBankJson(raw)
      }
    cachedEntBank = loaded
    return loaded
  }

  internal fun parseEntBankJson(rawJson: String): List<EntBankSection> {
    if (rawJson.isBlank()) return emptyList()
    val root = JsonMiniParser(rawJson).parseObject() ?: return emptyList()
    val rawSections = root["sections"] as? List<*> ?: return emptyList()
    return rawSections.mapNotNull { sAny ->
      val sObj = sAny as? Map<*, *> ?: return@mapNotNull null
      val id = sObj["id"] as? String ?: return@mapNotNull null
      val titleKk = sObj["titleKk"] as? String ?: ""
      val titleRu = sObj["titleRu"] as? String ?: titleKk
      val subtitleKk = sObj["subtitleKk"] as? String ?: ""
      val isGeneral = sObj["isGeneral"] as? Boolean ?: false
      val rawVars = sObj["variants"] as? List<*> ?: emptyList<Any?>()
      val variants =
        rawVars.mapNotNull { vAny ->
          val vObj = vAny as? Map<*, *> ?: return@mapNotNull null
          val num = (vObj["n"] as? Number)?.toInt() ?: return@mapNotNull null
          val rawQs = vObj["qs"] as? List<*> ?: emptyList<Any?>()
          val questions =
            rawQs.mapNotNull { qAny ->
              val qObj = qAny as? Map<*, *> ?: return@mapNotNull null
              val qId = qObj["id"] as? String ?: return@mapNotNull null
              val qText = qObj["q"] as? String ?: return@mapNotNull null
              val rawOpts = qObj["o"] as? List<*> ?: emptyList<Any?>()
              val options = rawOpts.mapNotNull { it as? String }
              val rawMultiAns =
                (qObj["as"] as? List<*>)
                  ?.mapNotNull { (it as? Number)?.toInt() }
                  ?.filter { it in options.indices }
                  ?.distinct()
                  ?.sorted()
              val primaryAns =
                (qObj["a"] as? Number)?.toInt()
                  ?: rawMultiAns?.firstOrNull()
                  ?: return@mapNotNull null
              val correctIndices =
                if (!rawMultiAns.isNullOrEmpty()) rawMultiAns else listOf(primaryAns)
              val isMulti = (qObj["m"] as? Boolean) ?: (correctIndices.size > 1)
              val points = (qObj["p"] as? Number)?.toInt() ?: if (isMulti) 2 else 1
              EntBankQuestion(
                id = qId,
                question = qText,
                options = options,
                correctIndex = primaryAns,
                correctIndices = correctIndices,
                isMultipleChoice = isMulti,
                points = points,
                subjectId = id,
                subjectTitleKk = titleKk,
                subjectTitleRu = titleRu,
              )
            }
          EntBankVariant(variantNumber = num, questions = questions)
        }
      EntBankSection(
        id = id,
        title = LocalizedText(titleKk, titleRu),
        subtitle = LocalizedText(subtitleKk, subtitleKk),
        isGeneral = isGeneral,
        variants = variants,
      )
    }
  }

  val entSubjects: List<PrepSubject> =
    listOf(
      PrepSubject(
        id = "math_lit",
        title = LocalizedText("Математикалық сауаттылық", "Математическая грамотность"),
        subtitle = LocalizedText("Логика, теңдеулер, диаграммалар", "Логика, уравнения, диаграммы"),
      ),
      PrepSubject(
        id = "history_kz",
        title = LocalizedText("Қазақстан тарихы", "История Казахстана"),
        subtitle = LocalizedText("Хронология, тарихи тұлғалар", "Хронология, исторические события"),
      ),
      PrepSubject(
        id = "reading_lit",
        title = LocalizedText("Оқу сауаттылығы", "Грамотность чтения"),
        subtitle = LocalizedText("Мәтінді талдау, негізгі ой", "Анализ текста, основная мысль"),
      ),
      PrepSubject(
        id = "it_physics",
        title = LocalizedText("Информатика және Физика", "Информатика и Физика"),
        subtitle = LocalizedText("Алгоритмдер, заңдар, есептер", "Алгоритмы, законы, задачи"),
      ),
    )

  val entQuestions: List<PrepQuizQuestion> =
    listOf(
      PrepQuizQuestion(
        id = "ent_ml_1",
        subjectId = "math_lit",
        question =
          LocalizedText(
            kk = "Сыныпта 24 оқушы бар. Олардың 75%-ы үйірмелерге қатысады. Үйірмеге қанша оқушы қатыспайды?",
            ru = "В классе 24 ученика. 75% из них посещают кружки. Сколько учеников не посещают кружки?",
          ),
        options =
          listOf(
            LocalizedText("4 оқушы", "4 ученика"),
            LocalizedText("6 оқушы", "6 учеников"),
            LocalizedText("8 оқушы", "8 учеников"),
            LocalizedText("18 оқушы", "18 учеников"),
          ),
        correctIndex = 1,
        explanation =
          LocalizedText(
            kk = "Қатыспайтындар: 100% − 75% = 25%. 24 × 0,25 = 6 оқушы.",
            ru = "Не посещают: 100% − 75% = 25%. 24 × 0,25 = 6 учеников.",
          ),
      ),
      PrepQuizQuestion(
        id = "ent_ml_2",
        subjectId = "math_lit",
        question =
          LocalizedText(
            kk = "Сандар тізбегінің заңдылығын тауып, келесі санды анықтаңыз: 3, 7, 15, 31, 63, ...",
            ru = "Найдите закономерность последовательности и определите следующее число: 3, 7, 15, 31, 63, ...",
          ),
        options =
          listOf(
            LocalizedText("95", "95"),
            LocalizedText("112", "112"),
            LocalizedText("127", "127"),
            LocalizedText("128", "128"),
          ),
        correctIndex = 2,
        explanation =
          LocalizedText(
            kk = "Әр келесі сан алдыңғысын 2-ге көбейтіп, 1-ді қосу арқылы шығады: 63 × 2 + 1 = 127.",
            ru = "Каждое следующее число равно предыдущему × 2 + 1: 63 × 2 + 1 = 127.",
          ),
      ),
      PrepQuizQuestion(
        id = "ent_ml_3",
        subjectId = "math_lit",
        question =
          LocalizedText(
            kk = "Велосипедші 18 км/сағ жылдамдықпен 2 сағат 20 минут жүрді. Ол қанша қашықтықты жүріп өтті?",
            ru = "Велосипедист ехал 2 часа 20 минут со скоростью 18 км/ч. Какое расстояние он преодолел?",
          ),
        options =
          listOf(
            LocalizedText("36 км", "36 км"),
            LocalizedText("40 км", "40 км"),
            LocalizedText("42 км", "42 км"),
            LocalizedText("45 км", "45 км"),
          ),
        correctIndex = 2,
        explanation =
          LocalizedText(
            kk = "2 сағат 20 минут = 2 + 1/3 = 7/3 сағ. S = 18 × (7/3) = 42 км.",
            ru = "2 часа 20 минут = 2 + 1/3 = 7/3 ч. S = 18 × (7/3) = 42 км.",
          ),
      ),
      PrepQuizQuestion(
        id = "ent_hk_1",
        subjectId = "history_kz",
        question =
          LocalizedText(
            kk = "Қазақ хандығы қай жылы және қай өңірде құрылды?",
            ru = "В каком году и в каком регионе было образовано Казахское ханство?",
          ),
        options =
          listOf(
            LocalizedText("1456 ж., Жетісу (Қозыбасы)", "1456 г., Жетысу (Козыбасы)"),
            LocalizedText("1465 ж., Батыс Жетісу (Шу – Талас)", "1465 г., Западное Жетысу (Чу – Талас)"),
            LocalizedText("1470 ж., Сырдария бойы", "1470 г., Присырдарье"),
            LocalizedText("1482 ж., Сарыарқа", "1482 г., Сарыарка"),
          ),
        correctIndex = 1,
        explanation =
          LocalizedText(
            kk = "М.Х. Дулатидің «Тарих-и Рашиди» еңбегі бойынша Қазақ хандығы 1465 ж. Шу мен Талас аңғарында құрылды.",
            ru = "Согласно «Тарих-и Рашиди» М.Х. Дулати, Казахское ханство образовано в 1465 г. в долине рек Чу и Талас.",
          ),
      ),
      PrepQuizQuestion(
        id = "ent_hk_2",
        subjectId = "history_kz",
        question =
          LocalizedText(
            kk = "Маңғыстау өлкесінің «Адай» көтерілісі қай жылдары болды?",
            ru = "В какие годы произошло восстание на Мангыстау (Адайское восстание)?",
          ),
        options =
          listOf(
            LocalizedText("1836–1838 жж.", "1836–1838 гг."),
            LocalizedText("1856–1857 жж.", "1856–1857 гг."),
            LocalizedText("1870 ж.", "1870 г."),
            LocalizedText("1916 ж.", "1916 г."),
          ),
        correctIndex = 2,
        explanation =
          LocalizedText(
            kk = "Иса Тіленбайұлы мен Досан Тәжіұлы бастаған Маңғыстау көтерілісі 1870 жылы өтті.",
            ru = "Восстание на Мангыстау под руководством Исы Тленбайулы и Досана Тажиулы произошло в 1870 году.",
          ),
      ),
      PrepQuizQuestion(
        id = "ent_hk_3",
        subjectId = "history_kz",
        question =
          LocalizedText(
            kk = "Қазақстан Республикасының Мемлекеттік Туының авторы кім?",
            ru = "Кто является автором Государственного Флага Республики Казахстан?",
          ),
        options =
          listOf(
            LocalizedText("Шота Уәлиханов", "Шота Валиханов"),
            LocalizedText("Шәкен Ниязбеков", "Шакен Ниязбеков"),
            LocalizedText("Жандарбек Мәлібеков", "Жандарбек Малибеков"),
            LocalizedText("Төлеген Досмағамбетов", "Тулеген Досмагамбетов"),
          ),
        correctIndex = 1,
        explanation =
          LocalizedText(
            kk = "Мемлекеттік Тудың авторы — суретші Шәкен Ниязбеков (1992 ж. 4 маусымда бекітілді).",
            ru = "Автор Государственного Флага — художник Шакен Ниязбеков (утверждён 4 июня 1992 г.).",
          ),
      ),
      PrepQuizQuestion(
        id = "ent_rl_1",
        subjectId = "reading_lit",
        question =
          LocalizedText(
            kk = "«Бүгінгі мектеп тек білім беріп қана қоймай, оқушының сыни ойлауы мен ақпаратты талдау дағдысын қалыптастырады.» Мәтіннен шығатын негізгі қорытынды қандай?",
            ru = "«Современная школа не только даёт знания, но и формирует навыки критического мышления и анализа информации.» Какой главный вывод следует из текста?",
          ),
        options =
          listOf(
            LocalizedText("Мектепте теориялық пәндер алынып тасталды", "В школе отменили теоретические предметы"),
            LocalizedText("Заманауи білім беру тек есте сақтау емес, ойлау қабілетін дамытады", "Современное образование развивает мышление, а не только запоминание"),
            LocalizedText("Ақпаратты талдау тек жоғары сыныптарға арналған", "Анализ информации нужен только старшим классам"),
            LocalizedText("Оқулықтар толықтай цифрлық форматқа көшті", "Учебники полностью перешли в цифровой формат"),
          ),
        correctIndex = 1,
        explanation =
          LocalizedText(
            kk = "Мәтінде біліммен қатар сыни ойлау мен талдау дағдысының маңызы айқын көрсетілген.",
            ru = "В тексте подчёркивается важность критического мышления и анализа наряду со знаниями.",
          ),
      ),
      PrepQuizQuestion(
        id = "ent_rl_2",
        subjectId = "reading_lit",
        question =
          LocalizedText(
            kk = "Қай сөйлемде «Астарлы ой» (метафора) қолданылған?",
            ru = "В каком предложении использована метафора (переносное значение)?",
          ),
        options =
          listOf(
            LocalizedText("Таңертең мектеп қоңырауы соғылды.", "Утром прозвенел школьный звонок."),
            LocalizedText("Кітап — сарқылмайтын білім бұлағы.", "Книга — неиссякаемый родник знаний."),
            LocalizedText("Оқушылар кітапханадан жаңа оқулық алды.", "Ученики взяли в библиотеке новые учебники."),
            LocalizedText("Бүгін бірінші ауысымда алты сабақ болады.", "Сегодня в первой смене будет шесть уроков."),
          ),
        correctIndex = 1,
        explanation =
          LocalizedText(
            kk = "«Білім бұлағы» тіркесі кітаптың рухани байлығын бейнелі түрде суреттейтін метафора.",
            ru = "«Родник знаний» — образное сравнение-метафора, передающая ценность книги.",
          ),
      ),
      PrepQuizQuestion(
        id = "ent_it_1",
        subjectId = "it_physics",
        question =
          LocalizedText(
            kk = "Екілік жүйедегі 10110₂ саны ондық санау жүйесінде қанша болады?",
            ru = "Чему равно двоичное число 10110₂ в десятичной системе счисления?",
          ),
        options =
          listOf(
            LocalizedText("18", "18"),
            LocalizedText("20", "20"),
            LocalizedText("22", "22"),
            LocalizedText("26", "26"),
          ),
        correctIndex = 2,
        explanation =
          LocalizedText(
            kk = "1×2⁴ + 0×2³ + 1×2² + 1×2¹ + 0×2⁰ = 16 + 0 + 4 + 2 + 0 = 22.",
            ru = "1×2⁴ + 0×2³ + 1×2² + 1×2¹ + 0×2⁰ = 16 + 0 + 4 + 2 + 0 = 22.",
          ),
      ),
      PrepQuizQuestion(
        id = "ent_it_2",
        subjectId = "it_physics",
        question =
          LocalizedText(
            kk = "Тұрақты 12 В кернеу көзіне 4 Ом кедергі қосылған. Тізбектегі ток күші қандай?",
            ru = "К источнику постоянного напряжения 12 В подключён резистор 4 Ом. Какова сила тока в цепи?",
          ),
        options =
          listOf(
            LocalizedText("0,33 А", "0,33 А"),
            LocalizedText("3 А", "3 А"),
            LocalizedText("8 А", "8 А"),
            LocalizedText("48 А", "48 А"),
          ),
        correctIndex = 1,
        explanation =
          LocalizedText(
            kk = "Ом заңы бойынша: I = U / R = 12 / 4 = 3 А.",
            ru = "По закону Ома: I = U / R = 12 / 4 = 3 А.",
          ),
      ),
    )

  val olympiadTracks: List<OlympiadTrack> =
    listOf(
      OlympiadTrack(
        id = "olymp_math",
        subject = LocalizedText("Математика олимпиадасы", "Олимпиада по математике"),
        coach = "Бейсембаева Г.К.",
        gradeRange = "7–11",
        scheduleSlot = LocalizedText("Сейсенбі, Бейсенбі • 15:00", "Вт, Чт • 15:00"),
        room = "204",
        sampleTask =
          LocalizedText(
            kk = "Есеп: Барлық үш таңбалы сандардың ішінде 15-ке бөлінетін ең үлкен және ең кіші санның айырмасын табыңыз.",
            ru = "Задача: Найдите разность между наибольшим и наименьшим трёхзначным числом, делящимся на 15.",
          ),
        solutionHint =
          LocalizedText(
            kk = "Шешімі: Ең кіші үш таңбалы 15-ке еселік сан = 105 (15×7). Ең үлкені = 990 (15×66). Айырмасы: 990 − 105 = 885.",
            ru = "Решение: Наименьшее = 105 (15×7), наибольшее = 990 (15×66). Разность: 990 − 105 = 885.",
          ),
      ),
      OlympiadTrack(
        id = "olymp_it",
        subject = LocalizedText("Информатика (спорттық бағдарламалау)", "Информатика (олимпиадное программирование)"),
        coach = "Тұрманов М.С.",
        gradeRange = "8–11",
        scheduleSlot = LocalizedText("Дүйсенбі, Сәрсенбі • 15:30", "Пн, Ср • 15:30"),
        room = "108",
        sampleTask =
          LocalizedText(
            kk = "Есеп: N (1 ≤ N ≤ 10⁹) берілген. 1-ден N-ге дейінгі жұп сандардың қосындысын O(1) уақытта қалай есептейміз?",
            ru = "Задача: Дано N (1 ≤ N ≤ 10⁹). Как найти сумму чётных чисел от 1 до N за время O(1)?",
          ),
        solutionHint =
          LocalizedText(
            kk = "Шешімі: k = N / 2 (бүтін бөлу). Формула: k × (k + 1). Бұл циклсіз бір амалда дәл жауап береді.",
            ru = "Решение: k = N / 2 (целочисленно). Формула: k × (k + 1). Даёт ответ за одну операцию без цикла.",
          ),
      ),
      OlympiadTrack(
        id = "olymp_physics",
        subject = LocalizedText("Физика және астрономия", "Физика и астрономия"),
        coach = "Айтқалиева Н.Т.",
        gradeRange = "8–11",
        scheduleSlot = LocalizedText("Сәрсенбі, Жұма • 15:00", "Ср, Пт • 15:00"),
        room = "302",
        sampleTask =
          LocalizedText(
            kk = "Есеп: Автокөлік жолдың бірінші жартысын 40 км/сағ, ал екінші жартысын 60 км/сағ жылдамдықпен жүрді. Орташа жылдамдығы қандай?",
            ru = "Задача: Автомобиль проехал первую половину пути со скоростью 40 км/ч, вторую — 60 км/ч. Найдите среднюю скорость.",
          ),
        solutionHint =
          LocalizedText(
            kk = "Шешімі: Орташа жылдамдық 50 емес! V_орт = 2·v₁·v₂ / (v₁ + v₂) = 2·40·60 / 100 = 48 км/сағ.",
            ru = "Решение: Средняя скорость не 50! V_ср = 2·v₁·v₂ / (v₁ + v₂) = 2·40·60 / 100 = 48 км/ч.",
          ),
      ),
      OlympiadTrack(
        id = "olymp_kazakh",
        subject = LocalizedText("Қазақ тілі мен әдебиеті", "Казахский язык и литература"),
        coach = "Оспанова А.Б.",
        gradeRange = "7–11",
        scheduleSlot = LocalizedText("Бейсенбі, Сенбі • 14:30", "Чт, Сб • 14:30"),
        room = "209",
        sampleTask =
          LocalizedText(
            kk = "Тапсырма: «Ел боламын десең, бесігіңді түзе» нақыл сөзінің авторы мен идеялық мазмұнын талдаңыз.",
            ru = "Задание: Назовите автора афоризма «Ел боламын десең, бесігіңді түзе» и раскройте его основную идею.",
          ),
        solutionHint =
          LocalizedText(
            kk = "Шешімі: Мұхтар Әуезов («Адамдық негізі — әйел» мақаласы). Ұлттың болашағы ұрпақ тәрбиесі мен ана мәртебесінен басталатынын дәріптейді.",
            ru = "Решение: Мухтар Ауэзов. Главная идея — будущее нации напрямую зависит от воспитания нового поколения и роли семьи.",
          ),
      ),
    )

  val clubsSchedule: List<ClubTimetableEntry> =
    listOf(
      ClubTimetableEntry(
        id = "club_robot",
        clubName = LocalizedText("Робототехника және Arduino", "Робототехника и Arduino"),
        leader = "Тұрманов М.С.",
        dayIndex = 0,
        timeRange = "14:30 – 16:00",
        room = "108",
        grades = "6–10",
        direction = LocalizedText("STEM", "STEM"),
      ),
      ClubTimetableEntry(
        id = "club_volleyball",
        clubName = LocalizedText("Волейбол секциясы", "Секция волейбола"),
        leader = "Қалдыбаев Е.Ж.",
        dayIndex = 0,
        timeRange = "16:00 – 17:30",
        room = "Спортзал",
        grades = "7–11",
        direction = LocalizedText("Спорт", "Спорт"),
      ),
      ClubTimetableEntry(
        id = "club_togyz",
        clubName = LocalizedText("Тоғызқұмалақ және Шахмат", "Тогызкумалак и Шахматы"),
        leader = "Жұмағалиев Р.Т.",
        dayIndex = 1,
        timeRange = "14:45 – 16:00",
        room = "112",
        grades = "4–9",
        direction = LocalizedText("Зияткерлік", "Интеллект"),
      ),
      ClubTimetableEntry(
        id = "club_debate",
        clubName = LocalizedText("«Жас шешен» дебат клубы", "Дебатный клуб «Жас шешен»"),
        leader = "Оспанова А.Б.",
        dayIndex = 2,
        timeRange = "15:00 – 16:15",
        room = "Мәжіліс залы",
        grades = "8–11",
        direction = LocalizedText("Шешендік", "Ораторство"),
      ),
      ClubTimetableEntry(
        id = "club_art",
        clubName = LocalizedText("Көркем еңбек және дизайн", "Художественный труд и дизайн"),
        leader = "Сағынова Л.М.",
        dayIndex = 3,
        timeRange = "14:30 – 15:45",
        room = "Шеберхана",
        grades = "5–8",
        direction = LocalizedText("Шығармашылық", "Творчество"),
      ),
      ClubTimetableEntry(
        id = "club_dombra",
        clubName = LocalizedText("Домбыра және вокал үйірмесі", "Кружок домбры и вокала"),
        leader = "Мұсаева Д.Қ.",
        dayIndex = 4,
        timeRange = "15:00 – 16:30",
        room = "105",
        grades = "3–9",
        direction = LocalizedText("Өнер", "Искусство"),
      ),
      ClubTimetableEntry(
        id = "club_basketball",
        clubName = LocalizedText("Баскетбол және үстел теннисі", "Баскетбол и настольный теннис"),
        leader = "Қалдыбаев Е.Ж.",
        dayIndex = 5,
        timeRange = "11:00 – 12:30",
        room = "Спортзал",
        grades = "6–11",
        direction = LocalizedText("Спорт", "Спорт"),
      ),
    )

  val pisaOjsbTasks: List<PisaOjsbTask> =
    listOf(
      PisaOjsbTask(
        id = "pisa_1",
        programTag = "PISA",
        literacyArea = LocalizedText("Математикалық сауаттылық", "Математическая грамотность"),
        title = LocalizedText("Мектеп ауласын көгалдандыру", "Озеленение школьного двора"),
        passage =
          LocalizedText(
            kk = "Мектеп оқушылары 18 м × 12 м тіктөртбұрышты гүлзардың периметрі бойынша әр 3 метр сайын сәндік бұта отырғызуды жоспарлады.",
            ru = "Школьники решили высадить кустарники по периметру прямоугольной клумбы 18 м × 12 м через каждые 3 метра.",
          ),
        question =
          LocalizedText(
            kk = "Гүлзардың барлық периметрі бойынша барлығы неше түп бұта отырғызылады?",
            ru = "Сколько всего кустарников будет посажено по всему периметру клумбы?",
          ),
        options =
          listOf(
            LocalizedText("18 түп", "18 кустов"),
            LocalizedText("20 түп", "20 кустов"),
            LocalizedText("22 түп", "22 куста"),
            LocalizedText("24 түп", "24 куста"),
          ),
        correctIndex = 1,
        explanation =
          LocalizedText(
            kk = "Периметрі P = 2 × (18 + 12) = 60 м. Тұйық контурда бұта саны P / 3 = 60 / 3 = 20 түп болады.",
            ru = "Периметр P = 2 × (18 + 12) = 60 м. На замкнутом контуре число кустов: 60 / 3 = 20.",
          ),
      ),
      PisaOjsbTask(
        id = "pisa_2",
        programTag = "PISA",
        literacyArea = LocalizedText("Жаратылыстану сауаттылығы", "Естественнонаучная грамотность"),
        title = LocalizedText("Маңғыстау желі және күн энергиясы", "Ветер и солнечная энергия Мангыстау"),
        passage =
          LocalizedText(
            kk = "Бейнеу өңірінде жылына ашық күндер көп және жел екпіні тұрақты. Мектеп шатырына қойылған күн панельдері жазда күніне 24 кВт·сағ, ал қыста бұлтты күндері 9 кВт·сағ электр энергиясын өндіреді.",
            ru = "В Бейнеуском районе много солнечных дней и стабильные ветры. Школьные солнечные панели летом вырабатывают 24 кВт·ч в день, а в пасмурный зимний день — 9 кВт·ч.",
          ),
        question =
          LocalizedText(
            kk = "Қысқы мезгілде энергия тапшылығын болдырмау үшін зерттеушілер ұсынған ең тиімді шешім қандай?",
            ru = "Какое инженерное решение наиболее эффективно компенсирует снижение выработки зимой?",
          ),
        options =
          listOf(
            LocalizedText("Панельдерді алып тастау", "Демонтировать панели"),
            LocalizedText("Жел генераторын және аккумуляторлық жинақтағышты қоса орнату", "Сочетать панели с ветрогенератором и накопителем энергии"),
            LocalizedText("Панельдерді көлеңке жерге ауыстыру", "Перенести панели в тень"),
            LocalizedText("Тек жарық шамдарды сөндіру", "Просто отключить всё освещение"),
          ),
        correctIndex = 1,
        explanation =
          LocalizedText(
            kk = "PISA талаптары бойынша гибридті жүйе (күн + жел + жинақтағыш) ауа райына тәуелділікті азайтады.",
            ru = "Гибридная система (солнце + ветер + накопитель) снижает зависимость от сезонной погоды.",
          ),
      ),
      PisaOjsbTask(
        id = "ojsb_1",
        programTag = "ОЖСБ",
        literacyArea = LocalizedText("Оқу сауаттылығы (4, 9-сынып)", "Грамотность чтения (МОДО 4, 9 кл.)"),
        title = LocalizedText("Кітапханадағы цифрлық каталог", "Цифровой каталог в библиотеке"),
        passage =
          LocalizedText(
            kk = "ОЖСБ (МОДО) тестілеуі оқушылардың формула жаттауын емес, өмірлік мәтіндер мен кестелерден нақты дерек таба білуін бағалайды. Мысалы: кестеде 9-сынып оқушыларының 60%-ы көркем әдебиетті, 25%-ы ғылыми-танымдық кітаптарды, 15%-ы сөздіктерді жиі қолданатыны көрсетілген.",
            ru = "Тестирование МОДО (ОЖСБ) оценивает умение находить точные факты в текстах и таблицах. Например: 60% девятиклассников выбирают художественную литературу, 25% — научно-популярную, 15% — справочники.",
          ),
        question =
          LocalizedText(
            kk = "Берілген деректерге сүйенсек, 200 оқушының ішінде ғылыми-танымдық және анықтамалық кітаптарды таңдағандар барлығы қанша?",
            ru = "Исходя из этих данных, сколько учеников из 200 выбрали научно-популярную литературу и справочники вместе?",
          ),
        options =
          listOf(
            LocalizedText("50 оқушы", "50 учеников"),
            LocalizedText("80 оқушы", "80 учеников"),
            LocalizedText("120 оқушы", "120 учеников"),
            LocalizedText("30 оқушы", "30 учеников"),
          ),
        correctIndex = 1,
        explanation =
          LocalizedText(
            kk = "25% + 15% = 40%. 200 оқушының 40%-ы = 200 × 0,40 = 80 оқушы.",
            ru = "25% + 15% = 40%. 40% от 200 = 200 × 0,40 = 80 учеников.",
          ),
      ),
    )
}
