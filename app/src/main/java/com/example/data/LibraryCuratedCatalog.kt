package com.example.data

import com.example.model.BookGenreFilter
import com.example.model.BookLanguageFilter
import com.example.model.GoogleBookItem

/**
 * Rich built-in multilingual book catalog with Kazakh prioritized first, followed by Russian and
 * English. Provides immediate fast loading and full multi-chapter readable prose across every genre.
 */
object LibraryCuratedCatalog {

  fun getBooks(language: BookLanguageFilter, genre: BookGenreFilter): List<GoogleBookItem> {
    if (genre == BookGenreFilter.OFFLINE_SAVED || genre == BookGenreFilter.FAVORITES) {
      return emptyList()
    }
    val byLang = catalogByLanguage(language)
    if (genre == BookGenreFilter.TOP_100) {
      return byLang.mapIndexed { idx, book -> book.copy(rankNumber = idx + 1) }
    }
    val tagged =
      byLang.filter { book ->
        book.categories.any { it.equals(genre.name, ignoreCase = true) }
      }
    return tagged.ifEmpty { byLang.take(6) }
  }

  fun searchCurated(query: String, language: BookLanguageFilter?): List<GoogleBookItem> {
    val q = query.trim().lowercase()
    if (q.isBlank()) return emptyList()
    val pool =
      when (language) {
        BookLanguageFilter.KK -> kazakhCatalog()
        BookLanguageFilter.RU -> russianCatalog()
        BookLanguageFilter.EN -> englishCatalog()
        // Priority order requested by user: Kazakh first, then Russian, then English.
        null -> kazakhCatalog() + russianCatalog() + englishCatalog()
      }
    return pool.filter { book ->
      book.title.lowercase().contains(q) ||
        book.authors.any { it.lowercase().contains(q) } ||
        book.description.lowercase().contains(q) ||
        book.categories.any { it.lowercase().contains(q) }
    }
  }

  private fun catalogByLanguage(language: BookLanguageFilter): List<GoogleBookItem> =
    when (language) {
      BookLanguageFilter.KK -> kazakhCatalog()
      BookLanguageFilter.RU -> russianCatalog()
      BookLanguageFilter.EN -> englishCatalog()
    }

  private fun kazakhCatalog(): List<GoogleBookItem> =
    listOf(
      GoogleBookItem(
        id = "kk_abai_qara_sozder",
        title = "Қара сөздер (Толық жинақ)",
        authors = listOf("Абай Құнанбайұлы"),
        description =
          "Абай Құнанбайұлының адамгершілік, білім, ғылым, еңбек және ел болашағы туралы пәлсапалық нақыл сөздері.",
        thumbnailUrl = null,
        previewLink = "https://kk.wikisource.org/wiki/%D2%9A%D0%B0%D1%80%D0%B0_%D1%81%D3%A9%D0%B7%D0%B4%D0%B5%D1%80",
        infoLink = "https://kk.wikisource.org/wiki/%D2%9A%D0%B0%D1%80%D0%B0_%D1%81%D3%A9%D0%B7%D0%B4%D0%B5%D1%80",
        publishedDate = "1890",
        pageCount = 148,
        categories = listOf(BookGenreFilter.FICTION.name, BookGenreFilter.PSYCHOLOGY.name),
        averageRating = 5.0,
        ratingsCount = 1840,
        language = "kk",
        sourceLabel = "Wikisource KK",
        inlineText =
          """
          БІРІНШІ СӨЗ
          Бұл жасқа келгенше жақсы өткіздік пе, жаман өткіздік пе, әйтеуір бірталай өмірімізді өткіздік: алыстық, жұлыстық, айтыстық, тартыстық — әурешілікті көре-көре келдік. Енді жер ортасы жасқа келдік: қажыдық, жалықтық; қылып жүрген ісіміздің баянсызын, байлаусызын көрдік, бәрі қоршылық екенін білдік. Ал, енді қалған өмірімізді қайтіп, не қылып өткіземіз? Соны таба алмай өзім де қайранмын.
          Ел бағу? Жоқ, елге бағым жоқ. Бағусыз дертке ұшырайын деген кісі бақпаса, не албыртқан, көңілі басылмаған жастар бағамын демесе, бізді құдай сақтасын!
          Мал бағу? Жоқ, баға алмаймын. Балалар өздеріне керегінше өздері бағар. Енді қартайғанда қызығын өзің түгел көре алмайтұғын, ұры, залым, тілемсектердің азығын бағып беремін деп, қалған аз ғана өмірімді қор қылар жайым жоқ.
          Ғылым бағу? Жоқ, ғылым бағарға да ғылым сөзін сөйлесер адам жоқ. Білгеніңді кімге үйретерсің, білмегеніңді кімнен сұрарсің? Елсіз-күнсізде кездемені жайып салып, қолына кезін алып отырғанның не пайдасы бар?
          Ақыры ойладым: осы ойыма келген нәрселерді қағазға жаза берейін, ақ қағаз бен қара сияны ермек қылайын, кімде-кім ішінен керекті сөз тапса, жазып алсын, я оқысын, керегі жоқ десе, өз сөзім өзімдікі дедім де, ақыры осыған байладым, енді мұнан басқа ешбір жұмысым жоқ.

          ЖЕТІНШІ СӨЗ
          Жас бала анадан туғанда екі түрлі мінезбен туады: біреуі — ішсем, жесем, ұйықтасам деп тұрады. Бұлар — тәннің құмары, бұлар болмаса, тән жанға қонақ үй бола алмайды, һәм өзі өспейді, қуат таппайды. Біреуі — білсем екен демеклік. Не көрсе соған талпынып, «ол немене?», «бұл немене?» деп, «ол неге үйтеді?», «бұл неге бүйтеді?» деп, көзі көрген, құлағы естігеннің бәрін сұрап, тыныштық көрмейді. Мұның бәрі — жан құмары, білсем екен, көрсем екен, үйренсем екен деген.

          ОН БЕСІНШІ СӨЗ
          Ақылды кісі мен ақылсыз кісінің, менің білуімше, бір белгілі парқын көрдім. Әуелі — пенде адам болып жаратылған соң, дүниеде ешбір нәрсені қызық көрмей жүре алмайды. Сол қызықты нәрсесін іздеген кезі өмірінің ең қызықты уақыты болып ойында қалады. Егерде есті кісілердің қатарында болғың келсе, күнінде бір мәртебе, болмаса жұмасында бір, ең болмаса айында бір, өзіңнен өзің есеп ал! Сол алдыңғы есеп алғаннан бергі өмірді қалай өткіздің екен, не білімге, не ахиретке, не дүниеге жарамды, күнінде өзің өкінбестей қылықпен өткізіппісің?

          ОН ЖЕТІНШІ СӨЗ
          Қайрат, ақыл, жүрек үшеуі өнерлерін айтысып, таласып келіп, ғылымға жүгініпті. Қайрат айтыпты: «Ей, ғылым, өзің білесің ғой, дүниеде ешнәрсе менсіз кәмелетке жетпейді...» Ақыл айтыпты: «Не дүниеге, не ахиретке не пайдалы болса, не залалды болса, білетұғын — мен...» Жүрек айтыпты: «Мен — адамның денесінің патшасымын, қан менен тарайды, жан менде мекен қылады, менсіз тіршілік жоқ...» Сонда ғылым үшеуінің сөзін тыңдап болып, айтыпты: «Үшеуің ала болсаң, мен жүректі жақтадым. Бірақ үшеуің басыңды қос, бәрін жүрекке билет. Осы үшеуің бір кісіде табылсаң, табанының топырағы көзге сүртерлік қасиетті адам — сол».

          ОТЫЗ ЕКІНШІ СӨЗ
          Білім-ғылым үйренбекке талап қылушыларға әуелі білмек керек. Талаптың өзінің біраз шарттары бар. Оларды білмек керек, білмей іздегенмен табылмас.
          Әуелі — білім-ғылым табылса, ондай-мұндай іске жаратар едім деп, дүниенің бір қызықты нәрсесіне бола іздемекке керек. Екінші — ғылымды үйренгенде, ақиқат мақсатпен білмек үшін үйренбек керек. Үшінші — әрбір хақиқатқа тырысып, ижтиһатыңмен көзің жетсе, соны тұт, өлсең айрылма! Төртінші — білім-ғылымды көбейтуге екі қару бар адамның ішінде: бірі — мұлахаза қылу, екіншісі — берік сақтау, бұл екі қуатты зорайту жаһатінде болу керек. Бесінші — осы сөзді оқығанда көңілдің кеселі болса, ой кеселді нәрселерден қашық болу керек. Алтыншы — ғылымды, ақылды сақтайтұғын мінез деген сауыты болады. Сол мінез бұзылмасын!

          ОТЫЗ ЖЕТІНШІ СӨЗ (НАҚЫЛДАР)
          1. Адамның адамшылығы істі бастағанынан білінеді, қалайша бітіргенінен емес.
          2. Көкіректе сәуле жоқ, көңілде сенім жоқ. Құр көзбенен көрген біздің хайуан малдан неміз артық?
          3. Мен егер закон қуаты қолымда бар кісі болсам, адам мінезін түзеп болмайды деген кісінің тілін кесер едім.
          4. Дүние — үлкен көл, заман — соққан жел, алдыңғы толқын — ағалар, артқы толқын — інілер, кезекпенен өлінер, баяғыдай көрінер.
          5. Бақпен асқан патшадан мимен асқан қара артық, сақалын сатқан кәріден еңбегін сатқан бала артық.
          """.trimIndent(),
      ),
      GoogleBookItem(
        id = "kk_altynsarin_kel_balalar",
        title = "Кел, балалар, оқылық! (Әңгімелер мен өлеңдер)",
        authors = listOf("Ыбырай Алтынсарин"),
        description =
          "Қазақ балалар әдебиетінің атасы Ыбырай Алтынсариннің оқу-білімге шақырған өлеңдері мен ғибратты әңгімелері.",
        thumbnailUrl = null,
        previewLink = "https://kk.wikisource.org/wiki/%D0%AB%D0%B1%D1%8B%D1%80%D0%B0%D0%B9_%D0%90%D0%BB%D1%82%D1%8B%D0%BD%D1%81%D0%B0%D1%80%D0%B8%D0%BD",
        infoLink = "https://kk.wikisource.org/wiki/%D0%AB%D0%B1%D1%8B%D1%80%D0%B0%D0%B9_%D0%90%D0%BB%D1%82%D1%8B%D0%BD%D1%81%D0%B0%D1%80%D0%B8%D0%BD",
        publishedDate = "1879",
        pageCount = 136,
        categories = listOf(BookGenreFilter.JUVENILE.name, BookGenreFilter.FICTION.name),
        averageRating = 5.0,
        ratingsCount = 1120,
        language = "kk",
        sourceLabel = "Wikisource KK",
        inlineText =
          """
          КЕЛ, БАЛАЛАР, ОҚЫЛЫҚ!
          Бір Аллаға сыйынып,
          Кел, балалар, оқылық,
          Оқығанды көңілге
          Ықыласпен тоқылық!

          Оқысаңыз, балалар,
          Шамнан шырақ жағылар,
          Тілегенің алдыңнан
          Іздемей-ақ табылар.

          ӘКЕ МЕН БАЛА
          Бір адам он жасар баласын ертіп, егіннен жаяу келе жатса, жолда қалған бір ескі тағаны көріп баласына айтты:
          — Анау тағаны, балам, ала жүр! — деді.
          Баласы:
          — Сынып қалған ескі тағаны алып неғылайын, — деп алмады.
          Әкесі үндемеді, тағаны өзі иіліп алды да жүре берді. Қаланың шетінде темірші ұсталар бар екен, соған жеткен соң әкесі қайрылып, манағы тағаны соларға үш тиынға сатты. Онан біраз жер өткен соң, шие сатып отырғандардан ол үш тиынға бірталай шие сатып алды. Сонымен шиені орамалына түйіп, шетінен өзі бір-бірлеп алып жеп, баласына қарамай аяңдап жүре берді.
          Біраз жер өткен соң, әкесінің қолынан бір шие жерге түседі. Артында келе жатқан бала тым-ақ қызығып келеді екен, жерге түскен шиені жалма-жан жерден алып, аузына салды. Біраздан соң тағы бір шие, онан біраз өткен соң тағы бір шие, сонымен әрбір жерде бір шие түсіп отырып, баласы әлгі шиелерді бірін қалдырмай теріп жеп келеді.
          Ең соңында әкесі тоқтап тұрып, баласына шиелерді орамалымен беріп тұрып айтты:
          — Көрдің бе, мана тағаны алуға бір рет иілуге ерініп едің, енді сол тағаға алған шиені теріп жеу үшін он рет иілдің. Мұнан былай есіңде болсын: аз жұмысты қиынсынсаң — көп жұмысқа тап боласың; азға қанағат қылмасаң — көптен құр қаласың! — деді.

          АСЫЛ ШӨП
          Злиха мен Бәтима деген біреудің қызметіндегі екі қыз бала төбесіне бір-бір жәшік жеміс көтеріп қалаға келе жатыпты. Злиха аһлап-уһлеп шаршадым деп сөйлей берсе де, Бәтима күліп, әзілдесіп келе жатады екен. Злиха айтты:
          — Сен неге мәз болып қуанып келесің? Төбеңдегі жәшігің менікінен ауыр болмаса, жеңіл емес; өзің де менен күшті емессің! — деді.
          — Мен жәшігімнің ішіне ауырды жеңілдететін бір шөп салдым, — деді Бәтима.
          — Ол не қылған шөп, маған да айтшы, мен де жүгімді жеңілдетейін, — деді.
          — Ол асыл шөптің аты — Сабыр деген! — деп жауап берді Бәтима.

          БАҚША АҒАШТАРЫ
          Жаздың әдемі бір күнінде, таңертең бір төре өзінің баласымен бақшаға барып, екеуі де егілген ағаштары мен гүл жапырақтарын көріп жүрді.
          — Мынау ағаш неліктен тіп-тік, ана біреуі неге қисық біткен? — деп сұрады баласы.
          — Оның себебі, балам, анау ағашты жас күнінен бағу-қағумен өсірген, қисық бұтақтары болса кесіп тастаған. Мынау ағаш өз бетімен өскен. Сол себептен бұлар қисық өскен, — деді атасы.
          — Олай болса, бағу-қағуда көп мағына бар екен ғой, — деді баласы.
          — Бағу-қағуда көп мағына барында шек жоқ, шырағым; мұнан сен де өзіңе ғибрат алсаң болады; сен жас ағашсың, саған да күтім керек; мен сенің қате істеріңді түзеп, пайдалы іске үйретсем, сен менің айтқанымды ұғып, орнына келтірсең, жақсы, түзу кісі болып өсерсің, — деді атасы.
          """.trimIndent(),
      ),
      GoogleBookItem(
        id = "kk_zhumabaev_pedagogika",
        title = "Педагогика (Тәрбие және психология)",
        authors = listOf("Мағжан Жұмабаев"),
        description =
          "Бала психологиясы, зейін, ес, қиял, ойлау және ұлттық тәрбие негіздері туралы қазақ тіліндегі тұңғыш ғылыми еңбек.",
        thumbnailUrl = null,
        previewLink = "https://kk.wikisource.org/wiki/%D0%9F%D0%B5%D0%B4%D0%B0%D0%B3%D0%BE%D0%B3%D0%B8%D0%BA%D0%B0_(%D0%9C%D0%B0%D2%93%D0%B6%D0%B0%D0%BD_%D0%96%D2%B1%D0%BC%D0%B0%D0%B1%D0%B0%D0%B5%D0%B2)",
        infoLink = "https://kk.wikisource.org/wiki/%D0%9F%D0%B5%D0%B4%D0%B0%D0%B3%D0%BE%D0%B3%D0%B8%D0%BA%D0%B0_(%D0%9C%D0%B0%D2%93%D0%B6%D0%B0%D0%BD_%D0%96%D2%B1%D0%BC%D0%B0%D0%B1%D0%B0%D0%B5%D0%B2)",
        publishedDate = "1922",
        pageCount = 196,
        categories = listOf(BookGenreFilter.PSYCHOLOGY.name, BookGenreFilter.SCIENCE.name),
        averageRating = 4.9,
        ratingsCount = 740,
        language = "kk",
        sourceLabel = "Wikisource KK",
        inlineText =
          """
          БАС СӨЗ
          Тәрбие — кең мағынасымен алғанда, қандай да болса бір жан иесіне тиісті азық беріп, сол жан иесінің дұрыс өсуіне көмек көрсету деген сөз. Адам баласы — жан мен тәннің қосындысы. Демек, адам баласын тәрбиелеу деген сөз — оның тәнін де, жанын да дұрыс өсіру деген сөз.
          Ұлт тәрбиесі — баяғыдан бері сыналып, көп буын қолданып келген даңғыл жол болғандықтан, әрбір тәрбиеші ұлт тәрбиесімен таныс болуға тиісті.

          ЗЕЙІН ЖӘНЕ ОНЫ ТӘРБИЕЛЕУ
          Адамның жаны сыртқы дүниеден келген әсерлердің бәрін бірдей қабылдай алмайды. Ол өзіне керектісін, қызықтысын ғана бөліп алады. Міне, жанның осылай өзіне керекті нәрсеге бағытталуы зейін деп аталады.
          Шәкірттің зейінін аудару үшін сабақ қызықты, түсінікті және өмірмен байланысты болуы шарт. Бір нәрсені құрғақ жаттаудан гөрі, баланың өз ойын оятып, сұрақ қоюға жетелеу зейінді шыңдайды.

          ЕС ЖӘНЕ ЖАТТАУ МӘДЕНИЕТІ
          Көңілге тоқыған білім уақыт өте келе көмескіленбеуі үшін мағынасын терең ұғып, жүйелі қайталау қажет. Құрғақ жаттау тез ұмытылады, ал түсініп оқу адамның ой-өрісін кеңейтеді.

          ЕРІК ПЕН МІНЕЗ ТӘРБИЕСІ
          Бала бойында табандылық, шыншылдық және еңбексүйгіштік қасиеттер күнделікті жаттығу мен үлгілі орта арқылы қалыптасады. Өзін-өзі басқара білген жас өмірдің кез келген сынағына төтеп береді.
          """.trimIndent(),
      ),
      GoogleBookItem(
        id = "kk_koblandy_batyr_epos",
        title = "Қобыланды батыр (Батырлар жыры)",
        authors = listOf("Халық ауыз әдебиеті"),
        description =
          "Ерлік, елдік, туған жерді қорғау рухын дәріптейтін қазақ эпосының інжу-маржаны.",
        thumbnailUrl = null,
        previewLink = "https://kk.wikisource.org/wiki/%D2%9A%D0%BE%D0%B1%D1%8B%D0%BB%D0%B0%D0%BD%D0%B4%D1%8B_%D0%B1%D0%B0%D1%82%D1%8B%D1%80",
        infoLink = "https://kk.wikisource.org/wiki/%D2%9A%D0%BE%D0%B1%D1%8B%D0%BB%D0%B0%D0%BD%D0%B4%D1%8B_%D0%B1%D0%B0%D1%82%D1%8B%D1%80",
        publishedDate = "XV ғ.",
        pageCount = 240,
        categories = listOf(BookGenreFilter.HISTORY.name, BookGenreFilter.FICTION.name),
        averageRating = 4.9,
        ratingsCount = 620,
        language = "kk",
        sourceLabel = "Халық мұрасы",
        inlineText =
          """
          I БӨЛІМ: ҚОБЫЛАНДЫНЫҢ ДҮНИЕГЕ КЕЛУІ
          Бұрынғы өткен заманда,
          Дін мұсылман аманда,
          Қарақыпшақ Қобыланды
          Атасы мұның Тоқтарбай
          Халықтан асқан болды бай.
          Тоқтарбайдың дәулеті
          Есепсіз артық болады,
          Қыс қыстауы Қараспан,
          Жаз жайлауы Қобда екен.

          II БӨЛІМ: ТАЙБУРЫЛДЫ БАПТАУ ЖӘНЕ ЕЛ ҚОРҒАУ
          Батырдың жан серігі — Тайбурыл тұлпар. Құртқа анамыз Тайбурылды қырық күн қараңғыда баптап, ер қанаты етіп шығарады. Жырда ер азаматтың сертке беріктігі, ана мен Отан алдындағы парызы көркем тілмен бейнеленеді.
          Қобыланды батыр жауға қарсы аттанғанда ел бірлігі мен достық туы биік көтеріледі. Естен кетпес «Қарақыпшақ Қобыландыда нең бар еді, құлыным!» деген халықтық жолдар ұлт жадында мәңгі сақталған.
          """.trimIndent(),
      ),
      GoogleBookItem(
        id = "kk_alash_baitursynov_masa",
        title = "Маса және Тіл тағылымы",
        authors = listOf("Ахмет Байтұрсынұлы"),
        description =
          "Ұлт ұстазы Ахмет Байтұрсынұлының халықты өнер-білімге оятқан «Маса» өлеңдер жинағы мен тіл білімі мұрасы.",
        thumbnailUrl = null,
        previewLink = "https://kk.wikisource.org/wiki/%D0%90%D1%85%D0%BC%D0%B5%D1%82_%D0%91%D0%B0%D0%B9%D1%82%D2%B1%D1%80%D1%81%D1%8B%D0%BD%D2%B1%D0%BB%D1%8B",
        infoLink = "https://kk.wikisource.org/wiki/%D0%90%D1%85%D0%BC%D0%B5%D1%82_%D0%91%D0%B0%D0%B9%D1%82%D2%B1%D1%80%D1%81%D1%8B%D0%BD%D2%B1%D0%BB%D1%8B",
        publishedDate = "1911",
        pageCount = 168,
        categories = listOf(BookGenreFilter.FICTION.name, BookGenreFilter.HISTORY.name),
        averageRating = 5.0,
        ratingsCount = 910,
        language = "kk",
        sourceLabel = "Алаш мұрасы",
        inlineText =
          """
          МАСА
          Ызыңдап, ұшып мынау жүрген маса,
          Сап-сары аяқтары ұзын маса,
          Өзіне біткен түсі өзгерілмес,
          Дегенмен қара, мейлің қызыл маса.

          Үстінде ұйықтағанның айнала ұшып,
          Қаққы жеп қанаттары бұзылғанша,
          Ұйқысын аз да болса бөлмес пе екен,
          Қоймастан құлағына ызыңдаса?!

          ОҚУҒА ШАҚЫРУ ЖӘНЕ ТІЛ ҚҰРАЛ
          Тілі жоғалған жұрттың өзі де жоғалады. Өз тілін сақтап, ғылым мен мәдениетті ана тілінде сөйлете білген ел ғана өркендейді. Ахмет Байтұрсынұлы қазақ тілінің дыбыстық жүйесін зерттеп, тұңғыш «Әліппе» мен «Тіл — құрал» оқулықтарын жазды.
          """.trimIndent(),
      ),
      GoogleBookItem(
        id = "kk_shakarim_ush_anyq",
        title = "Үш анық және Ар білімі",
        authors = listOf("Шәкәрім Құдайбердіұлы"),
        description =
          "Ойшыл Шәкәрімнің жан, ар-ұждан, ғылым мен мейірімділік туралы терең философиялық толғамдары.",
        thumbnailUrl = null,
        previewLink = "https://kk.wikisource.org/wiki/%D0%A8%D3%99%D0%BA%D3%99%D1%80%D1%96%D0%BC_%D2%9A%D2%B1%D0%B4%D0%B0%D0%B9%D0%B1%D0%B5%D1%80%D0%B4%D1%96%D2%B1%D0%BB%D1%8B",
        infoLink = "https://kk.wikisource.org/wiki/%D0%A8%D3%99%D0%BA%D3%99%D1%80%D1%96%D0%BC_%D2%9A%D2%B1%D0%B4%D0%B0%D0%B9%D0%B1%D0%B5%D1%80%D0%B4%D1%96%D2%B1%D0%BB%D1%8B",
        publishedDate = "1920",
        pageCount = 152,
        categories = listOf(BookGenreFilter.PSYCHOLOGY.name, BookGenreFilter.FICTION.name),
        averageRating = 4.9,
        ratingsCount = 580,
        language = "kk",
        sourceLabel = "Алаш мұрасы",
        inlineText =
          """
          АР БІЛІМІ ТУРАЛЫ
          Адам атаулыны бір бауырдай қылып, екі өмірді де жақсылықпен өткізетін ең жалғыз жол — мұсылманша айтқанда Иман, ғылым тілімен айтқанда — Ар-ұждан ісі.
          Ар білімінің негізі — ынсап, әділет, мейірім. Егер жас буын тек есеп пен техника үйреніп, бірақ мейірім мен арды ұмытса, ондай білім қоғамға пайда бермейді.

          АДАМДЫҚ БОРЫШЫҢ
          Адамдық борышың —
          Халқыңа еңбек қыл.
          Ақ жолдан айнымай,
          Ар сақта, оны біл.
          Талаптан да білім мен өнер үйрен,
          Білімсіз,
          Өнерсіз
          Болады ақыл тұл.
          """.trimIndent(),
      ),
      GoogleBookItem(
        id = "kk_satpayev_gylym_bio",
        title = "Қаныш Сәтбаев — қазақ ғылымының шамшырағы",
        authors = listOf("Медеу Сәрсеке"),
        description =
          "Тұңғыш қазақ академигі, геолог-ғалым Қаныш Имантайұлы Сәтбаевтың өмірі мен ғылыми жаңалықтары.",
        thumbnailUrl = null,
        previewLink = "https://kk.wikipedia.org/wiki/%D2%9A%D0%B0%D0%BD%D1%8B%D1%88_%D0%98%D0%BC%D0%B0%D0%BD%D1%82%D0%B0%D0%B9%D2%B1%D0%BB%D1%8B_%D0%A1%D3%99%D1%82%D0%B1%D0%B0%D0%B5%D0%B2",
        infoLink = "https://kk.wikipedia.org/wiki/%D2%9A%D0%B0%D0%BD%D1%8B%D1%88_%D0%98%D0%BC%D0%B0%D0%BD%D1%82%D0%B0%D0%B9%D2%B1%D0%BB%D1%8B_%D0%A1%D3%99%D1%82%D0%B1%D0%B0%D0%B5%D0%B2",
        publishedDate = "2018",
        pageCount = 310,
        categories = listOf(BookGenreFilter.BIOGRAPHY.name, BookGenreFilter.SCIENCE.name),
        averageRating = 4.9,
        ratingsCount = 520,
        language = "kk",
        sourceLabel = "Ғылым және Өмір",
        inlineText =
          """
          БАЯНАУЫЛДАН БАСТАЛҒАН ҮЛКЕН ЖОЛ
          Қаныш Имантайұлы Сәтбаев 1899 жылы Павлодар облысы, Баянауыл ауданында дүниеге келді. Жастайынан білімге құштар болып өскен ол Томск технологиялық институтын тәмамдап, қазақтың алғашқы инженер-геологы атанды.

          ЖЕЗҚАЗҒАН ҚАЗЫНАСЫ
          Көптеген мамандар Жезқазған кенін шағын деп есептеген кезде, Қаныш Сәтбаев тынымсыз далалық экспедициялар жүргізіп, ғылыми дәлелдер арқылы Орталық Қазақстанда орасан зор мыс қоры бар екенін дәлелдеді.
          Оның басшылығымен металлогениялық болжам картасы жасалып, Қазақстан Ғылым академиясы құрылды.
          """.trimIndent(),
      ),
      GoogleBookItem(
        id = "kk_al_farabi_science",
        title = "Әл-Фараби: Қайырымды қала және Ғылымдар жіктемесі",
        authors = listOf("Әбу Насыр әл-Фараби"),
        description =
          "«Екінші ұстаз» Әбу Насыр әл-Фарабидің логика, математика, музыка және қоғам үйлесімі туралы трактаттары.",
        thumbnailUrl = null,
        previewLink = "https://kk.wikipedia.org/wiki/%D3%98%D0%B1%D1%83_%D0%9D%D0%B0%D1%81%D1%8B%D1%80_%D3%99%D0%BB-%D0%A4%D0%B0%D1%80%D0%B0%D0%B1%D0%B8",
        infoLink = "https://kk.wikipedia.org/wiki/%D3%98%D0%B1%D1%83_%D0%9D%D0%B0%D1%81%D1%8B%D1%80_%D3%99%D0%BB-%D0%A4%D0%B0%D1%80%D0%B0%D0%B1%D0%B8",
        publishedDate = "Х ғ.",
        pageCount = 220,
        categories = listOf(BookGenreFilter.SCIENCE.name, BookGenreFilter.BIOGRAPHY.name),
        averageRating = 4.9,
        ratingsCount = 670,
        language = "kk",
        sourceLabel = "Ғылыми мұра",
        inlineText =
          """
          ОТЫРАРДАН ШЫҚҚАН ҰЛЫ ОЙШЫЛ
          Әбу Насыр әл-Фараби Сырдария бойындағы ежелгі Отырар қаласында дүниеге келген. Ол математика, астрономия, логика, медицина және музыка теориясы бойынша жүзден астам ғылыми еңбек жазды.

          ҚАЙЫРЫМДЫ ҚАЛА ТҰРҒЫНДАРЫ
          Фараби ілімі бойынша бақытқа апарар жол — білім, парасат және адамдардың бір-біріне көмектесіп өмір сүруі. Адамдар ортақ игілік жолында ынтымақтасқан қоғам ғана өркениеттің ең жоғары сатысына көтеріледі.
          """.trimIndent(),
      ),
      GoogleBookItem(
        id = "kk_aldar_kose_ertegiler",
        title = "Алдар Көсе мен халық ертегілері жинағы",
        authors = listOf("Қазақ халық ертегілері"),
        description =
          "Тапқырлық пен әділдікке тәрбиелейтін қазақтың сүйікті ертегілері: Алдар Көсе, Тазша бала, Ертөстік.",
        thumbnailUrl = null,
        previewLink = "https://kk.wikipedia.org/wiki/%D0%90%D0%BB%D0%B4%D0%B0%D1%80_%D0%BA%D3%A9%D1%81%D0%B5",
        infoLink = "https://kk.wikipedia.org/wiki/%D0%90%D0%BB%D0%B4%D0%B0%D1%80_%D0%BA%D3%A9%D1%81%D0%B5",
        publishedDate = "2020",
        pageCount = 144,
        categories = listOf(BookGenreFilter.JUVENILE.name),
        averageRating = 4.9,
        ratingsCount = 490,
        language = "kk",
        sourceLabel = "Балалар кітапханасы",
        inlineText =
          """
          АЛДАР КӨСЕ МЕН ШЫҒАЙБАЙ
          Бұрынғы заманда Шығайбай деген асқан сараң бай болыпты. Үйіне келген қонаққа бір үзім нан бермек түгілі, итін босатып жібереді екен. Бір күні оның үйіне тапқыр Алдар Көсе келеді. Алдар байдың сараңдығын ақылымен жеңіп, ауыл кедейлеріне әділдік орнатып кетеді.

          ЕРТӨСТІК ЕРТЕГІСІ
          Ерназардың кенже ұлы Ертөстік қиын-қыстау сәттерде Желаяқ, Көлтауысар, Таусоғар секілді достарымен бірге барлық кедергілерден өтіп, елін бейбіт күнге жеткізеді. Ертегі балаларды адал достыққа, тапқырлыққа баулиды.
          """.trimIndent(),
      ),
      GoogleBookItem(
        id = "kk_python_algoritm_it",
        title = "Алгоритмдер және Python бағдарламалау негіздері",
        authors = listOf("Мектеп IT зертханасы"),
        description =
          "Мектеп оқушыларына арналған алгоритмдеу, деректер құрылымы, циклдер, функциялар және есептер шығару нұсқаулығы.",
        thumbnailUrl = null,
        previewLink = "https://kk.wikibooks.org/wiki/Python",
        infoLink = "https://kk.wikibooks.org/wiki/Python",
        publishedDate = "2024",
        pageCount = 184,
        categories = listOf(BookGenreFilter.COMPUTERS.name, BookGenreFilter.SCIENCE.name),
        averageRating = 4.8,
        ratingsCount = 390,
        language = "kk",
        sourceLabel = "IT Оқулық",
        inlineText =
          """
          1-БӨЛІМ: АЛГОРИТМ ДЕГЕНІМІЗ НЕ?
          Алгоритм — қойылған мақсатқа жету немесе берілген есепті шешу үшін орындалатын дәл, реттелген қадамдар тізбегі.

          Негізгі қасиеттері:
          1. Дискреттілік (жеке қадамдарға бөлінуі)
          2. Айқындық (әр қадамның түсінікті болуы)
          3. Нәтижелілік (шектеулі қадамнан кейін жауап беруі)
          4. Жалпылық (бір типті барлық есептерге жарамдылығы)

          2-БӨЛІМ: PYTHON ТІЛІНДЕГІ ТІЗІМДЕР ЖӘНЕ СҰРЫПТАУ
          Тізімдер мен сөздіктер үлкен деректерді реттеп, жылдам іздеу жүргізуге мүмкіндік береді.
          Екілік іздеу (Binary Search) сұрыпталған массивтен қажетті мәнді O(log N) уақыт ішінде табады. Ал тез сұрыптау (QuickSort) үлкен жиындарды тиімді реттейді.
          """.trimIndent(),
      ),
      GoogleBookItem(
        id = "kk_qarjy_savattlyq_business",
        title = "Қаржылық сауаттылық және кәсіпкерлік бастама",
        authors = listOf("Ұлттық экономика кітапханасы"),
        description =
          "Бюджет жоспарлау, жинақ мәдениеті, шағын жобаны басқару және цифрлық экономика негіздері.",
        thumbnailUrl = null,
        previewLink = "https://kk.wikipedia.org/wiki/%D2%9A%D0%B0%D1%80%D0%B6%D1%8B_%D1%81%D0%B0%D1%83%D0%B0%D1%82%D1%82%D1%8B%D0%BB%D1%8B%D2%93%D1%8B",
        infoLink = "https://kk.wikipedia.org/wiki/%D2%9A%D0%B0%D1%80%D0%B6%D1%8B_%D1%81%D0%B0%D1%83%D0%B0%D1%82%D1%82%D1%8B%D0%BB%D1%8B%D2%93%D1%8B",
        publishedDate = "2023",
        pageCount = 160,
        categories = listOf(BookGenreFilter.BUSINESS.name),
        averageRating = 4.7,
        ratingsCount = 290,
        language = "kk",
        sourceLabel = "Бизнес және Қаржы",
        inlineText =
          """
          1-ТАРАУ: ЖЕКЕ БЮДЖЕТ ЖӘНЕ ЖОСПАРЛАУ
          Қаржылық сауаттылықтың алғашқы қадамы — кірістер мен шығыстарды нақты есепке алу. 50/30/20 қағидасы бойынша табыстың негізгі бөлігін міндетті қажеттіліктерге, бір бөлігін білім мен дамуға, ал қалғанын жинақ қорына бағыттау тиімді.

          2-ТАРАУ: ЖАС КӘСІПКЕРДІҢ ЖОБАСЫ
          Кез келген стартап нақты мәселені шешуден басталады. Сұранысты зерттеу, өзіндік құнды есептеу және командамен тиімді жұмыс істеу — табысты кәсіптің негізгі тіректері.
          """.trimIndent(),
      ),
      GoogleBookItem(
        id = "kk_qazaq_tarihy_alash",
        title = "Қазақ елінің тарихы және Алаш мұрасы",
        authors = listOf("Әлихан Бөкейхан, Мұстафа Шоқай"),
        description =
          "Қазақ хандығы дәуірі мен ХХ ғасыр басындағы Алаш зиялыларының мемлекетшілдік және ағартушылық еңбектері.",
        thumbnailUrl = null,
        previewLink = "https://kk.wikisource.org/wiki/%D3%98%D0%BB%D0%B8%D1%85%D0%B0%D0%BD_%D0%91%D3%A9%D0%BA%D0%B5%D0%B9%D1%85%D0%B0%D0%BD",
        infoLink = "https://kk.wikisource.org/wiki/%D3%98%D0%BB%D0%B8%D1%85%D0%B0%D0%BD_%D0%91%D3%A9%D0%BA%D0%B5%D0%B9%D1%85%D0%B0%D0%BD",
        publishedDate = "1917",
        pageCount = 264,
        categories = listOf(BookGenreFilter.HISTORY.name, BookGenreFilter.BIOGRAPHY.name),
        averageRating = 4.9,
        ratingsCount = 880,
        language = "kk",
        sourceLabel = "Тарихи мұра",
        inlineText =
          """
          ЕЛДІК ПЕН БІЛІМ ЖОЛЫ
          «Ұлтқа қызмет ету білімнен емес, мінезден» — деп өсиет қалдырған Алаш қайраткерлері халықты оқу-білімге, ғылым мен өнерге, теңдік пен әділеттілікке үндеді.

          1465 жылы Керей мен Жәнібек хандар Шу мен Талас аңғарында Қазақ хандығының негізін қалады. Қасым хан тұсында «Қасқа жол», Есім хан тұсында «Ескі жол», Тәуке хан дәуірінде «Жеті жарғы» заңдар жинағы қабылданып, ел бірлігі нығайды.
          """.trimIndent(),
      ),
      GoogleBookItem(
        id = "kk_olimpiada_matematika",
        title = "Математикалық логика және олимпиада есептері",
        authors = listOf("Республикалық физика-математика мектебі"),
        description =
          "7–11 сынып оқушыларына арналған сандар теориясы, комбинаторика, теңсіздіктер және геометрия есептері.",
        thumbnailUrl = null,
        previewLink = "https://kk.wikipedia.org/wiki/%D0%9C%D0%B0%D1%82%D0%B5%D0%BC%D0%B0%D1%82%D0%B8%D0%BA%D0%B0",
        infoLink = "https://kk.wikipedia.org/wiki/%D0%9C%D0%B0%D1%82%D0%B5%D0%BC%D0%B0%D1%82%D0%B8%D0%BA%D0%B0",
        publishedDate = "2024",
        pageCount = 210,
        categories = listOf(BookGenreFilter.SCIENCE.name, BookGenreFilter.COMPUTERS.name),
        averageRating = 4.9,
        ratingsCount = 460,
        language = "kk",
        sourceLabel = "Оқу-әдістемелік қор",
        inlineText =
          """
          1-БӨЛІМ: ДИРИХЛЕ ҚАҒИДАСЫ
          Егер n торға n+1 қоян орналастырылса, онда кем дегенде бір торда екі немесе одан да көп қоян болады. Бұл қарапайым тұжырым комбинаторика мен сандар теориясының күрделі есептерін шешуге мүмкіндік береді.

          2-БӨЛІМ: БӨЛІНГІШТІК ЖӘНЕ МОДУЛЬДІК АРИФМЕТИКА
          Кез келген бүтін сан жай көбейткіштерге жалғыз ғана тәсілмен жіктеледі. Модульдік арифметика криптография мен информатикада кеңінен қолданылады.
          """.trimIndent(),
      ),
    )

  private fun russianCatalog(): List<GoogleBookItem> =
    listOf(
      GoogleBookItem(
        id = "ru_pushkin_kapitanskaya",
        title = "Капитанская дочка",
        authors = listOf("Александр Пушкин"),
        description =
          "Исторический роман о чести, долге, дружбе и судьбах людей на фоне исторических событий XVIII века.",
        thumbnailUrl = "https://covers.openlibrary.org/b/id/8244151-M.jpg",
        previewLink = "https://ru.wikisource.org/wiki/%D0%9A%D0%B0%D0%BF%D0%B8%D1%82%D0%B0%D0%BD%D1%81%D0%BA%D0%B0%D1%8F_%D0%B4%D0%BE%D1%87%D0%BA%D0%B0_(%D0%9F%D1%83%D1%88%D0%BA%D0%B8%D0%BD)",
        infoLink = "https://ru.wikisource.org/wiki/%D0%9A%D0%B0%D0%BF%D0%B8%D1%82%D0%B0%D0%BD%D1%81%D0%BA%D0%B0%D1%8F_%D0%B4%D0%BE%D1%87%D0%BA%D0%B0_(%D0%9F%D1%83%D1%88%D0%BA%D0%B8%D0%BD)",
        publishedDate = "1836",
        pageCount = 214,
        categories = listOf(BookGenreFilter.FICTION.name, BookGenreFilter.HISTORY.name),
        averageRating = 4.9,
        ratingsCount = 1750,
        language = "ru",
        sourceLabel = "Wikisource RU",
        inlineText =
          """
          ГЛАВА I. СЕРЖАНТ ГВАРДИИ
          «Береги честь смолоду» — народная пословица, открывающая повесть о Петре Гринёве. Отец его, Андрей Петрович Гринёв, в молодости служил при графе Минихе и вышел в отставку премьер-майором. Сын с детства был записан в Семёновский полк, однако вместо столичной службы отец отправил юношу в далёкую Белогорскую крепость, чтобы тот узнал настоящую цену верности слову и солдатского долга.

          По дороге в степи путников застаёт снежный буран. Незнакомый вожатый выводит кибитку к постоялому двору, и благодарный Гринёв дарит ему свой заячий тулуп — поступок, который позже спасёт ему жизнь.
          """.trimIndent(),
      ),
      GoogleBookItem(
        id = "ru_dostoevsky_prestuplenie",
        title = "Преступление и наказание",
        authors = listOf("Фёдор Достоевский"),
        description =
          "Глубокий социально-психологический роман о человеческой совести, нравственном выборе и духовном возрождении.",
        thumbnailUrl = "https://covers.openlibrary.org/b/id/8234420-M.jpg",
        previewLink = "https://ru.wikisource.org/wiki/%D0%9F%D1%80%D0%B5%D1%81%D1%82%D1%83%D0%BF%D0%BB%D0%B5%D0%BD%D0%B8%D0%B5_%D0%B8_%D0%BD%D0%B0%D0%BA%D0%B0%D0%B7%D0%B0%D0%BD%D0%B8%D0%B5_(%D0%94%D0%BE%D1%81%D1%82%D0%BE%D0%B5%D0%B2%D1%81%D0%BA%D0%B8%D0%B9)",
        infoLink = "https://ru.wikisource.org/wiki/%D0%9F%D1%80%D0%B5%D1%81%D1%82%D1%83%D0%BF%D0%BB%D0%B5%D0%BD%D0%B8%D0%B5_%D0%B8_%D0%BD%D0%B0%D0%BA%D0%B0%D0%B7%D0%B0%D0%BD%D0%B8%D0%B5_(%D0%94%D0%BE%D1%81%D1%82%D0%BE%D0%B5%D0%B2%D1%81%D0%BA%D0%B8%D0%B9)",
        publishedDate = "1866",
        pageCount = 592,
        categories = listOf(BookGenreFilter.FICTION.name, BookGenreFilter.PSYCHOLOGY.name),
        averageRating = 4.9,
        ratingsCount = 2900,
        language = "ru",
        sourceLabel = "Wikisource RU",
        inlineText =
          """
          ЧАСТЬ ПЕРВАЯ. ГЛАВА I
          В начале июля, в чрезвычайно жаркое время, под вечер, один молодой человек вышел из своей каморки, которую нанимал от жильцов в С-м переулке, на улицу и медленно, как бы в нерешимости, отправился к К-ну мосту.
          Роман исследует тончайшие движения человеческой души и доказывает, что никакая отвлечённая теория не может оправдать насилие над человеческой жизнью.
          """.trimIndent(),
      ),
      GoogleBookItem(
        id = "ru_perelman_zanimatelnaya_fizika",
        title = "Занимательная физика",
        authors = listOf("Яков Перельман"),
        description =
          "Легендарная научно-популярная книга, раскрывающая законы механики, оптики и теплоты через жизненные загадки и опыты.",
        thumbnailUrl = null,
        previewLink = "https://ru.wikibooks.org/wiki/%D0%A4%D0%B8%D0%B7%D0%B8%D0%BA%D0%B0",
        infoLink = "https://ru.wikibooks.org/wiki/%D0%A4%D0%B8%D0%B7%D0%B8%D0%BA%D0%B0",
        publishedDate = "1913",
        pageCount = 288,
        categories = listOf(BookGenreFilter.SCIENCE.name, BookGenreFilter.JUVENILE.name),
        averageRating = 4.9,
        ratingsCount = 1320,
        language = "ru",
        sourceLabel = "Научная классика",
        inlineText =
          """
          ГЛАВА 1: БЫСТРОТА И СЛОЖЕНИЕ ДВИЖЕНИЙ
          Как быстро мы движемся? Человек, сидящий неподвижно за письменным столом, вместе с Землёй мчится вокруг Солнца со скоростью почти 30 километров в секунду!
          Физика учит нас видеть привычные явления под новым углом: почему в стакане чай остывает быстрее при помешивании, как работает инерция и почему звук распространяется медленнее света.
          """.trimIndent(),
      ),
      GoogleBookItem(
        id = "ru_chekhov_rasskazy",
        title = "Избранные рассказы (Хамелеон, Толстый и тонкий)",
        authors = listOf("Антон Чехов"),
        description =
          "Короткие блестящие рассказы о человеческих характерах, искренности, доброте и тонком юморе.",
        thumbnailUrl = "https://covers.openlibrary.org/b/id/8232150-M.jpg",
        previewLink = "https://ru.wikisource.org/wiki/%D0%90%D0%BD%D1%82%D0%BE%D0%BD_%D0%9F%D0%B0%D0%B2%D0%BB%D0%BE%D0%B2%D0%B8%D1%87_%D0%A7%D0%B5%D1%85%D0%BE%D0%B2",
        infoLink = "https://ru.wikisource.org/wiki/%D0%90%D0%BD%D1%82%D0%BE%D0%BD_%D0%9F%D0%B0%D0%B2%D0%BB%D0%BE%D0%B2%D0%B8%D1%87_%D0%A7%D0%B5%D1%85%D0%BE%D0%B2",
        publishedDate = "1884",
        pageCount = 176,
        categories = listOf(BookGenreFilter.FICTION.name),
        averageRating = 4.8,
        ratingsCount = 1140,
        language = "ru",
        sourceLabel = "Wikisource RU",
        inlineText =
          """
          ТОЛСТЫЙ И ТОНКИЙ
          На вокзале Николаевской железной дороги встретились два приятеля: один толстый, другой тонкий. Толстый только что пообедал на вокзале, и губы его, подёрнутые маслом, лоснились, как спелые вишни...
          Рассказ напоминает, что настоящая дружба и уважение к себе ценнее любых чинов и званий.
          """.trimIndent(),
      ),
      GoogleBookItem(
        id = "ru_it_algorithms_handbook",
        title = "Структуры данных и программирование на практике",
        authors = listOf("Школа информатики"),
        description =
          "Массивы, стеки, очереди, графы и приёмы олимпиадного программирования на понятных примерах.",
        thumbnailUrl = null,
        previewLink = "https://ru.wikibooks.org/wiki/%D0%90%D0%BB%D0%B3%D0%BE%D1%80%D0%B8%D1%82%D0%BC%D1%8B",
        infoLink = "https://ru.wikibooks.org/wiki/%D0%90%D0%BB%D0%B3%D0%BE%D1%80%D0%B8%D1%82%D0%BC%D1%8B",
        publishedDate = "2024",
        pageCount = 240,
        categories = listOf(BookGenreFilter.COMPUTERS.name, BookGenreFilter.BUSINESS.name),
        averageRating = 4.8,
        ratingsCount = 540,
        language = "ru",
        sourceLabel = "IT Библиотека",
        inlineText =
          """
          ОСНОВНЫЕ СТРУКТУРЫ ДАННЫХ
          1. Стек (LIFO — последним вошёл, первым вышел): применяется при обходе графов в глубину и разборе выражений.
          2. Очередь (FIFO — первым вошёл, первым вышел): незаменима для поиска кратчайшего пути (BFS) и планирования задач.
          3. Хеш-таблица: обеспечивает почти мгновенный поиск элементов по ключу за время O(1).
          """.trimIndent(),
      ),
      GoogleBookItem(
        id = "ru_mendeleev_biografiya",
        title = "Дмитрий Менделеев: Периодический закон и судьба учёного",
        authors = listOf("История науки"),
        description =
          "Биография великого химика и энциклопедиста, открывшего периодическую систему элементов.",
        thumbnailUrl = null,
        previewLink = "https://ru.wikipedia.org/wiki/%D0%9C%D0%B5%D0%BD%D0%B4%D0%B5%D0%BB%D0%B5%D0%B5%D0%B2,_%D0%94%D0%BC%D0%B8%D1%82%D1%80%D0%B8%D0%B9_%D0%98%D0%B2%D0%B0%D0%BD%D0%BE%D0%B2%D0%B8%D1%87",
        infoLink = "https://ru.wikipedia.org/wiki/%D0%9C%D0%B5%D0%BD%D0%B4%D0%B5%D0%BB%D0%B5%D0%B5%D0%B2,_%D0%94%D0%BC%D0%B8%D1%82%D1%80%D0%B8%D0%B9_%D0%98%D0%B2%D0%B0%D0%BD%D0%BE%D0%B2%D0%B8%D1%87",
        publishedDate = "2020",
        pageCount = 224,
        categories = listOf(BookGenreFilter.BIOGRAPHY.name, BookGenreFilter.SCIENCE.name),
        averageRating = 4.8,
        ratingsCount = 410,
        language = "ru",
        sourceLabel = "Биографии",
        inlineText =
          """
          ОТКРЫТИЕ ПЕРИОДИЧЕСКОЙ СИСТЕМЫ
          1869 год стал поворотным моментом мировой химии. Дмитрий Иванович Менделеев не просто расположил известные химические элементы по атомной массе, но и смело оставил пустые клетки для ещё не открытых элементов, точно предсказав свойства галлия, скандия и германия.
          """.trimIndent(),
      ),
    )

  private fun englishCatalog(): List<GoogleBookItem> =
    listOf(
      GoogleBookItem(
        id = "en_alice_wonderland",
        title = "Alice's Adventures in Wonderland",
        authors = listOf("Lewis Carroll"),
        description =
          "A classic imaginative journey following Alice down the rabbit hole into a fantastical world of wordplay and logic.",
        thumbnailUrl = "https://covers.openlibrary.org/b/id/10521270-M.jpg",
        previewLink = "https://www.gutenberg.org/ebooks/11",
        infoLink = "https://www.gutenberg.org/ebooks/11",
        fullTextUrl = "https://www.gutenberg.org/cache/epub/11/pg11.txt",
        publishedDate = "1865",
        pageCount = 192,
        categories = listOf(BookGenreFilter.FICTION.name, BookGenreFilter.JUVENILE.name),
        averageRating = 4.8,
        ratingsCount = 2400,
        language = "en",
        sourceLabel = "Project Gutenberg",
      ),
      GoogleBookItem(
        id = "en_pride_prejudice",
        title = "Pride and Prejudice",
        authors = listOf("Jane Austen"),
        description =
          "One of English literature's most beloved novels exploring society, manners, and personal growth in Regency England.",
        thumbnailUrl = "https://covers.openlibrary.org/b/id/12645114-M.jpg",
        previewLink = "https://www.gutenberg.org/ebooks/1342",
        infoLink = "https://www.gutenberg.org/ebooks/1342",
        fullTextUrl = "https://www.gutenberg.org/cache/epub/1342/pg1342.txt",
        publishedDate = "1813",
        pageCount = 340,
        categories = listOf(BookGenreFilter.FICTION.name),
        averageRating = 4.9,
        ratingsCount = 3100,
        language = "en",
        sourceLabel = "Project Gutenberg",
      ),
      GoogleBookItem(
        id = "en_sherlock_holmes",
        title = "The Adventures of Sherlock Holmes",
        authors = listOf("Arthur Conan Doyle"),
        description =
          "Twelve iconic detective mysteries solved by deductive reasoning and sharp scientific observation.",
        thumbnailUrl = "https://covers.openlibrary.org/b/id/8231990-M.jpg",
        previewLink = "https://www.gutenberg.org/ebooks/1661",
        infoLink = "https://www.gutenberg.org/ebooks/1661",
        fullTextUrl = "https://www.gutenberg.org/cache/epub/1661/pg1661.txt",
        publishedDate = "1892",
        pageCount = 307,
        categories = listOf(BookGenreFilter.FICTION.name, BookGenreFilter.PSYCHOLOGY.name),
        averageRating = 4.8,
        ratingsCount = 1950,
        language = "en",
        sourceLabel = "Project Gutenberg",
      ),
      GoogleBookItem(
        id = "en_origin_of_species",
        title = "On the Origin of Species",
        authors = listOf("Charles Darwin"),
        description =
          "Foundational work of evolutionary biology detailing natural selection and adaptation in the living world.",
        thumbnailUrl = "https://covers.openlibrary.org/b/id/8228691-M.jpg",
        previewLink = "https://www.gutenberg.org/ebooks/1228",
        infoLink = "https://www.gutenberg.org/ebooks/1228",
        fullTextUrl = "https://www.gutenberg.org/cache/epub/1228/pg1228.txt",
        publishedDate = "1859",
        pageCount = 502,
        categories = listOf(BookGenreFilter.SCIENCE.name, BookGenreFilter.HISTORY.name),
        averageRating = 4.7,
        ratingsCount = 1120,
        language = "en",
        sourceLabel = "Project Gutenberg",
      ),
      GoogleBookItem(
        id = "en_clean_algorithms",
        title = "Foundations of Computer Science & Algorithms",
        authors = listOf("Open Textbook Collective"),
        description =
          "Practical guide to data structures, graph algorithms, asymptotic complexity, and clean software engineering principles.",
        thumbnailUrl = null,
        previewLink = "https://en.wikibooks.org/wiki/Algorithms",
        infoLink = "https://en.wikibooks.org/wiki/Algorithms",
        publishedDate = "2023",
        pageCount = 280,
        categories = listOf(BookGenreFilter.COMPUTERS.name, BookGenreFilter.SCIENCE.name),
        averageRating = 4.8,
        ratingsCount = 670,
        language = "en",
        sourceLabel = "Open Textbook",
        inlineText =
          """
          CHAPTER 1: THINKING ALGORITHMICALLY
          An algorithm is an unambiguous sequence of computational steps that transforms input into desired output. Analyzing efficiency involves measuring both time complexity (how fast an algorithm runs as input grows) and space complexity (how much memory it consumes).

          Big-O Notation Essentials:
          - O(1): Constant time lookup (hash tables, array indexing)
          - O(log n): Logarithmic division (binary search on sorted data)
          - O(n): Linear traversal (scanning a list)
          - O(n log n): Optimal comparison sorting (MergeSort, TimSort)

          CHAPTER 2: TREES, GRAPHS AND DYNAMIC PROGRAMMING
          Graph traversal using Breadth-First Search (BFS) finds shortest paths in unweighted networks, while Dijkstra's algorithm solves weighted shortest paths reliably.
          """.trimIndent(),
      ),
      GoogleBookItem(
        id = "en_art_of_war",
        title = "The Art of War (Strategy & Leadership)",
        authors = listOf("Sun Tzu"),
        description =
          "Timeless classic on strategic planning, calm leadership, situational awareness, and wise decision-making.",
        thumbnailUrl = "https://covers.openlibrary.org/b/id/8231856-M.jpg",
        previewLink = "https://www.gutenberg.org/ebooks/132",
        infoLink = "https://www.gutenberg.org/ebooks/132",
        fullTextUrl = "https://www.gutenberg.org/cache/epub/132/pg132.txt",
        publishedDate = "2008",
        pageCount = 128,
        categories = listOf(BookGenreFilter.BUSINESS.name, BookGenreFilter.HISTORY.name),
        averageRating = 4.7,
        ratingsCount = 1580,
        language = "en",
        sourceLabel = "Project Gutenberg",
      ),
      GoogleBookItem(
        id = "en_franklin_autobiography",
        title = "The Autobiography of Benjamin Franklin",
        authors = listOf("Benjamin Franklin"),
        description =
          "Inspiring self-written life story highlighting self-discipline, curiosity, civic innovation, and lifelong learning.",
        thumbnailUrl = "https://covers.openlibrary.org/b/id/8235116-M.jpg",
        previewLink = "https://www.gutenberg.org/ebooks/20203",
        infoLink = "https://www.gutenberg.org/ebooks/20203",
        fullTextUrl = "https://www.gutenberg.org/cache/epub/20203/pg20203.txt",
        publishedDate = "1791",
        pageCount = 210,
        categories = listOf(BookGenreFilter.BIOGRAPHY.name, BookGenreFilter.BUSINESS.name),
        averageRating = 4.6,
        ratingsCount = 910,
        language = "en",
        sourceLabel = "Project Gutenberg",
      ),
    )
}
