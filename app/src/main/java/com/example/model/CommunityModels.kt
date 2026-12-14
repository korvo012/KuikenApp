package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserRegistration(
  @DocumentId val id: String = "",
  val userId: String = "",
  val fullName: String = "",
  val login: String = "",
  val phone: String = "",
  val email: String = "",
  val passwordHash: String = "",
  val roleLabel: String = "",
  val areaName: String = "",
  val latitude: Double = KuikenGeoDefaults.SCHOOL_LAT,
  val longitude: Double = KuikenGeoDefaults.SCHOOL_LNG,
  val birthDate: String = "",
  val gender: String = "",
  val schoolClass: String = "",
  val teachingSubject: String = "",
  val iin: String = "",
  val experienceYears: String = "",
  val linkedTeacherId: Int? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserDirectoryEntry(
  @DocumentId val id: String = "",
  val userId: String = "",
  val fullName: String = "",
  val login: String = "",
  val phone: String = "",
  val email: String = "",
  val roleLabel: String = "",
  val areaName: String = "",
  val schoolCode: String = KuikenGeoDefaults.SCHOOL_CODE,
  val authMethod: String = "google",
  val birthDate: String = "",
  val gender: String = "",
  val schoolClass: String = "",
  val teachingSubject: String = "",
  val iin: String = "",
  val experienceYears: String = "",
  val linkedTeacherId: Int? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class RegistrationFormInput(
  val fullName: String,
  val login: String,
  val phone: String,
  val email: String,
  val rawPassword: String,
  val roleLabel: String,
  val areaName: String,
  val latitude: Double,
  val longitude: Double,
  val birthDate: String = "",
  val gender: String = "",
  val schoolClass: String = "",
  val teachingSubject: String = "",
  val iin: String = "",
  val experienceYears: String = "",
)

@Keep
@IgnoreExtraProperties
data class MapPin(
  @DocumentId val id: String = "",
  val userId: String = "",
  val fullName: String = "",
  val login: String = "",
  val roleLabel: String = "",
  val areaName: String = "",
  val schoolCode: String = "kuiken_2010",
  val visibleOnMap: Boolean = true,
  val latitude: Double = KuikenGeoDefaults.SCHOOL_LAT,
  val longitude: Double = KuikenGeoDefaults.SCHOOL_LNG,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class NewsLike(
  @DocumentId val id: String = "",
  val userId: String = "",
  val newsId: String = "",
  val schoolCode: String = KuikenGeoDefaults.SCHOOL_CODE,
  val authorName: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class NewsComment(
  @DocumentId val id: String = "",
  val newsId: String = "",
  val userId: String = "",
  val schoolCode: String = KuikenGeoDefaults.SCHOOL_CODE,
  val authorName: String = "",
  val authorRole: String = "",
  val text: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class NewsSocialSummary(
  val likeCount: Int = 0,
  val likedByMe: Boolean = false,
  val likedByNames: List<String> = emptyList(),
  val comments: List<NewsComment> = emptyList(),
)

data class BeyneuAreaPreset(
  val id: String,
  val label: LocalizedText,
  val latitude: Double,
  val longitude: Double,
)

object KuikenGeoDefaults {
  const val SCHOOL_LAT = 45.305234
  const val SCHOOL_LNG = 55.169442
  const val SCHOOL_CODE = "kuiken_2010"
  const val ADMIN_EMAIL = "zhulaeva.arukhan@mangystauedu.kz"

  val beyneuAreas =
    listOf(
      BeyneuAreaPreset(
        id = "shagyrly",
        label = LocalizedText(kk = "Шағырлы көшесі (Мектеп маңы)", ru = "Ул. Шагырлы (Возле школы)"),
        latitude = 45.305234,
        longitude = 55.169442,
      ),
      BeyneuAreaPreset(
        id = "center",
        label = LocalizedText(kk = "Бейнеу орталығы", ru = "Центр Бейнеу"),
        latitude = 45.3167,
        longitude = 55.2000,
      ),
      BeyneuAreaPreset(
        id = "station",
        label = LocalizedText(kk = "Теміржол вокзалы маңы", ru = "Район ж/д вокзала"),
        latitude = 45.3232,
        longitude = 55.1955,
      ),
      BeyneuAreaPreset(
        id = "new_district",
        label = LocalizedText(kk = "Жаңа шағын аудан", ru = "Новый микрорайон"),
        latitude = 45.3132,
        longitude = 55.2090,
      ),
      BeyneuAreaPreset(
        id = "east_side",
        label = LocalizedText(kk = "Шығыс Бейнеу", ru = "Восточный Бейнеу"),
        latitude = 45.3228,
        longitude = 55.2115,
      ),
    )

  val rolePresets =
    listOf(
      LocalizedText(kk = "Оқушы", ru = "Ученик"),
      LocalizedText(kk = "Ата-ана", ru = "Родитель"),
      LocalizedText(kk = "Мұғалім", ru = "Учитель"),
      LocalizedText(kk = "Қонақ", ru = "Гость"),
    )

  val genderPresets =
    listOf(
      LocalizedText(kk = "Ер", ru = "Мужской"),
      LocalizedText(kk = "Әйел", ru = "Женский"),
    )

  val gradeNumbers = (1..11).toList()

  val classLetters = listOf("А", "Ә", "Б", "В", "Г", "Д", "Е", "Ж")

  val teacherSubjectPresets =
    listOf(
      LocalizedText(kk = "Бастауыш сынып", ru = "Начальные классы"),
      LocalizedText(kk = "Қазақ тілі мен әдебиеті", ru = "Казахский язык и литература"),
      LocalizedText(kk = "Орыс тілі мен әдебиеті", ru = "Русский язык и литература"),
      LocalizedText(kk = "Ағылшын тілі", ru = "Английский язык"),
      LocalizedText(kk = "Математика", ru = "Математика"),
      LocalizedText(kk = "Алгебра және геометрия", ru = "Алгебра и геометрия"),
      LocalizedText(kk = "Физика", ru = "Физика"),
      LocalizedText(kk = "Информатика", ru = "Информатика"),
      LocalizedText(kk = "Химия", ru = "Химия"),
      LocalizedText(kk = "Биология", ru = "Биология"),
      LocalizedText(kk = "География", ru = "География"),
      LocalizedText(kk = "Қазақстан тарихы", ru = "История Казахстана"),
      LocalizedText(kk = "Дүниежүзі тарихы", ru = "Всемирная история"),
      LocalizedText(kk = "Құқық негіздері", ru = "Основы права"),
      LocalizedText(kk = "Жаратылыстану", ru = "Естествознание"),
      LocalizedText(kk = "Дене шынықтыру", ru = "Физическая культура"),
      LocalizedText(kk = "Музыка", ru = "Музыка"),
      LocalizedText(kk = "Көркем еңбек", ru = "Художественный труд"),
      LocalizedText(kk = "БӘД", ru = "НВТП"),
    )

  val monthNamesKk =
    listOf(
      "Қаңтар",
      "Ақпан",
      "Наурыз",
      "Сәуір",
      "Мамыр",
      "Маусым",
      "Шілде",
      "Тамыз",
      "Қыркүйек",
      "Қазан",
      "Қараша",
      "Желтоқсан",
    )

  val monthNamesRu =
    listOf(
      "Январь",
      "Февраль",
      "Март",
      "Апрель",
      "Май",
      "Июнь",
      "Июль",
      "Август",
      "Сентябрь",
      "Октябрь",
      "Ноябрь",
      "Декабрь",
    )
}
