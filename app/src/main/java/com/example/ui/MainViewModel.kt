package com.example.ui

import android.Manifest
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.ClassScheduleBundle
import com.example.data.ClassScheduleRepository
import com.example.data.DeviceRuntimeEnv
import com.example.data.FacebookWebViewExtractor
import com.example.data.GoogleBooksRepository
import com.example.data.KmzhAiScanState
import com.example.data.KmzhPdfAiAnalyzer
import com.example.data.LocalRegistrationRecord
import com.example.data.MergedPersonalLesson
import com.example.data.OfflineBookRepository
import com.example.data.PersonalScheduleHelper
import com.example.data.QmzhCloudRepository
import com.example.data.QmzhDocumentVerifier
import com.example.data.ScheduleMutationHelper
import com.example.data.SchoolRepository
import com.example.data.TeacherProfileHelper
import com.example.data.UserPrefsRepository
import com.example.model.AppLanguage
import com.example.model.BellPeriod
import com.example.model.BookBookmarkRecord
import com.example.model.BookGenreFilter
import com.example.model.BookLanguageFilter
import com.example.model.ClassLessonItem
import com.example.model.ClassSchedule
import com.example.model.FinishedBookRecord
import com.example.model.GoogleBookItem
import com.example.model.LibraryBooksUiState
import com.example.model.LiveBellSummary
import com.example.model.OfflineBookRecord
import com.example.model.PersonalLessonSwapOverride
import com.example.model.PersonalTempLesson
import com.example.model.PortalQuickLink
import com.example.model.QmzhAccessHelper
import com.example.model.QmzhCloudDoc
import com.example.model.QmzhReviewStatus
import com.example.model.QmzhSubmission
import com.example.model.QmzhVerifyUiState
import com.example.model.RegistrationFormInput
import com.example.model.SchoolFacts
import com.example.model.SchoolLifeCategory
import com.example.model.SchoolLifeSection
import com.example.model.SchoolNewsItem
import com.example.model.SchoolShift
import com.example.model.ShortTermPlanItem
import com.example.model.TeacherLessonItem
import com.example.model.TeacherSchedule
import com.example.model.TestAttemptRecord
import com.example.model.ThemePreference
import com.example.model.UserBookLibraryData
import com.example.notifications.LessonReminderScheduler
import com.example.notifications.LockScreenScheduleNotifier
import com.example.widget.KuikenDailyLessonWidget
import com.example.widget.KuikenKmzhWidget
import com.example.widget.KuikenScheduleWidget
import com.example.widget.KuikenTeacherWidget
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Calendar
import java.util.Collections
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class AppDestination(val route: String) {
  HOME("home"),
  NEWS("news"),
  SCHEDULE("schedule"),
  SCHOOL_LIFE("school_life"),
  PORTAL("portal"),
  CONTACTS("contacts"),
}

@Immutable
sealed interface NewsUiState {
  data object Loading : NewsUiState
  @Immutable
  data class Success(
    val items: List<SchoolNewsItem>,
    val isLive: Boolean,
    val isRefreshing: Boolean = false,
    val sourceName: String? = null,
    val errorDetail: String? = null,
    val diagnostics: List<String> = emptyList(),
    val isFacebookLive: Boolean = false,
    val visibleLimit: Int = MainViewModel.INITIAL_NEWS_PAGE_SIZE,
    val hasMoreToLoad: Boolean = false,
    val isLoadingMore: Boolean = false,
  ) : NewsUiState
}

@Immutable
sealed interface FacebookPublishEvent {
  data class PublishedDirect(val postUrl: String) : FacebookPublishEvent
  data class OpenComposer(val formattedMessage: String, val pageUrl: String) : FacebookPublishEvent
}

@Immutable
data class PortalTarget(
  val url: String = SchoolRepository.PORTAL_URL,
  val requestNonce: Long = 0L,
)

enum class RecoveryStep {
  FIND_ACCOUNT,
  VERIFY_CODE,
  NEW_PASSWORD,
  SUCCESS,
}

enum class RecoveryChannel {
  PHONE,
  EMAIL,
}

@Immutable
data class PasswordRecoveryUiState(
  val step: RecoveryStep = RecoveryStep.FIND_ACCOUNT,
  val identifierInput: String = "",
  val channel: RecoveryChannel = RecoveryChannel.PHONE,
  val matchedUserId: String? = null,
  val matchedFullName: String? = null,
  val maskedPhone: String = "",
  val maskedEmail: String = "",
  val hasPhone: Boolean = false,
  val hasEmail: Boolean = false,
  val inAppCodePreview: String? = null,
  val expiresAtMillis: Long = 0L,
  val remainingAttempts: Int = 5,
  val errorMessage: String? = null,
  val isProcessing: Boolean = false,
)

@Immutable
data class PasswordChangeUiState(
  val isProcessing: Boolean = false,
  val errorMessage: String? = null,
  val successMessage: String? = null,
)

@Immutable
data class ProfileEditUiState(
  val isProcessing: Boolean = false,
  val errorMessage: String? = null,
  val successMessage: String? = null,
)

@Immutable
data class MainUiState(
  val language: AppLanguage = AppLanguage.KK,
  val themePreference: ThemePreference = ThemePreference.LIGHT,
  val schoolFacts: SchoolFacts,
  val liveBell: LiveBellSummary,
  val selectedShift: SchoolShift,
  val firstShiftPeriods: List<BellPeriod> = emptyList(),
  val secondShiftPeriods: List<BellPeriod> = emptyList(),
  val newsState: NewsUiState = NewsUiState.Loading,
  val facebookPageId: String = SchoolRepository.resolvedFacebookPageId(),
  val hasCustomFacebookConfig: Boolean = false,
  val hasSecretsFacebookToken: Boolean = SchoolRepository.hasFacebookAccessToken(),
  val adminFacebookToken: String = "",
  val hasCustomNews: Boolean = false,
  val hasCustomSchedule: Boolean = false,
  val hasCustomClassSchedule: Boolean = false,
  val hasCustomTeachers: Boolean = false,
  val selectedCategory: SchoolLifeCategory = SchoolLifeCategory.ALL,
  val schoolLifeQuery: String = "",
  val schoolLifeSections: List<SchoolLifeSection> = emptyList(),
  val filteredSchoolLife: List<SchoolLifeSection> = emptyList(),
  val portalQuickLinks: List<PortalQuickLink> = emptyList(),
  val portalTarget: PortalTarget = PortalTarget(),
  val activeDestination: AppDestination = AppDestination.HOME,
  val localRegistration: LocalRegistrationRecord? = null,
  val localLoginError: Boolean = false,
  val localRegError: String? = null,
  val isAdmin: Boolean = false,
  val adminRegisteredUsers: List<LocalRegistrationRecord> = emptyList(),
  val classSchedules: List<ClassSchedule> = emptyList(),
  val teacherSchedules: List<TeacherSchedule> = emptyList(),
  val selectedClassName: String = "5 «А»",
  val selectedWeekdayIndex: Int = 0,
  val selectedTeacherId: Int? = null,
  val remindersEnabled: Boolean = false,
  val lockScreenWidgetEnabled: Boolean = false,
  val nextReminderText: String? = null,
  val testHistory: List<TestAttemptRecord> = emptyList(),
  val authFocusNonce: Long = 0L,
  val personalTempLessons: List<PersonalTempLesson> = emptyList(),
  val personalSwaps: List<PersonalLessonSwapOverride> = emptyList(),
  val shortTermPlans: List<ShortTermPlanItem> = emptyList(),
  val personalTeacherByUser: Map<String, Int> = emptyMap(),
  val hasLoadedInitialPrefs: Boolean = false,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
  private val prefsRepository = UserPrefsRepository(application.applicationContext)
  private val schoolRepository = SchoolRepository()
  private val classScheduleRepository = ClassScheduleRepository()
  private val googleBooksRepository =
    GoogleBooksRepository(cacheDir = File(application.applicationContext.cacheDir, "library_text_cache"))
  private val offlineBookRepository =
    OfflineBookRepository(File(application.applicationContext.filesDir, "offline_books"))

  private var clockOffsetMs: Long = 0L
  private var isOnlineTimeSynced: Boolean = false
  private var latestFirstShift: List<BellPeriod> = schoolRepository.firstShiftPeriods
  private var latestSecondShift: List<BellPeriod> = schoolRepository.secondShiftPeriods
  private var newsRefreshJob: Job? = null
  private var loadOlderNewsJob: Job? = null
  private var lastNewsSyncTimestampMs: Long = 0L
  private var nextGraphPageUrl: String? = null
  private var publicPaginationExhausted: Boolean = false

  private val _bellClockFlow = MutableStateFlow(schoolRepository.computeLiveBellSummary())
  val liveBellState: StateFlow<LiveBellSummary> = _bellClockFlow.asStateFlow()

  // Only emit upstream into MainUiState when minute/status/shift boundaries actually change,
  // avoiding full-screen recomposition every second while LiveBellCard ticks independently.
  private val bellBoundaryFlow =
    _bellClockFlow.distinctUntilChangedBy { b ->
      listOf(
        b.status,
        b.activeShift,
        b.currentPeriod?.lessonNumber,
        b.nextPeriod?.lessonNumber,
        b.minutesRemaining,
        b.dayOfWeek,
        b.isOnlineTime,
      )
    }

  private val _facebookEventFlow = MutableStateFlow<FacebookPublishEvent?>(null)
  val facebookEvent: StateFlow<FacebookPublishEvent?> = _facebookEventFlow.asStateFlow()

  private val _recoveryStateFlow = MutableStateFlow(PasswordRecoveryUiState())
  val recoveryState: StateFlow<PasswordRecoveryUiState> = _recoveryStateFlow.asStateFlow()
  private val _passwordChangeStateFlow = MutableStateFlow(PasswordChangeUiState())
  val passwordChangeState: StateFlow<PasswordChangeUiState> = _passwordChangeStateFlow.asStateFlow()
  private val _profileEditStateFlow = MutableStateFlow(ProfileEditUiState())
  val profileEditState: StateFlow<ProfileEditUiState> = _profileEditStateFlow.asStateFlow()
  private val _iinMergeMessageFlow = MutableStateFlow<String?>(null)
  val iinMergeMessage: StateFlow<String?> = _iinMergeMessageFlow.asStateFlow()
  private val _requestedProfileTabFlow = MutableStateFlow<Int?>(null)
  val requestedProfileTab: StateFlow<Int?> = _requestedProfileTabFlow.asStateFlow()
  private val _kmzhScanState = MutableStateFlow<KmzhAiScanState>(KmzhAiScanState.Idle)
  val kmzhScanState: StateFlow<KmzhAiScanState> = _kmzhScanState.asStateFlow()
  private var kmzhScanJob: Job? = null
  private val _libraryLanguageFlow = MutableStateFlow(BookLanguageFilter.KK)
  val libraryLanguage: StateFlow<BookLanguageFilter> = _libraryLanguageFlow.asStateFlow()
  private val _libraryGenreFlow = MutableStateFlow<BookGenreFilter?>(null)
  val libraryGenre: StateFlow<BookGenreFilter?> = _libraryGenreFlow.asStateFlow()
  private val _libraryBooksStateFlow =
    MutableStateFlow<LibraryBooksUiState>(LibraryBooksUiState.Loading)
  val libraryBooksState: StateFlow<LibraryBooksUiState> = _libraryBooksStateFlow.asStateFlow()
  private val _librarySearchQueryFlow = MutableStateFlow("")
  val librarySearchQuery: StateFlow<String> = _librarySearchQueryFlow.asStateFlow()
  private val _librarySearchLanguageFlow = MutableStateFlow<BookLanguageFilter?>(null)
  val librarySearchLanguage: StateFlow<BookLanguageFilter?> = _librarySearchLanguageFlow.asStateFlow()
  private val _librarySearchStateFlow =
    MutableStateFlow<LibraryBooksUiState>(LibraryBooksUiState.Success(emptyList()))
  val librarySearchState: StateFlow<LibraryBooksUiState> = _librarySearchStateFlow.asStateFlow()
  private val networkScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  val offlineSavedBooks: StateFlow<List<OfflineBookRecord>> = offlineBookRepository.savedBooks
  val bookReadingProgress: StateFlow<Map<String, Int>> = offlineBookRepository.readingProgress
  val userBookLibraryData: StateFlow<UserBookLibraryData> = offlineBookRepository.userLibraryData
  private val _savingOfflineIdsFlow = MutableStateFlow<Set<String>>(emptySet())
  val savingOfflineBookIds: StateFlow<Set<String>> = _savingOfflineIdsFlow.asStateFlow()
  private val _readerBookTextFlow = MutableStateFlow<String?>(null)
  val readerBookText: StateFlow<String?> = _readerBookTextFlow.asStateFlow()
  private val _isReaderTextLoadingFlow = MutableStateFlow(false)
  val isReaderTextLoading: StateFlow<Boolean> = _isReaderTextLoadingFlow.asStateFlow()
  private var readerLoadJob: Job? = null
  private var libraryLoadJob: Job? = null
  private var librarySearchJob: Job? = null
  private var qmzhVerifyJob: Job? = null
  private var hasTriggeredInitialLibraryLoad = false
  private val qmzhCloudRepository by lazy { QmzhCloudRepository(getApplication()) }
  val qmzhSubmissions: StateFlow<List<QmzhSubmission>> =
    prefsRepository.qmzhSubmissionsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )
  private val _qmzhVerifyState = MutableStateFlow<QmzhVerifyUiState>(QmzhVerifyUiState.Idle)
  val qmzhVerifyState: StateFlow<QmzhVerifyUiState> = _qmzhVerifyState.asStateFlow()
  val isZavuchAccount: StateFlow<Boolean> =
    prefsRepository.isZavuchAccountFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = false,
    )
  private val _zavuchPanelUnlocked = MutableStateFlow(false)
  val zavuchPanelUnlocked: StateFlow<Boolean> = _zavuchPanelUnlocked.asStateFlow()
  private var activeBookUserId: String = ""
  private var activeOtpHash: String? = null
  private var activeOtpSalt: String? = null
  private val otpSecureRandom by lazy { SecureRandom() }

  private val selectedShiftFlow = MutableStateFlow(_bellClockFlow.value.activeShift)
  private val newsStateFlow = MutableStateFlow<NewsUiState>(NewsUiState.Loading)
  private val selectedCategoryFlow = MutableStateFlow(SchoolLifeCategory.ALL)
  private val openedCategoryFromHomeFlow = MutableStateFlow(false)
  private val queryFlow = MutableStateFlow("")
  private val portalTargetFlow = MutableStateFlow(PortalTarget(SchoolRepository.PORTAL_URL, 0L))
  private val activeDestinationFlow = MutableStateFlow(AppDestination.HOME)
  private val authFocusNonceFlow = MutableStateFlow(0L)
  private val localLoginErrorFlow = MutableStateFlow(false)
  private val localRegErrorFlow = MutableStateFlow<String?>(null)
  private val baseBundleFlow = MutableStateFlow(ClassScheduleBundle(emptyMap(), emptyList()))
  private val selectedClassNameFlow = MutableStateFlow("5 «А»")
  private val selectedWeekdayIndexFlow = MutableStateFlow(currentWeekdayIndex())

  private val filteredSectionsFlow =
    combine(selectedCategoryFlow, queryFlow, prefsRepository.languageFlow) { category, query, lang ->
      Triple(category, query, lang)
    }
      .map { (category, query, lang) ->
        val normalizedQuery = query.trim().lowercase()
        val filtered =
          schoolRepository.schoolLifeSections.filter { section ->
            val matchesCat = category == SchoolLifeCategory.ALL || section.category == category
            val matchesQuery =
              normalizedQuery.isEmpty() ||
                section.title.get(lang).lowercase().contains(normalizedQuery) ||
                section.subtitle.get(lang).lowercase().contains(normalizedQuery) ||
                section.description.get(lang).lowercase().contains(normalizedQuery) ||
                section.highlights.any { it.get(lang).lowercase().contains(normalizedQuery) }
            matchesCat && matchesQuery
          }
        FilterStateBundle(category, query, filtered)
      }
      .flowOn(Dispatchers.Default)

  private val prefAndClockFlow =
    combine(
      prefsRepository.languageFlow,
      prefsRepository.themePreferenceFlow,
      bellBoundaryFlow,
      selectedShiftFlow,
    ) { lang, theme, bell, shift ->
      Quad(lang, theme, bell, shift)
    }

  private val customContentFlow =
    combine(
      prefsRepository.customFirstShiftFlow,
      prefsRepository.customSecondShiftFlow,
      prefsRepository.customNewsFlow,
      prefsRepository.customClassSchedulesFlow,
      prefsRepository.customTeachersFlow,
    ) { firstCustom, secondCustom, newsCustom, classesCustom, teachersCustom ->
      CustomContentBundle(firstCustom, secondCustom, newsCustom, classesCustom, teachersCustom)
    }

  private val localAuthStateFlow =
    combine(
      prefsRepository.localRegistrationFlow,
      localLoginErrorFlow,
      localRegErrorFlow,
      prefsRepository.isAdminFlow,
      prefsRepository.allLocalAccountsFlow,
    ) { reg, loginErr, regErr, isAdmin, allUsers ->
      LocalAuthBundle(
        activeRecord = reg,
        loginError = loginErr,
        regError = regErr,
        isAdmin = isAdmin,
        allUsers = if (isAdmin) allUsers else emptyList(),
      )
    }

  private val reminderSettingsFlow =
    combine(
      prefsRepository.selectedTeacherIdFlow,
      prefsRepository.remindersEnabledFlow,
      prefsRepository.lockScreenWidgetEnabledFlow,
    ) { teacherId, enabled, lockScreenEnabled ->
      Triple(teacherId, enabled, lockScreenEnabled)
    }

  // Heavy 43-class & 117-teacher time synchronization runs strictly on Dispatchers.Default
  // and only recomputes when schedule/shift/reminder data changes (never on UI nav or seconds).
  private val computedScheduleDataFlow =
    combine(baseBundleFlow, customContentFlow, reminderSettingsFlow) {
      bundle,
      customContent,
      reminderTriple ->
      Triple(bundle, customContent, reminderTriple)
    }
      .map { (bundle, customContent, reminderTriple) ->
        val effectiveFirstShift = customContent.firstShift ?: schoolRepository.firstShiftPeriods
        val effectiveSecondShift = customContent.secondShift ?: schoolRepository.secondShiftPeriods

        val rawClasses = customContent.classes ?: bundle.classes
        val syncedClasses =
          ScheduleMutationHelper.syncClassTimes(
            rawClasses,
            effectiveFirstShift,
            effectiveSecondShift,
          )

        val rawTeachers =
          customContent.teachers
            ?: classScheduleRepository.buildTeacherSchedules(
              bundle,
              effectiveFirstShift,
              effectiveSecondShift,
            )
        val syncedTeachers =
          ScheduleMutationHelper.syncTeacherTimes(
            rawTeachers,
            effectiveFirstShift,
            effectiveSecondShift,
          )

        val selectedTeacherId = reminderTriple.first
        val remindersEnabled = reminderTriple.second
        val lockScreenEnabled = reminderTriple.third
        val selectedTeacher =
          selectedTeacherId?.let { tid -> syncedTeachers.firstOrNull { it.teacherId == tid } }

        val nextReminderText =
          if (remindersEnabled) {
            LessonReminderScheduler.computeNextReminderEvent(
                nowMillis = System.currentTimeMillis(),
                selectedTeacher = selectedTeacher,
                firstShift = effectiveFirstShift,
                secondShift = effectiveSecondShift,
                minutesBefore = 10,
              )
              ?.let { ScheduleMutationHelper.formatTriggerTimestamp(it.triggerAtMillis) }
          } else {
            null
          }

        ComputedScheduleState(
          firstShift = effectiveFirstShift,
          secondShift = effectiveSecondShift,
          customNews = customContent.news,
          hasCustomSchedule =
            customContent.firstShift != null || customContent.secondShift != null,
          hasCustomClassSchedule = customContent.classes != null,
          hasCustomTeachers = customContent.teachers != null,
          syncedClasses = syncedClasses,
          syncedTeachers = syncedTeachers,
          selectedTeacherId = selectedTeacherId,
          remindersEnabled = remindersEnabled,
          lockScreenWidgetEnabled = lockScreenEnabled,
          nextReminderText = nextReminderText,
        )
      }
      .flowOn(Dispatchers.Default)

  private val selectionFlow =
    combine(selectedClassNameFlow, selectedWeekdayIndexFlow) { className, weekdayIdx ->
      className to weekdayIdx
    }

  private val facebookConfigFlow =
    combine(prefsRepository.customFacebookPageIdFlow, prefsRepository.customFacebookTokenFlow) {
      pageId,
      token ->
      pageId to token
    }

  private val personalPlannerFlow =
    combine(
      prefsRepository.personalTempLessonsFlow,
      prefsRepository.personalLessonSwapsFlow,
      prefsRepository.shortTermPlansFlow,
      prefsRepository.personalTeacherByUserFlow,
    ) { temps, swaps, plans, teacherMap ->
      Quad(temps, swaps, plans, teacherMap)
    }

  val uiState: StateFlow<MainUiState> =
    combine(
        prefAndClockFlow,
        newsStateFlow,
        filteredSectionsFlow,
        portalTargetFlow,
        activeDestinationFlow,
        localAuthStateFlow,
        computedScheduleDataFlow,
        selectionFlow,
        facebookConfigFlow,
        prefsRepository.testHistoryFlow,
        authFocusNonceFlow,
        personalPlannerFlow,
      ) { values ->
        @Suppress("UNCHECKED_CAST")
        val prefClock = values[0] as Quad<AppLanguage, ThemePreference, LiveBellSummary, SchoolShift>
        val fetchedNewsState = values[1] as NewsUiState
        val filterBundle = values[2] as FilterStateBundle
        val portalTarget = values[3] as PortalTarget
        val destination = values[4] as AppDestination
        val localAuth = values[5] as LocalAuthBundle
        val schedData = values[6] as ComputedScheduleState
        @Suppress("UNCHECKED_CAST")
        val selection = values[7] as Pair<String, Int>
        @Suppress("UNCHECKED_CAST")
        val fbConfig = values[8] as Pair<String, String>
        @Suppress("UNCHECKED_CAST")
        val testHistory = values[9] as List<TestAttemptRecord>
        val authFocusNonce = values[10] as Long
        @Suppress("UNCHECKED_CAST")
        val personalPlanner =
          values[11]
            as Quad<
              List<PersonalTempLesson>,
              List<PersonalLessonSwapOverride>,
              List<ShortTermPlanItem>,
              Map<String, Int>,
            >

        val (lang, theme, bell, shift) = prefClock
        latestFirstShift = schedData.firstShift
        latestSecondShift = schedData.secondShift

        val effectiveNewsState =
          when (fetchedNewsState) {
            is NewsUiState.Loading ->
              if (!schedData.customNews.isNullOrEmpty()) {
                NewsUiState.Success(
                  items = SchoolRepository.sortNewsByPublishedTime(schedData.customNews),
                  isLive = false,
                  isRefreshing = true,
                )
              } else {
                NewsUiState.Loading
              }
            is NewsUiState.Success -> {
              val mergedItems =
                SchoolRepository.mergeAppAndFacebookNews(
                  customNews = schedData.customNews,
                  facebookNews = fetchedNewsState.items,
                )
              NewsUiState.Success(
                items = mergedItems,
                isLive = fetchedNewsState.isLive,
                isRefreshing = fetchedNewsState.isRefreshing,
                sourceName = fetchedNewsState.sourceName,
                errorDetail = fetchedNewsState.errorDetail,
                diagnostics = fetchedNewsState.diagnostics,
                isFacebookLive = fetchedNewsState.isFacebookLive,
                visibleLimit = fetchedNewsState.visibleLimit,
                hasMoreToLoad =
                  fetchedNewsState.hasMoreToLoad || mergedItems.size > fetchedNewsState.visibleLimit,
                isLoadingMore = fetchedNewsState.isLoadingMore,
              )
            }
          }

        MainUiState(
          language = lang,
          themePreference = theme,
          schoolFacts = schoolRepository.schoolFacts,
          liveBell = bell,
          selectedShift = shift,
          firstShiftPeriods = schedData.firstShift,
          secondShiftPeriods = schedData.secondShift,
          newsState = effectiveNewsState,
          facebookPageId = SchoolRepository.resolvedFacebookPageId(fbConfig.first),
          hasCustomFacebookConfig = fbConfig.first.isNotBlank() || fbConfig.second.isNotBlank(),
          hasSecretsFacebookToken = SchoolRepository.hasFacebookAccessToken(),
          adminFacebookToken = if (localAuth.isAdmin) fbConfig.second else "",
          hasCustomNews = !schedData.customNews.isNullOrEmpty(),
          hasCustomSchedule = schedData.hasCustomSchedule,
          hasCustomClassSchedule = schedData.hasCustomClassSchedule,
          hasCustomTeachers = schedData.hasCustomTeachers,
          selectedCategory = filterBundle.category,
          schoolLifeQuery = filterBundle.query,
          schoolLifeSections = schoolRepository.schoolLifeSections,
          filteredSchoolLife = filterBundle.filteredSections,
          portalQuickLinks = schoolRepository.portalQuickLinks,
          portalTarget = portalTarget,
          activeDestination = destination,
          localRegistration = localAuth.activeRecord,
          localLoginError = localAuth.loginError,
          localRegError = localAuth.regError,
          isAdmin = localAuth.isAdmin,
          adminRegisteredUsers = localAuth.allUsers,
          classSchedules = schedData.syncedClasses,
          teacherSchedules = schedData.syncedTeachers,
          selectedClassName = selection.first,
          selectedWeekdayIndex = selection.second,
          selectedTeacherId = schedData.selectedTeacherId,
          remindersEnabled = schedData.remindersEnabled,
          lockScreenWidgetEnabled = schedData.lockScreenWidgetEnabled,
          nextReminderText = schedData.nextReminderText,
          testHistory = testHistory,
          authFocusNonce = authFocusNonce,
          personalTempLessons =
            personalPlanner.first.filterNot {
              PersonalScheduleHelper.isExpiredBefore(PersonalScheduleHelper.todayIso(), it.endDateIso)
            },
          personalSwaps = personalPlanner.second,
          shortTermPlans = personalPlanner.third,
          personalTeacherByUser = personalPlanner.fourth,
          hasLoadedInitialPrefs = true,
        )
      }
      .flowOn(Dispatchers.Default)
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue =
          MainUiState(
            schoolFacts = schoolRepository.schoolFacts,
            liveBell = _bellClockFlow.value,
            selectedShift = selectedShiftFlow.value,
            firstShiftPeriods = schoolRepository.firstShiftPeriods,
            secondShiftPeriods = schoolRepository.secondShiftPeriods,
            newsState = newsStateFlow.value,
            schoolLifeSections = schoolRepository.schoolLifeSections,
            filteredSchoolLife = schoolRepository.schoolLifeSections,
            portalQuickLinks = schoolRepository.portalQuickLinks,
          ),
      )

  val cloudNonAdminPurgeDone: StateFlow<Boolean?> =
    prefsRepository.isCloudNonAdminPurgeDoneFlow
      .map<Boolean, Boolean?> { it }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  init {
    viewModelScope.launch {
      prefsRepository.zavuchPanelUnlockedFlow.collect { unlocked ->
        _zavuchPanelUnlocked.value = unlocked
      }
    }
    viewModelScope.launch(Dispatchers.IO) {
      prefsRepository.purgeNonAdminAccountsOnUpgradeIfNeeded()
      prefsRepository.runOneTimeQmzhCleanupIfNeeded()
      if (prefsRepository.pruneExpiredPersonalTempLessons(PersonalScheduleHelper.todayIso())) {
        KuikenTeacherWidget.updateAllWidgets(getApplication())
        KuikenDailyLessonWidget.updateAllWidgets(getApplication())
      }
    }
    loadClassScheduleBundle()
    startBellTicker()
    viewModelScope.launch(Dispatchers.IO) {
      delay(250L)
      refreshNews(AppLanguage.KK)
      syncOnlineTime()
    }
    viewModelScope.launch(Dispatchers.IO) {
      bellBoundaryFlow.collect {
        KuikenDailyLessonWidget.updateAllWidgets(getApplication())
        if (prefsRepository.lockScreenWidgetEnabledFlow.first()) {
          LockScreenScheduleNotifier.refreshFromPrefs(getApplication())
        }
      }
    }
  }

  private fun loadClassScheduleBundle() {
    viewModelScope.launch(Dispatchers.IO) {
      val bundle =
        runCatching { classScheduleRepository.loadBundleFromAssets(getApplication()) }
          .getOrDefault(ClassScheduleBundle(emptyMap(), emptyList()))
      baseBundleFlow.value = bundle
      val activeStudentClass =
        prefsRepository.localRegistrationFlow.first()
          ?.takeIf { it.isLoggedIn && !it.isAdmin }
          ?.schoolClass
          ?.trim()
          ?.takeIf { it.isNotBlank() }
      val matchedActiveClass =
        activeStudentClass?.let { findMatchingScheduleClassName(it, bundle.classes) }
      val savedClass = prefsRepository.selectedClassNameFlow.first()
      val matchedSavedClass =
        savedClass?.let { findMatchingScheduleClassName(it, bundle.classes) }
      when {
        matchedActiveClass != null -> {
          selectedClassNameFlow.value = matchedActiveClass
          if (matchedActiveClass != savedClass) {
            prefsRepository.setSelectedClassName(matchedActiveClass)
          }
        }
        matchedSavedClass != null -> {
          selectedClassNameFlow.value = matchedSavedClass
          if (matchedSavedClass != savedClass) {
            prefsRepository.setSelectedClassName(matchedSavedClass)
          }
        }
        bundle.classes.isNotEmpty() &&
          bundle.classes.none { it.className == selectedClassNameFlow.value } -> {
          val fallbackClass = bundle.classes.first().className
          selectedClassNameFlow.value = fallbackClass
          if (fallbackClass != savedClass) {
            prefsRepository.setSelectedClassName(fallbackClass)
          }
        }
        savedClass.isNullOrBlank() -> {
          prefsRepository.setSelectedClassName(selectedClassNameFlow.value)
        }
      }
      LessonReminderScheduler.scheduleFromPrefs(getApplication())
      LockScreenScheduleNotifier.refreshFromPrefs(getApplication())
    }
  }

  private fun currentWeekdayIndex(): Int =
    when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
      Calendar.MONDAY -> 0
      Calendar.TUESDAY -> 1
      Calendar.WEDNESDAY -> 2
      Calendar.THURSDAY -> 3
      Calendar.FRIDAY -> 4
      Calendar.SATURDAY -> 5
      Calendar.SUNDAY -> 6
      else -> 0
    }

  private fun syncOnlineTime() {
    viewModelScope.launch(Dispatchers.IO) {
      val result = schoolRepository.fetchOnlineClockOffsetMs()
      clockOffsetMs = result.offsetMs
      isOnlineTimeSynced = result.isOnlineSynced
      recomputeBellClock()
      selectedShiftFlow.value = _bellClockFlow.value.activeShift
    }
  }

  private fun recomputeBellClock() {
    val cal = schoolRepository.buildSchoolCalendar(clockOffsetMs, isOnlineTimeSynced)
    _bellClockFlow.value =
      schoolRepository.computeLiveBellSummary(
        now = cal,
        isOnlineTime = isOnlineTimeSynced,
        firstShift = latestFirstShift,
        secondShift = latestSecondShift,
      )
  }

  private fun startBellTicker() {
    viewModelScope.launch(Dispatchers.Default) {
      while (isActive) {
        delay(1_000L)
        recomputeBellClock()
      }
    }
  }

  fun refreshNews(language: AppLanguage = uiState.value.language) {
    newsRefreshJob?.cancel()
    loadOlderNewsJob?.cancel()
    newsRefreshJob =
      viewModelScope.launch(Dispatchers.IO) {
        val current = newsStateFlow.value
        newsStateFlow.value =
          if (current is NewsUiState.Success && current.items.isNotEmpty()) {
            current.copy(isRefreshing = true, isLoadingMore = false)
          } else {
            NewsUiState.Loading
          }
        val rawSavedPageId = prefsRepository.customFacebookPageIdFlow.first().trim()
        val savedPageId =
          rawSavedPageId.takeIf {
            it.isNotBlank() &&
              !it.equals("kuikenmektep", ignoreCase = true) &&
              it != "965467713317070"
          }
        val savedToken = prefsRepository.customFacebookTokenFlow.first().takeIf { it.isNotBlank() }
        val result =
          schoolRepository.fetchFacebookNews(
            language = language,
            pageIdOverride = savedPageId,
            graphTokenOverride = savedToken,
            webFallbackFetcher =
              if (DeviceRuntimeEnv.isEmulatorEnvironment()) {
                null
              } else {
                { targetPageId, diagnostics ->
                  if (lastNewsSyncTimestampMs == 0L) {
                    delay(1_800L)
                  }
                  FacebookWebViewExtractor.fetchPublicFacebookItems(
                    context = getApplication(),
                    pageId = targetPageId,
                    repository = schoolRepository,
                    diagnostics = diagnostics,
                    targetMinPosts = 12,
                    maxScrollSteps = 8,
                  )
                }
              },
          )
        val siteItems =
          if (result.items.size < 16) {
            schoolRepository.fetchSchoolSiteNewsItems(language)
          } else {
            emptyList()
          }
        val mergedWithArchive =
          supplementNewsFeedItems(
            primaryLiveItems = result.items,
            siteItems = siteItems,
            archiveItems = schoolRepository.baselineNews,
          )
        lastNewsSyncTimestampMs = System.currentTimeMillis()
        nextGraphPageUrl = result.nextPageUrl
        publicPaginationExhausted = !result.isFacebookLive || result.nextPageUrl != null
        val initialLimit = INITIAL_NEWS_PAGE_SIZE
        val canFetchMoreFromFb =
          mergedWithArchive.size > initialLimit ||
            result.nextPageUrl != null ||
            (result.isFacebookLive &&
              result.items.isNotEmpty() &&
              result.sourceName != "Facebook Graph API")
        newsStateFlow.value =
          NewsUiState.Success(
            items = mergedWithArchive,
            isLive = result.isLiveConnected,
            isRefreshing = false,
            sourceName = result.sourceName,
            errorDetail = result.errorMessage,
            diagnostics = result.diagnostics,
            isFacebookLive = result.isFacebookLive,
            visibleLimit = initialLimit,
            hasMoreToLoad = canFetchMoreFromFb,
            isLoadingMore = false,
          )
      }
  }

  fun loadOlderNews() {
    val current = newsStateFlow.value as? NewsUiState.Success ?: return
    if (current.isRefreshing || current.isLoadingMore) return

    val nextLimit = current.visibleLimit + NEWS_PAGE_STEP
    val bufferedRemaining = current.items.size > current.visibleLimit
    val activeNextGraphUrl = nextGraphPageUrl
    val canFetchRemote =
      activeNextGraphUrl != null ||
        (!publicPaginationExhausted &&
          current.isFacebookLive &&
          current.sourceName != "Facebook Graph API")

    if (bufferedRemaining) {
      val stillBuffered = current.items.size > nextLimit
      newsStateFlow.value =
        current.copy(
          visibleLimit = nextLimit,
          hasMoreToLoad = stillBuffered || canFetchRemote,
        )
      // Pre-fetch next remote batch quietly if we are nearing the end of our buffer
      if (!stillBuffered && canFetchRemote) {
        fetchOlderRemoteFacebookBatch(showLoadingSpinner = false)
      }
      return
    }

    if (canFetchRemote) {
      fetchOlderRemoteFacebookBatch(showLoadingSpinner = true)
    } else {
      newsStateFlow.value = current.copy(hasMoreToLoad = false, isLoadingMore = false)
    }
  }

  private fun fetchOlderRemoteFacebookBatch(showLoadingSpinner: Boolean) {
    loadOlderNewsJob?.cancel()
    loadOlderNewsJob =
      viewModelScope.launch {
        val startState = newsStateFlow.value as? NewsUiState.Success ?: return@launch
        if (showLoadingSpinner) {
          newsStateFlow.value = startState.copy(isLoadingMore = true)
        }

        val rawSavedPageId = prefsRepository.customFacebookPageIdFlow.first().trim()
        val activePageId =
          rawSavedPageId
            .takeIf {
              it.isNotBlank() &&
                !it.equals("kuikenmektep", ignoreCase = true) &&
                it != "965467713317070"
            }
            ?: SchoolRepository.resolvedFacebookPageId()

        val cursorUrl = nextGraphPageUrl
        if (cursorUrl != null) {
          val nextPage =
            schoolRepository.fetchNextFacebookGraphPage(
              nextUrl = cursorUrl,
              pageId = activePageId,
            )
          val latestState = newsStateFlow.value as? NewsUiState.Success ?: return@launch
          val merged = SchoolRepository.deduplicateFacebookItems(latestState.items + nextPage.items)
          nextGraphPageUrl = nextPage.nextPageUrl
          val targetLimit =
            if (showLoadingSpinner) latestState.visibleLimit + NEWS_PAGE_STEP
            else latestState.visibleLimit
          val hasMore = merged.size > targetLimit || nextPage.nextPageUrl != null
          newsStateFlow.value =
            latestState.copy(
              items = merged,
              visibleLimit = targetLimit,
              hasMoreToLoad = hasMore,
              isLoadingMore = false,
            )
          return@launch
        }

        val olderItems =
          if (DeviceRuntimeEnv.isEmulatorEnvironment()) {
            schoolRepository.fetchOlderPublicFacebookPosts(
              pageId = activePageId,
              language = uiState.value.language,
            )
          } else {
            val diag = Collections.synchronizedList(mutableListOf<String>())
            val desiredTotal = startState.items.size + NEWS_PAGE_STEP + 2
            runCatching {
              FacebookWebViewExtractor.fetchPublicFacebookItems(
                context = getApplication(),
                pageId = activePageId,
                repository = schoolRepository,
                diagnostics = diag,
                targetMinPosts = desiredTotal,
                maxScrollSteps = 12,
              )
            }.getOrDefault(emptyList())
          }

        val latestState = newsStateFlow.value as? NewsUiState.Success ?: return@launch
        val merged = SchoolRepository.deduplicateFacebookItems(latestState.items + olderItems)
        if (merged.size <= latestState.items.size) {
          publicPaginationExhausted = true
        }
        val targetLimit =
          if (showLoadingSpinner) latestState.visibleLimit + NEWS_PAGE_STEP
          else latestState.visibleLimit
        val hasMore = merged.size > targetLimit || !publicPaginationExhausted
        newsStateFlow.value =
          latestState.copy(
            items = merged,
            visibleLimit = targetLimit,
            hasMoreToLoad = hasMore,
            isLoadingMore = false,
          )
      }
  }

  fun openNewsFeed() {
    activeDestinationFlow.value = AppDestination.NEWS
    val current = newsStateFlow.value
    val isStale = System.currentTimeMillis() - lastNewsSyncTimestampMs > 60_000L
    if (
      current !is NewsUiState.Success ||
        (!current.isFacebookLive && !current.isRefreshing) ||
        (isStale && !current.isRefreshing)
    ) {
      refreshNews()
    }
  }

  fun consumeFacebookEvent() {
    _facebookEventFlow.value = null
  }

  fun toggleLanguage() {
    val nextLang = if (uiState.value.language == AppLanguage.KK) AppLanguage.RU else AppLanguage.KK
    setLanguage(nextLang)
  }

  fun setLanguage(language: AppLanguage) {
    viewModelScope.launch {
      prefsRepository.setLanguage(language)
      refreshNews(language)
      KuikenScheduleWidget.updateAllWidgets(getApplication())
      KuikenTeacherWidget.updateAllWidgets(getApplication())
      KuikenKmzhWidget.updateAllWidgets(getApplication())
      KuikenDailyLessonWidget.updateAllWidgets(getApplication())
      LessonReminderScheduler.scheduleFromPrefs(getApplication())
      LockScreenScheduleNotifier.refreshFromPrefs(getApplication())
    }
  }

  fun setThemePreference(preference: ThemePreference) {
    viewModelScope.launch { prefsRepository.setThemePreference(preference) }
  }

  fun selectDestination(destination: AppDestination) {
    if (destination == AppDestination.SCHOOL_LIFE) {
      selectedCategoryFlow.value = SchoolLifeCategory.ALL
      queryFlow.value = ""
      openedCategoryFromHomeFlow.value = false
    }
    activeDestinationFlow.value = destination
  }

  fun selectShift(shift: SchoolShift) {
    selectedShiftFlow.value = shift
  }

  fun selectClass(className: String) {
    selectedClassNameFlow.value = className
    viewModelScope.launch {
      prefsRepository.setSelectedClassName(className)
      LockScreenScheduleNotifier.refreshFromPrefs(getApplication())
    }
  }

  fun applyStudentClassScheduleIfPresent(rawClass: String) {
    val clean = rawClass.trim()
    if (clean.isBlank()) return
    val availableClasses = uiState.value.classSchedules.ifEmpty { baseBundleFlow.value.classes }
    val matched = findMatchingScheduleClassName(clean, availableClasses)
    if (matched != null) {
      selectedClassNameFlow.value = matched
      viewModelScope.launch {
        prefsRepository.setSelectedClassName(matched)
        LockScreenScheduleNotifier.refreshFromPrefs(getApplication())
      }
    } else if (availableClasses.isEmpty()) {
      viewModelScope.launch {
        prefsRepository.setSelectedClassName(clean)
      }
    }
  }

  fun selectWeekday(weekdayIndex: Int) {
    selectedWeekdayIndexFlow.value = weekdayIndex.coerceIn(0, 6)
  }

  fun selectWidgetTeacher(teacherId: Int?) {
    viewModelScope.launch {
      prefsRepository.setSelectedTeacherId(teacherId)
      KuikenTeacherWidget.updateAllWidgets(getApplication(), forcedTeacherId = teacherId)
      LessonReminderScheduler.scheduleFromPrefs(getApplication())
    }
  }

  fun setRemindersEnabled(enabled: Boolean) {
    viewModelScope.launch {
      prefsRepository.setRemindersEnabled(enabled)
      if (enabled) {
        LessonReminderScheduler.scheduleFromPrefs(getApplication())
      } else {
        LessonReminderScheduler.cancelReminder(getApplication())
      }
    }
  }

  fun setLockScreenWidgetEnabled(enabled: Boolean) {
    viewModelScope.launch {
      prefsRepository.setLockScreenWidgetEnabled(enabled)
      if (enabled) {
        LockScreenScheduleNotifier.refreshFromPrefs(getApplication())
      } else {
        LockScreenScheduleNotifier.cancel(getApplication())
      }
    }
  }

  fun selectSchoolLifeCategory(category: SchoolLifeCategory) {
    selectedCategoryFlow.value = category
    if (category == SchoolLifeCategory.ALL) {
      openedCategoryFromHomeFlow.value = false
    }
  }

  fun updateSchoolLifeQuery(query: String) {
    queryFlow.value = query
  }

  fun openSchoolLifeCategory(category: SchoolLifeCategory) {
    selectedCategoryFlow.value = category
    queryFlow.value = ""
    openedCategoryFromHomeFlow.value = category != SchoolLifeCategory.ALL
    activeDestinationFlow.value = AppDestination.SCHOOL_LIFE
  }

  fun exitFocusedSchoolLife() {
    if (openedCategoryFromHomeFlow.value) {
      openedCategoryFromHomeFlow.value = false
      selectedCategoryFlow.value = SchoolLifeCategory.ALL
      queryFlow.value = ""
      activeDestinationFlow.value = AppDestination.HOME
    } else {
      selectedCategoryFlow.value = SchoolLifeCategory.ALL
      queryFlow.value = ""
    }
  }

  override fun onCleared() {
    super.onCleared()
    networkScope.cancel()
  }

  fun syncBookUserSession(userId: String) {
    val clean = userId.trim()
    if (clean == activeBookUserId) return
    activeBookUserId = clean
    offlineBookRepository.loadUserLibrarySync(clean)
    if (_libraryGenreFlow.value == BookGenreFilter.FAVORITES) {
      showFavoritesBooksList()
    }
  }

  fun toggleFavoriteBook(book: GoogleBookItem) {
    val uid = activeBookUserId
    if (uid.isBlank()) return
    networkScope.launch {
      offlineBookRepository.toggleFavorite(uid, book)
      if (_libraryGenreFlow.value == BookGenreFilter.FAVORITES) {
        showFavoritesBooksList()
      }
    }
  }

  fun markBookFinished(book: GoogleBookItem) {
    val uid = activeBookUserId
    if (uid.isBlank()) return
    networkScope.launch {
      offlineBookRepository.markBookFinished(uid, book)
    }
  }

  fun saveBookBookmark(book: GoogleBookItem, pageIndex: Int, totalPages: Int) {
    val uid = activeBookUserId
    if (uid.isBlank()) return
    networkScope.launch {
      offlineBookRepository.saveBookmark(uid, book, pageIndex, totalPages)
    }
  }

  fun removeBookBookmark(bookId: String) {
    val uid = activeBookUserId
    if (uid.isBlank()) return
    networkScope.launch {
      offlineBookRepository.removeBookmark(uid, bookId)
    }
  }

  fun ensureLibraryLoaded() {
    offlineBookRepository.refreshIndexSync()
    val activeGenre = _libraryGenreFlow.value ?: return
    if (activeGenre == BookGenreFilter.OFFLINE_SAVED) {
      showOfflineBooksList()
      return
    }
    if (activeGenre == BookGenreFilter.FAVORITES) {
      showFavoritesBooksList()
      return
    }
    val cur = _libraryBooksStateFlow.value
    if (!hasTriggeredInitialLibraryLoad || cur is LibraryBooksUiState.Error) {
      loadLibraryBooks(
        language = _libraryLanguageFlow.value,
        genre = activeGenre,
        forceRefresh = cur is LibraryBooksUiState.Error,
      )
    }
  }

  fun selectLibraryLanguage(language: BookLanguageFilter) {
    if (_libraryLanguageFlow.value == language && _libraryBooksStateFlow.value is LibraryBooksUiState.Success) {
      return
    }
    _libraryLanguageFlow.value = language
    val activeGenre = _libraryGenreFlow.value ?: return
    if (activeGenre != BookGenreFilter.OFFLINE_SAVED && activeGenre != BookGenreFilter.FAVORITES) {
      loadLibraryBooks(language = language, genre = activeGenre, forceRefresh = false)
    }
  }

  fun selectLibraryGenre(genre: BookGenreFilter?) {
    if (genre == null) {
      libraryLoadJob?.cancel()
      _libraryGenreFlow.value = null
      return
    }
    if (_libraryGenreFlow.value == genre && _libraryBooksStateFlow.value is LibraryBooksUiState.Success) {
      return
    }
    _libraryGenreFlow.value = genre
    when (genre) {
      BookGenreFilter.OFFLINE_SAVED -> showOfflineBooksList()
      BookGenreFilter.FAVORITES -> showFavoritesBooksList()
      else -> loadLibraryBooks(language = _libraryLanguageFlow.value, genre = genre, forceRefresh = false)
    }
  }

  fun refreshLibraryBooks() {
    val activeGenre = _libraryGenreFlow.value ?: return
    when (activeGenre) {
      BookGenreFilter.OFFLINE_SAVED -> showOfflineBooksList()
      BookGenreFilter.FAVORITES -> showFavoritesBooksList()
      else ->
        loadLibraryBooks(
          language = _libraryLanguageFlow.value,
          genre = activeGenre,
          forceRefresh = true,
        )
    }
  }

  private fun showOfflineBooksList() {
    libraryLoadJob?.cancel()
    val saved = offlineBookRepository.savedBooks.value.map { it.book }
    _libraryBooksStateFlow.value =
      LibraryBooksUiState.Success(
        books = saved,
        isLoadingMore = false,
        canLoadMore = false,
        totalItems = saved.size,
      )
  }

  private fun showFavoritesBooksList() {
    libraryLoadJob?.cancel()
    val favs = offlineBookRepository.userLibraryData.value.favorites
    _libraryBooksStateFlow.value =
      LibraryBooksUiState.Success(
        books = favs,
        isLoadingMore = false,
        canLoadMore = false,
        totalItems = favs.size,
      )
  }

  private fun loadLibraryBooks(
    language: BookLanguageFilter,
    genre: BookGenreFilter,
    forceRefresh: Boolean,
  ) {
    hasTriggeredInitialLibraryLoad = true
    libraryLoadJob?.cancel()
    libraryLoadJob =
      networkScope.launch {
        _libraryBooksStateFlow.value = LibraryBooksUiState.Loading
        val result =
          googleBooksRepository.fetchBooksByCategory(
            language = language,
            genre = genre,
            forceRefresh = forceRefresh,
            onPartialLoaded = { partialBooks ->
              if (_libraryLanguageFlow.value == language && _libraryGenreFlow.value == genre) {
                _libraryBooksStateFlow.value =
                  LibraryBooksUiState.Success(
                    books = partialBooks,
                    isLoadingMore = partialBooks.size < 100,
                    canLoadMore = false,
                    totalItems = partialBooks.size,
                  )
              }
            },
          )
        if (_libraryLanguageFlow.value != language || _libraryGenreFlow.value != genre) {
          return@launch
        }
        _libraryBooksStateFlow.value =
          if (result.books.isNotEmpty()) {
            LibraryBooksUiState.Success(
              books = result.books,
              isLoadingMore = false,
              canLoadMore = result.hasMore,
              totalItems = result.totalItems,
            )
          } else if (result.errorMessage != null) {
            LibraryBooksUiState.Error(result.errorMessage)
          } else {
            LibraryBooksUiState.Success(books = emptyList(), isLoadingMore = false, canLoadMore = false)
          }
      }
  }

  fun loadMoreLibraryBooks() {
    val current = _libraryBooksStateFlow.value as? LibraryBooksUiState.Success ?: return
    val genre = _libraryGenreFlow.value ?: return
    if (
      genre == BookGenreFilter.OFFLINE_SAVED ||
        genre == BookGenreFilter.FAVORITES ||
        current.isLoadingMore ||
        !current.canLoadMore
    ) {
      return
    }
    val lang = _libraryLanguageFlow.value
    libraryLoadJob?.cancel()
    libraryLoadJob =
      networkScope.launch {
        _libraryBooksStateFlow.value = current.copy(isLoadingMore = true)
        val result =
          googleBooksRepository.fetchMoreBooksForGenre(
            language = lang,
            genre = genre,
            existingBooks = current.books,
          )
        if (_libraryLanguageFlow.value != lang || _libraryGenreFlow.value != genre) return@launch
        _libraryBooksStateFlow.value =
          LibraryBooksUiState.Success(
            books = result.books,
            isLoadingMore = false,
            canLoadMore = result.hasMore,
            totalItems = result.totalItems,
          )
      }
  }

  fun prepareBookForReader(book: GoogleBookItem) {
    readerLoadJob?.cancel()
    readerLoadJob =
      networkScope.launch {
        _isReaderTextLoadingFlow.value = true
        val offlineText = offlineBookRepository.readOfflineText(book.id)
        if (!offlineText.isNullOrBlank()) {
          _readerBookTextFlow.value = offlineText
          _isReaderTextLoadingFlow.value = false
          return@launch
        }
        _readerBookTextFlow.value = book.inlineText
        val fetched = googleBooksRepository.fetchReadableBookContent(book)
        _readerBookTextFlow.value = fetched
        _isReaderTextLoadingFlow.value = false
      }
  }

  fun toggleSaveBookOffline(book: GoogleBookItem) {
    if (_savingOfflineIdsFlow.value.contains(book.id)) return
    networkScope.launch {
      if (offlineBookRepository.isSaved(book.id)) {
        offlineBookRepository.removeOfflineBook(book.id)
        if (_libraryGenreFlow.value == BookGenreFilter.OFFLINE_SAVED) {
          showOfflineBooksList()
        }
        return@launch
      }
      _savingOfflineIdsFlow.value = _savingOfflineIdsFlow.value + book.id
      try {
        val text = googleBooksRepository.fetchReadableBookContent(book)
        offlineBookRepository.saveBookForOffline(book, text)
      } finally {
        _savingOfflineIdsFlow.value = _savingOfflineIdsFlow.value - book.id
      }
    }
  }

  fun saveBookReadingPage(bookId: String, pageIndex: Int) {
    networkScope.launch {
      offlineBookRepository.saveReadingPosition(bookId, pageIndex)
    }
  }

  fun setLibrarySearchLanguage(languageFilter: BookLanguageFilter?) {
    _librarySearchLanguageFlow.value = languageFilter
    val q = _librarySearchQueryFlow.value.trim()
    if (q.isNotBlank()) {
      searchLibraryBooks(q, languageFilter)
    }
  }

  fun searchLibraryBooks(
    query: String,
    languageFilter: BookLanguageFilter? = _librarySearchLanguageFlow.value,
  ) {
    _librarySearchQueryFlow.value = query
    _librarySearchLanguageFlow.value = languageFilter
    librarySearchJob?.cancel()
    val clean = query.trim()
    if (clean.isBlank()) {
      _librarySearchStateFlow.value = LibraryBooksUiState.Success(emptyList())
      return
    }
    librarySearchJob =
      networkScope.launch {
        delay(280L)
        _librarySearchStateFlow.value = LibraryBooksUiState.Loading
        val result =
          googleBooksRepository.searchBooks(
            query = clean,
            languageFilter = languageFilter,
            startIndex = 0,
            maxResults = 40,
          )
        _librarySearchStateFlow.value =
          if (result.books.isNotEmpty()) {
            LibraryBooksUiState.Success(
              books = result.books,
              isLoadingMore = false,
              canLoadMore = false,
              totalItems = result.totalItems,
            )
          } else if (result.errorMessage != null) {
            LibraryBooksUiState.Error(result.errorMessage)
          } else {
            LibraryBooksUiState.Success(books = emptyList())
          }
      }
  }

  fun openPortalUrl(url: String) {
    portalTargetFlow.value =
      PortalTarget(
        url = url.ifBlank { SchoolRepository.PORTAL_URL },
        requestNonce = System.currentTimeMillis(),
      )
    activeDestinationFlow.value = AppDestination.PORTAL
  }

  fun dismissIinMergeMessage() {
    _iinMergeMessageFlow.value = null
  }

  fun saveLocalRegistration(
    fullName: String,
    phone: String,
    login: String,
    rawPassword: String,
    email: String,
    roleLabel: String,
    areaName: String,
    latitude: Double,
    longitude: Double,
    birthDate: String = "",
    gender: String = "",
    schoolClass: String = "",
    teachingSubject: String = "",
    iin: String = "",
    experienceYears: String = "",
  ) {
    viewModelScope.launch {
      localLoginErrorFlow.value = false
      localRegErrorFlow.value = null
      var didMergeLocalAccounts = false
      val cleanIin = TeacherProfileHelper.normalizeIin(iin)
      val hadPreExistingTeacherWithSameIin =
        cleanIin.length == 12 &&
          uiState.value.teacherSchedules.any {
            TeacherProfileHelper.normalizeIin(it.iin.orEmpty()) == cleanIin
          }
      val res =
        prefsRepository.saveLocalRegistration(
          fullName = fullName,
          phone = phone,
          login = login,
          rawPassword = rawPassword,
          email = email,
          roleLabel = roleLabel,
          areaName = areaName,
          latitude = latitude,
          longitude = longitude,
          birthDate = birthDate,
          gender = gender,
          schoolClass = schoolClass,
          teachingSubject = teachingSubject,
          iin = cleanIin,
          experienceYears = experienceYears,
          onMergedNotice = { merged -> didMergeLocalAccounts = merged },
        )
      if (res.isSuccess) {
        val savedRecord = res.getOrThrow()
        if (schoolClass.isNotBlank()) {
          applyStudentClassScheduleIfPresent(schoolClass)
        }
        val (updatedTeachers, matchedTeacherId) =
          ScheduleMutationHelper.linkOrCreateTeacherByAccount(
            current = uiState.value.teacherSchedules,
            account = savedRecord,
          )
        if (matchedTeacherId != null) {
          prefsRepository.saveCustomTeachers(updatedTeachers)
          prefsRepository.updateLocalAccountTeacherFields(
            userId = savedRecord.userId,
            iin = cleanIin,
            experienceYears = experienceYears,
            linkedTeacherId = matchedTeacherId,
          )
          refreshWidgetsAndAlarms()
        }
        if (didMergeLocalAccounts || (hadPreExistingTeacherWithSameIin && matchedTeacherId != null)) {
          _iinMergeMessageFlow.value = stringsFor(uiState.value.language).iinMergedSuccessMsg
        }
      } else {
        val s = stringsFor(uiState.value.language)
        localRegErrorFlow.value =
          when (res.exceptionOrNull()?.message) {
            "DUPLICATE_PHONE" -> s.duplicatePhoneError
            "DUPLICATE_EMAIL" -> s.duplicateEmailError
            "DUPLICATE_LOGIN" -> s.duplicateLoginError
            else -> s.reservedAdminLoginError
          }
      }
    }
  }

  fun resetProfileEditState() {
    _profileEditStateFlow.value = ProfileEditUiState()
  }

  fun updateLocalProfile(
    userId: String,
    input: RegistrationFormInput,
  ) {
    val cleanUid = userId.trim()
    if (cleanUid.isBlank()) return
    val s = stringsFor(uiState.value.language)
    viewModelScope.launch {
      _profileEditStateFlow.value = ProfileEditUiState(isProcessing = true)
      val cleanIin = TeacherProfileHelper.normalizeIin(input.iin)
      val hadPreExistingTeacherWithSameIin =
        cleanIin.length == 12 &&
          uiState.value.teacherSchedules.any {
            TeacherProfileHelper.normalizeIin(it.iin.orEmpty()) == cleanIin &&
              it.linkedUserId != cleanUid
          }
      val res =
        prefsRepository.updateExistingLocalProfile(
          userId = cleanUid,
          fullName = input.fullName,
          phone = input.phone,
          email = input.email,
          roleLabel = input.roleLabel,
          areaName = input.areaName,
          latitude = input.latitude,
          longitude = input.longitude,
          birthDate = input.birthDate,
          gender = input.gender,
          schoolClass = input.schoolClass,
          teachingSubject = input.teachingSubject,
          iin = cleanIin,
          experienceYears = input.experienceYears,
        )
      if (res.isSuccess) {
        val updatedRecord = res.getOrThrow()
        if (input.schoolClass.isNotBlank()) {
          applyStudentClassScheduleIfPresent(input.schoolClass)
        }
        val (updatedTeachers, matchedTeacherId) =
          ScheduleMutationHelper.linkOrCreateTeacherByAccount(
            current = uiState.value.teacherSchedules,
            account = updatedRecord,
          )
        if (matchedTeacherId != null) {
          prefsRepository.saveCustomTeachers(updatedTeachers)
          prefsRepository.updateLocalAccountTeacherFields(
            userId = updatedRecord.userId,
            iin = cleanIin,
            experienceYears = input.experienceYears,
            linkedTeacherId = matchedTeacherId,
          )
          refreshWidgetsAndAlarms()
        }
        if (hadPreExistingTeacherWithSameIin && matchedTeacherId != null) {
          _iinMergeMessageFlow.value = s.iinMergedSuccessMsg
        }
        _profileEditStateFlow.value = ProfileEditUiState(successMessage = s.profileEditSavedMsg)
      } else {
        val errMsg =
          when (res.exceptionOrNull()?.message) {
            "DUPLICATE_PHONE" -> s.duplicatePhoneError
            "DUPLICATE_EMAIL" -> s.duplicateEmailError
            else -> s.validationErrorMsg
          }
        _profileEditStateFlow.value = ProfileEditUiState(errorMessage = errMsg)
      }
    }
  }

  fun syncTeacherProfileForGoogleAccount(
    firebaseUid: String,
    fullName: String,
    phone: String,
    email: String,
    roleLabel: String,
    teachingSubject: String,
    iin: String,
    experienceYears: String,
  ) {
    val cleanIin = TeacherProfileHelper.normalizeIin(iin)
    val isTeacher =
      roleLabel.contains("Мұғалім", ignoreCase = true) ||
        roleLabel.contains("Учител", ignoreCase = true)
    if (!isTeacher && cleanIin.length != 12) return

    viewModelScope.launch {
      val preMatchedTeacher =
        if (cleanIin.length == 12) {
          uiState.value.teacherSchedules.any {
            TeacherProfileHelper.normalizeIin(it.iin.orEmpty()) == cleanIin
          }
        } else {
          false
        }
      val tempRecord =
        LocalRegistrationRecord(
          userId = firebaseUid,
          fullName = fullName,
          phone = phone,
          login = firebaseUid,
          passwordHash = "",
          email = email,
          roleLabel = roleLabel,
          areaName = "",
          latitude = 0.0,
          longitude = 0.0,
          isLoggedIn = true,
          teachingSubject = teachingSubject,
          iin = cleanIin,
          experienceYears = experienceYears,
        )
      val (updatedTeachers, matchedTeacherId) =
        ScheduleMutationHelper.linkOrCreateTeacherByAccount(
          current = uiState.value.teacherSchedules,
          account = tempRecord,
        )
      if (matchedTeacherId != null) {
        prefsRepository.saveCustomTeachers(updatedTeachers)
        val mergedLocal =
          if (cleanIin.length == 12) {
            prefsRepository.linkAndMergeAccountsByIin(
              iin = cleanIin,
              teacherId = matchedTeacherId,
              teacherFullName = fullName,
              teacherPhone = phone,
              teacherEmail = email,
              teacherExperience = experienceYears,
            )
          } else {
            false
          }
        if (preMatchedTeacher || mergedLocal) {
          _iinMergeMessageFlow.value = stringsFor(uiState.value.language).iinMergedSuccessMsg
        }
        refreshWidgetsAndAlarms()
      }
    }
  }

  fun loginLocal(login: String, rawPassword: String) {
    val cleanLogin = login.trim()
    val hasGoogleUser =
      try {
        com.google.firebase.auth.FirebaseAuth.getInstance().currentUser != null
      } catch (_: Throwable) {
        false
      }
    val hasNonAdminLocal =
      uiState.value.localRegistration?.isLoggedIn == true && !uiState.value.isAdmin
    if (cleanLogin.equals(UserPrefsRepository.ADMIN_LOGIN, ignoreCase = true) &&
      (hasGoogleUser || hasNonAdminLocal)
    ) {
      localLoginErrorFlow.value = true
      return
    }
    viewModelScope.launch {
      val ok = prefsRepository.loginLocal(login, rawPassword)
      localLoginErrorFlow.value = !ok
      if (ok) {
        if (cleanLogin.equals(UserPrefsRepository.ZAVUCH_LOGIN, ignoreCase = true)) {
          _zavuchPanelUnlocked.value = true
          prefsRepository.setZavuchPanelUnlocked(true)
        }
        val activeClass = prefsRepository.localRegistrationFlow.first()?.schoolClass.orEmpty()
        if (activeClass.isNotBlank()) {
          applyStudentClassScheduleIfPresent(activeClass)
        }
      }
    }
  }

  fun unlockZavuchPanel(login: String, rawPassword: String): Boolean {
    val ok = UserPrefsRepository.verifyZavuchCredentials(login, rawPassword)
    if (ok) {
      _zavuchPanelUnlocked.value = true
      viewModelScope.launch {
        prefsRepository.setZavuchPanelUnlocked(true)
      }
    }
    return ok
  }

  fun lockZavuchPanel() {
    _zavuchPanelUnlocked.value = false
    viewModelScope.launch {
      prefsRepository.setZavuchPanelUnlocked(false)
    }
  }

  fun resetPasswordChangeState() {
    _passwordChangeStateFlow.value = PasswordChangeUiState()
  }

  fun changeLocalPassword(
    userId: String,
    currentPassword: String,
    newPassword: String,
    confirmPassword: String,
  ) {
    val strings = stringsFor(uiState.value.language)
    val cleanNew = newPassword.trim()
    if (cleanNew.length < 4 || cleanNew != confirmPassword.trim()) {
      _passwordChangeStateFlow.value =
        PasswordChangeUiState(errorMessage = strings.recoveryPasswordMismatchError)
      return
    }
    viewModelScope.launch {
      _passwordChangeStateFlow.value = PasswordChangeUiState(isProcessing = true)
      val res = prefsRepository.changeLocalAccountPassword(userId, currentPassword, cleanNew)
      _passwordChangeStateFlow.value =
        if (res.isSuccess) {
          PasswordChangeUiState(successMessage = strings.profilePasswordChangedSuccess)
        } else {
          val err =
            if (res.exceptionOrNull()?.message == "WRONG_CURRENT_PASSWORD") {
              strings.profileWrongCurrentPasswordError
            } else {
              strings.recoveryPasswordMismatchError
            }
          PasswordChangeUiState(errorMessage = err)
        }
    }
  }

  fun clearLocalErrors() {
    localLoginErrorFlow.value = false
    localRegErrorFlow.value = null
  }

  fun logoutLocal() {
    viewModelScope.launch {
      localLoginErrorFlow.value = false
      localRegErrorFlow.value = null
      _zavuchPanelUnlocked.value = false
      prefsRepository.logoutLocal()
      prefsRepository.setLockScreenWidgetEnabled(false)
      LockScreenScheduleNotifier.cancel(getApplication())
      KuikenScheduleWidget.updateAllWidgets(getApplication())
      KuikenTeacherWidget.updateAllWidgets(getApplication())
      KuikenKmzhWidget.updateAllWidgets(getApplication())
      KuikenDailyLessonWidget.updateAllWidgets(getApplication(), resetDayToToday = true)
    }
  }

  fun syncActiveWidgetUserId(userId: String?) {
    viewModelScope.launch(Dispatchers.IO) {
      val cleanTarget = userId?.trim()?.takeIf { it.isNotBlank() }
      val currentWidgetUid = prefsRepository.activeWidgetUserIdFlow.first()?.trim()?.takeIf { it.isNotBlank() }
      if (cleanTarget == currentWidgetUid) {
        return@launch
      }
      prefsRepository.setActiveWidgetUserId(cleanTarget)
      if (cleanTarget == null) {
        prefsRepository.setLockScreenWidgetEnabled(false)
        LockScreenScheduleNotifier.cancel(getApplication())
      }
      KuikenScheduleWidget.updateAllWidgets(getApplication())
      KuikenTeacherWidget.updateAllWidgets(getApplication())
      KuikenKmzhWidget.updateAllWidgets(getApplication())
      KuikenDailyLessonWidget.updateAllWidgets(getApplication(), resetDayToToday = true)
    }
  }

  fun selectPersonalTeacher(userId: String, teacherId: Int?) {
    val cleanUid = userId.trim()
    if (cleanUid.isBlank()) return
    viewModelScope.launch {
      prefsRepository.setPersonalTeacherForUser(cleanUid, teacherId)
      KuikenDailyLessonWidget.updateAllWidgets(getApplication())
      KuikenTeacherWidget.updateAllWidgets(getApplication(), forcedTeacherId = teacherId)
      LockScreenScheduleNotifier.refreshFromPrefs(getApplication())
    }
  }

  fun requestOpenProfileTab(tabIndex: Int) {
    _requestedProfileTabFlow.value = tabIndex.coerceIn(0, 6)
  }

  fun consumeRequestedProfileTab() {
    _requestedProfileTabFlow.value = null
  }

  fun upsertPersonalTempLesson(
    userId: String,
    existingId: String?,
    startDateIso: String,
    endDateIso: String,
    dayIndex: Int,
    lessonNumber: Int,
    shift: Int,
    subject: String,
    className: String,
    room: String,
  ) {
    val cleanUid = userId.trim()
    val cleanSubject = subject.trim()
    val cleanClass = className.trim()
    if (cleanUid.isBlank() || cleanSubject.isBlank() || cleanClass.isBlank()) return

    val cleanShift = if (shift == 2) 2 else 1
    val cleanNum = lessonNumber.coerceIn(1, 10)
    val cleanDay = dayIndex.coerceIn(0, 4)
    val range =
      PersonalScheduleHelper.resolvePeriodRange(
        shift = cleanShift,
        lessonNumber = cleanNum,
        firstShift = latestFirstShift,
        secondShift = latestSecondShift,
      )
    val itemId = existingId?.takeIf { it.isNotBlank() } ?: "tmp_${System.currentTimeMillis()}"
    val item =
      PersonalTempLesson(
        id = itemId,
        userId = cleanUid,
        startDateIso = startDateIso.trim().ifBlank { PersonalScheduleHelper.todayIso() },
        endDateIso = endDateIso.trim().ifBlank { PersonalScheduleHelper.todayIso() },
        dayIndex = cleanDay,
        lessonNumber = cleanNum,
        shift = cleanShift,
        timeRange = range,
        subject = cleanSubject,
        className = cleanClass,
        room = room.trim(),
      )
    viewModelScope.launch {
      prefsRepository.upsertPersonalTempLesson(item)
      KuikenTeacherWidget.updateAllWidgets(getApplication())
      KuikenDailyLessonWidget.updateAllWidgets(getApplication())
      LockScreenScheduleNotifier.refreshFromPrefs(getApplication())
    }
  }

  fun importTempTeacherClassSchedule(
    userId: String,
    teacherId: Int,
    className: String,
    startDateIso: String,
    endDateIso: String,
  ) {
    val cleanUid = userId.trim()
    val cleanClass = className.trim()
    if (cleanUid.isBlank() || cleanClass.isBlank()) return
    val teacher = uiState.value.teacherSchedules.firstOrNull { it.teacherId == teacherId } ?: return
    val normalizedStart = startDateIso.trim().ifBlank { PersonalScheduleHelper.todayIso() }
    val normalizedEnd = endDateIso.trim().ifBlank { normalizedStart }
    val builtLessons =
      PersonalScheduleHelper.buildTempLessonsFromTeacherClass(
        userId = cleanUid,
        teacher = teacher,
        className = cleanClass,
        startDateIso = normalizedStart,
        endDateIso = normalizedEnd,
        firstShiftPeriods = latestFirstShift,
        secondShiftPeriods = latestSecondShift,
      )
    if (builtLessons.isEmpty()) return
    viewModelScope.launch {
      prefsRepository.pruneExpiredPersonalTempLessons(PersonalScheduleHelper.todayIso())
      prefsRepository.upsertPersonalTempLessonsBatch(builtLessons)
      KuikenTeacherWidget.updateAllWidgets(getApplication())
      KuikenDailyLessonWidget.updateAllWidgets(getApplication())
      LockScreenScheduleNotifier.refreshFromPrefs(getApplication())
    }
  }

  fun deletePersonalTempLesson(id: String) {
    if (id.isBlank()) return
    viewModelScope.launch {
      prefsRepository.deletePersonalTempLesson(id)
      KuikenTeacherWidget.updateAllWidgets(getApplication())
      KuikenDailyLessonWidget.updateAllWidgets(getApplication())
      LockScreenScheduleNotifier.refreshFromPrefs(getApplication())
    }
  }

  fun moveOrSwapPersonalLesson(
    userId: String,
    sourceItem: MergedPersonalLesson,
    targetDayIndex: Int,
    targetLessonNumber: Int,
    targetShift: Int,
    occupyingItem: MergedPersonalLesson?,
  ) {
    if (userId.isBlank()) return
    viewModelScope.launch {
      val currentUserSwaps = uiState.value.personalSwaps.filter { it.userId == userId }
      val updated =
        PersonalScheduleHelper.applyMoveOrSwap(
          userId = userId,
          currentSwaps = currentUserSwaps,
          sourceItem = sourceItem,
          targetDayIndex = targetDayIndex,
          targetLessonNumber = targetLessonNumber,
          targetShift = targetShift,
          occupyingItem = occupyingItem,
        )
      prefsRepository.savePersonalSwaps(userId, updated)
      KuikenTeacherWidget.updateAllWidgets(getApplication())
      KuikenDailyLessonWidget.updateAllWidgets(getApplication())
      LockScreenScheduleNotifier.refreshFromPrefs(getApplication())
    }
  }

  fun resetPersonalSwaps(userId: String) {
    if (userId.isBlank()) return
    viewModelScope.launch {
      prefsRepository.resetPersonalSwapsForUser(userId)
      KuikenTeacherWidget.updateAllWidgets(getApplication())
      KuikenDailyLessonWidget.updateAllWidgets(getApplication())
      LockScreenScheduleNotifier.refreshFromPrefs(getApplication())
    }
  }

  fun clearKmzhScanState() {
    _kmzhScanState.value = KmzhAiScanState.Idle
  }

  fun scanAndSaveKmzhPdf(
    userId: String,
    sourcePdfUri: Uri,
    defaultSubject: String,
  ) {
    val cleanUid = userId.trim()
    if (cleanUid.isBlank()) return
    kmzhScanJob?.cancel()
    kmzhScanJob =
      viewModelScope.launch {
        var copiedFilePath = ""
        try {
          val copyRes =
            prefsRepository.copyPdfToInternalStorage(
              planId = "kmzh_ai_${System.currentTimeMillis()}",
              sourceUri = sourcePdfUri,
            )
          if (copyRes.isFailure) {
            _kmzhScanState.value =
              KmzhAiScanState.Error(stringsFor(uiState.value.language).kmzhPdfReadError)
            return@launch
          }
          val (pdfName, pdfPath) = copyRes.getOrThrow()
          copiedFilePath = pdfPath
          _kmzhScanState.value = KmzhAiScanState.Scanning(pdfName)

          val extractedPlans =
            KmzhPdfAiAnalyzer.analyzePdf(
              userId = cleanUid,
              pdfFileName = pdfName,
              pdfInternalPath = pdfPath,
              defaultSubject = defaultSubject.trim(),
              onProgress = { curPage, totPages, count ->
                _kmzhScanState.value =
                  KmzhAiScanState.Scanning(
                    fileName = pdfName,
                    currentPage = curPage,
                    totalPages = totPages,
                    extractedCount = count,
                  )
              },
            )

          prefsRepository.upsertShortTermPlansBatch(extractedPlans)
          KuikenKmzhWidget.updateAllWidgets(getApplication())
          KuikenDailyLessonWidget.updateAllWidgets(getApplication())
          LockScreenScheduleNotifier.refreshFromPrefs(getApplication())
          _kmzhScanState.value = KmzhAiScanState.Success(extractedPlans.size, pdfName)
        } catch (e: TimeoutCancellationException) {
          if (copiedFilePath.isNotBlank()) runCatching { File(copiedFilePath).delete() }
          Log.e("MainViewModel", "KMZH PDF AI scan timed out", e)
          _kmzhScanState.value =
            KmzhAiScanState.Error("Уақыт асып кетті. Интернетті тексеріп қайта көріңіз.")
        } catch (e: CancellationException) {
          if (copiedFilePath.isNotBlank()) runCatching { File(copiedFilePath).delete() }
          throw e
        } catch (e: Exception) {
          if (copiedFilePath.isNotBlank()) runCatching { File(copiedFilePath).delete() }
          Log.e(
            "MainViewModel",
            "KMZH PDF AI scan failed: ${KmzhPdfAiAnalyzer.describeCauseChain(e)}",
            e,
          )
          _kmzhScanState.value =
            KmzhAiScanState.Error(
              KmzhPdfAiAnalyzer.toUserFriendlyErrorMessage(
                e = e,
                fallbackMessage = stringsFor(uiState.value.language).kmzhAiEmptyError,
              )
            )
        }
      }
  }

  fun clearQmzhVerifyState() {
    _qmzhVerifyState.value = QmzhVerifyUiState.Idle
  }

  fun verifyAndUploadQmzh(
    userId: String,
    ownerName: String,
    sourceUri: Uri,
    canSyncCloud: Boolean,
    overrideClassName: String = "",
    targetDateIso: String = "",
    targetSubject: String = "",
  ) {
    val cleanUid = userId.trim()
    if (cleanUid.isBlank()) return
    qmzhVerifyJob?.cancel()
    qmzhVerifyJob =
      viewModelScope.launch {
        var copiedFilePath = ""
        var copiedFileName = ""
        var generatedPdfPath = ""
        try {
          val submissionId = "qmzh_${System.currentTimeMillis()}"
          val copyRes =
            prefsRepository.copyQmzhFileToInternalStorage(
              submissionId = submissionId,
              sourceUri = sourceUri,
            )
          if (copyRes.isFailure) {
            _qmzhVerifyState.value =
              QmzhVerifyUiState.Error(
                fileName = "",
                message =
                  copyRes.exceptionOrNull()?.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "ҚМЖ құжатын оқу мүмкін болмады. Тек PDF, .docx немесе .doc таңдаңыз.",
              )
            return@launch
          }
          val (fileName, filePath, ext) = copyRes.getOrThrow()
          copiedFileName = fileName
          copiedFilePath = filePath
          _qmzhVerifyState.value =
            QmzhVerifyUiState.Verifying(
              fileName = fileName,
              stageHint = stringsFor(uiState.value.language).planner.qmzhCheckingTitle,
            )

          val checkResult =
            QmzhDocumentVerifier.verifyDocument(
              filePath = filePath,
              fileName = fileName,
              fileExtension = ext,
              expectedTeacherName = ownerName.trim(),
              onStage = { stage ->
                _qmzhVerifyState.value =
                  QmzhVerifyUiState.Verifying(fileName = fileName, stageHint = stage)
              },
            )

          if (!checkResult.isAllValid) {
            // Reject invalid document and delete temporary copied file.
            runCatching { File(filePath).delete() }
            _qmzhVerifyState.value =
              QmzhVerifyUiState.Rejected(fileName = fileName, result = checkResult)
            return@launch
          }

          val now = System.currentTimeMillis()
          val resolvedClass =
            overrideClassName.trim().ifBlank { checkResult.className.trim() }
          val resolvedDate =
            targetDateIso.trim().ifBlank { checkResult.dateCheck.extractedValue }
          val resolvedSubject =
            targetSubject.trim().ifBlank { checkResult.subject }
          val draftBase =
            QmzhSubmission(
              id = submissionId,
              userId = cleanUid,
              ownerName = ownerName.trim().ifBlank { checkResult.teacherNameCheck.extractedValue },
              teacherName = checkResult.teacherNameCheck.extractedValue,
              dateIso = resolvedDate,
              className = resolvedClass,
              subject = resolvedSubject,
              topic = checkResult.topicCheck.extractedValue,
              learningObjective = checkResult.learningObjectiveCheck.extractedValue,
              lessonObjective = checkResult.lessonObjectiveCheck.extractedValue,
              fileName = fileName,
              mimeType = QmzhAccessHelper.mimeTypeForExtension(ext),
              fileExtension = ext,
              internalFilePath = filePath,
              aiVerified = true,
              reviewStatus = QmzhReviewStatus.PENDING,
              zavuchComment = "",
              syncedToCloud = false,
              createdAtMillis = now,
              updatedAtMillis = now,
            )

          _qmzhVerifyState.value =
            QmzhVerifyUiState.Verifying(
              fileName = fileName,
              stageHint = "Завуч көруі үшін PDF нұсқасы дайындалуда...",
            )
          val extractedText =
            if (ext.equals("pdf", ignoreCase = true)) ""
            else QmzhDocumentVerifier.extractDocumentTextForPdf(filePath, ext)
          val docxBlocks =
            if (ext.equals("docx", ignoreCase = true)) {
              QmzhDocumentVerifier.extractDocxBlocksForPdf(filePath, ext)
            } else emptyList()
          val preparedPdf =
            runCatching {
              com.example.data.QmzhPdfExporter.prepareSubmissionPdf(draftBase, extractedText, docxBlocks)
            }.getOrNull()
          if (preparedPdf != null && preparedPdf.pdfFilePath != filePath) {
            generatedPdfPath = preparedPdf.pdfFilePath
          }
          val draft = draftBase.copy(pdfFilePath = preparedPdf?.pdfFilePath.orEmpty())

          var cloudSynced = false
          var cloudNote = ""
          if (canSyncCloud) {
            val uploadRes =
              qmzhCloudRepository.uploadSubmission(
                submission = draft,
                pdfBase64 = preparedPdf?.pdfBase64.orEmpty(),
                pdfFileName = preparedPdf?.pdfFileName.orEmpty(),
              )
            if (uploadRes.isSuccess) {
              cloudSynced = true
            } else {
              val errMsg = uploadRes.exceptionOrNull()?.localizedMessage?.take(120).orEmpty()
              cloudNote =
                if (errMsg.isNotBlank()) "Бұлтқа жіберілмеді: $errMsg (телефонда сақталды)."
                else "Бұлтқа жіберу кезінде қате болды; телефонда сақталды."
              Log.w("MainViewModel", "ҚМЖ cloud sync failed", uploadRes.exceptionOrNull())
            }
          } else {
            cloudNote = "ҚМЖ папкаңызға сәтті сақталды."
          }
          val finalSubmission = draft.copy(syncedToCloud = cloudSynced)
          prefsRepository.upsertQmzhSubmission(finalSubmission)
          _qmzhVerifyState.value =
            QmzhVerifyUiState.Saved(
              submission = finalSubmission,
              syncedToCloud = cloudSynced,
              cloudNote = cloudNote,
            )
        } catch (e: TimeoutCancellationException) {
          if (copiedFilePath.isNotBlank()) runCatching { File(copiedFilePath).delete() }
          if (generatedPdfPath.isNotBlank()) runCatching { File(generatedPdfPath).delete() }
          _qmzhVerifyState.value =
            QmzhVerifyUiState.Error(
              fileName = copiedFileName,
              message = "Уақыт асып кетті. Интернет байланысын тексеріп қайта көріңіз.",
            )
        } catch (e: CancellationException) {
          if (copiedFilePath.isNotBlank()) runCatching { File(copiedFilePath).delete() }
          if (generatedPdfPath.isNotBlank()) runCatching { File(generatedPdfPath).delete() }
          throw e
        } catch (e: Exception) {
          if (copiedFilePath.isNotBlank()) runCatching { File(copiedFilePath).delete() }
          if (generatedPdfPath.isNotBlank()) runCatching { File(generatedPdfPath).delete() }
          Log.e("MainViewModel", "ҚМЖ verification failed", e)
          _qmzhVerifyState.value =
            QmzhVerifyUiState.Error(
              fileName = copiedFileName,
              message =
                KmzhPdfAiAnalyzer.toUserFriendlyErrorMessage(
                  e = e,
                  fallbackMessage = "ҚМЖ тексеру кезінде қате шықты. Қайта көріңіз.",
                ),
            )
        }
      }
  }

  fun moveQmzhToTrash(
    submissionId: String,
    syncedToCloud: Boolean,
    canSyncCloud: Boolean,
    onComplete: (Result<Unit>) -> Unit = {},
  ) {
    viewModelScope.launch {
      prefsRepository.moveQmzhToTrash(submissionId, trashedBy = "teacher")
      val res =
        if (syncedToCloud && canSyncCloud) {
          qmzhCloudRepository.moveToTrash(submissionId, trashedBy = "teacher")
        } else {
          Result.success(Unit)
        }
      onComplete(res)
    }
  }

  fun restoreQmzhFromTrash(
    submissionId: String,
    syncedToCloud: Boolean,
    canSyncCloud: Boolean,
    onComplete: (Result<Unit>) -> Unit = {},
  ) {
    viewModelScope.launch {
      prefsRepository.restoreQmzhFromTrash(submissionId)
      val res =
        if (syncedToCloud && canSyncCloud) {
          qmzhCloudRepository.restoreFromTrash(submissionId)
        } else {
          Result.success(Unit)
        }
      onComplete(res)
    }
  }

  fun syncPendingLocalQmzhToCloud(googleUid: String, localUserId: String = "") {
    val uid = googleUid.trim()
    val localUid = localUserId.trim()
    if (uid.isBlank()) return
    viewModelScope.launch {
      val pending =
        prefsRepository.qmzhSubmissionsFlow.first().filter { item ->
          val matchesAccount =
            item.userId == uid || (localUid.isNotBlank() && item.userId == localUid)
          matchesAccount && !item.syncedToCloud && item.aiVerified && !item.trashed
        }
      for (item in pending) {
        val migrated = if (item.userId != uid) item.copy(userId = uid) else item
        val extracted =
          if (migrated.fileExtension.equals("pdf", ignoreCase = true)) ""
          else QmzhDocumentVerifier.extractDocumentTextForPdf(migrated.internalFilePath, migrated.fileExtension)
        val docxBlocks =
          if (migrated.fileExtension.equals("docx", ignoreCase = true)) {
            QmzhDocumentVerifier.extractDocxBlocksForPdf(migrated.internalFilePath, migrated.fileExtension)
          } else emptyList()
        val prepared =
          runCatching {
            com.example.data.QmzhPdfExporter.prepareSubmissionPdf(migrated, extracted, docxBlocks)
          }.getOrNull()
        val uploadRes =
          qmzhCloudRepository.uploadSubmission(
            submission = migrated.copy(pdfFilePath = prepared?.pdfFilePath ?: migrated.pdfFilePath),
            pdfBase64 = prepared?.pdfBase64.orEmpty(),
            pdfFileName = prepared?.pdfFileName.orEmpty(),
          )
        if (uploadRes.isSuccess) {
          prefsRepository.upsertQmzhSubmission(
            migrated.copy(
              syncedToCloud = true,
              pdfFilePath = prepared?.pdfFilePath ?: migrated.pdfFilePath,
            )
          )
        } else {
          Log.w("MainViewModel", "Pending ҚМЖ retry failed: ${migrated.id}", uploadRes.exceptionOrNull())
        }
      }
    }
  }

  fun uploadSingleQmzhToCloud(
    submission: QmzhSubmission,
    onComplete: (Result<Unit>) -> Unit,
  ) {
    viewModelScope.launch {
      val extracted =
        if (submission.fileExtension.equals("pdf", ignoreCase = true)) ""
        else QmzhDocumentVerifier.extractDocumentTextForPdf(submission.internalFilePath, submission.fileExtension)
      val docxBlocks =
        if (submission.fileExtension.equals("docx", ignoreCase = true)) {
          QmzhDocumentVerifier.extractDocxBlocksForPdf(submission.internalFilePath, submission.fileExtension)
        } else emptyList()
      val prepared =
        runCatching {
          com.example.data.QmzhPdfExporter.prepareSubmissionPdf(submission, extracted, docxBlocks)
        }.getOrNull()
      val uploadRes =
        qmzhCloudRepository.uploadSubmission(
          submission = submission.copy(pdfFilePath = prepared?.pdfFilePath ?: submission.pdfFilePath),
          pdfBase64 = prepared?.pdfBase64.orEmpty(),
          pdfFileName = prepared?.pdfFileName.orEmpty(),
        )
      if (uploadRes.isSuccess) {
        prefsRepository.upsertQmzhSubmission(
          submission.copy(
            syncedToCloud = true,
            pdfFilePath = prepared?.pdfFilePath ?: submission.pdfFilePath,
          )
        )
      } else {
        Log.w("MainViewModel", "Manual ҚМЖ cloud sync failed: ${submission.id}", uploadRes.exceptionOrNull())
      }
      onComplete(uploadRes)
    }
  }

  fun syncQmzhCloudReviews(userId: String, docs: List<QmzhCloudDoc>) {
    if (userId.isBlank() || docs.isEmpty()) return
    viewModelScope.launch {
      val map =
        docs.mapNotNull { doc ->
          val id = doc.id.trim()
          if (id.isBlank()) null
          else id to
            UserPrefsRepository.QmzhCloudSyncPatch(
              status = QmzhReviewStatus.fromKey(doc.reviewStatus),
              comment = doc.zavuchComment,
              trashed = doc.trashed,
              trashedAtMillis = doc.trashedAt?.toDate()?.time ?: 0L,
              trashedBy = doc.trashedBy,
            )
        }.toMap()
      val newlyReviewed = prefsRepository.mergeQmzhCloudReviews(userId = userId, cloudUpdates = map)
      newlyReviewed.forEach { item ->
        com.example.notifications.QmzhReviewNotifier.notifyReviewed(
          context = getApplication(),
          submissionId = item.id,
          topic = item.topic.ifBlank { item.fileName },
          className = item.className,
          status = item.reviewStatus,
          comment = item.zavuchComment,
        )
      }
    }
  }

  fun reviewSchoolQmzh(
    submissionId: String,
    status: QmzhReviewStatus,
    comment: String,
    onComplete: (Result<Unit>) -> Unit,
  ) {
    viewModelScope.launch {
      val res = qmzhCloudRepository.updateZavuchReview(submissionId, status, comment)
      onComplete(res)
    }
  }

  fun trashCloudQmzhAsZavuch(
    submissionId: String,
    onComplete: (Result<Unit>) -> Unit,
  ) {
    viewModelScope.launch {
      val res = qmzhCloudRepository.moveToTrash(submissionId, trashedBy = "zavuch")
      if (res.isSuccess) {
        prefsRepository.moveQmzhToTrash(submissionId, trashedBy = "zavuch")
      }
      onComplete(res)
    }
  }

  fun restoreCloudQmzhAsZavuch(
    submissionId: String,
    onComplete: (Result<Unit>) -> Unit,
  ) {
    viewModelScope.launch {
      val res = qmzhCloudRepository.restoreFromTrash(submissionId)
      if (res.isSuccess) {
        prefsRepository.restoreQmzhFromTrash(submissionId)
      }
      onComplete(res)
    }
  }

  fun upsertShortTermPlan(
    userId: String,
    existingId: String?,
    dateIso: String,
    subject: String,
    className: String,
    topic: String,
    objective: String,
    sourcePdfUri: Uri?,
    existingPdfFileName: String,
    existingPdfInternalPath: String,
    removePdf: Boolean,
    onError: () -> Unit = {},
    onSuccess: () -> Unit = {},
  ) {
    val cleanUid = userId.trim()
    val cleanSubject = subject.trim()
    val cleanTopic = topic.trim()
    if (cleanUid.isBlank() || cleanSubject.isBlank() || cleanTopic.isBlank()) return

    val planId = existingId?.takeIf { it.isNotBlank() } ?: "kmzh_${System.currentTimeMillis()}"
    viewModelScope.launch {
      var finalPdfName = if (removePdf) "" else existingPdfFileName
      var finalPdfPath = if (removePdf) "" else existingPdfInternalPath

      if (sourcePdfUri != null) {
        val copyRes = prefsRepository.copyPdfToInternalStorage(planId, sourcePdfUri)
        if (copyRes.isFailure) {
          onError()
          return@launch
        }
        val (name, path) = copyRes.getOrThrow()
        finalPdfName = name
        finalPdfPath = path
      }

      if (removePdf && existingPdfInternalPath.isNotBlank()) {
        runCatching { File(existingPdfInternalPath).delete() }
      }

      val plan =
        ShortTermPlanItem(
          id = planId,
          userId = cleanUid,
          dateIso = dateIso.trim().ifBlank { PersonalScheduleHelper.todayIso() },
          subject = cleanSubject,
          className = className.trim(),
          topic = cleanTopic,
          objective = objective.trim(),
          pdfFileName = finalPdfName,
          pdfInternalPath = finalPdfPath,
          updatedAtMillis = System.currentTimeMillis(),
        )
      prefsRepository.upsertShortTermPlan(plan)
      KuikenKmzhWidget.updateAllWidgets(getApplication())
      KuikenDailyLessonWidget.updateAllWidgets(getApplication())
      LockScreenScheduleNotifier.refreshFromPrefs(getApplication())
      onSuccess()
    }
  }

  fun deleteShortTermPlan(id: String) {
    if (id.isBlank()) return
    viewModelScope.launch {
      prefsRepository.deleteShortTermPlan(id)
      KuikenKmzhWidget.updateAllWidgets(getApplication())
      KuikenDailyLessonWidget.updateAllWidgets(getApplication())
      LockScreenScheduleNotifier.refreshFromPrefs(getApplication())
    }
  }

  fun deleteShortTermPlanGroup(userId: String, ids: List<String>) {
    val cleanUid = userId.trim()
    if (cleanUid.isBlank() || ids.isEmpty()) return
    viewModelScope.launch {
      prefsRepository.deleteShortTermPlanGroup(cleanUid, ids.toSet())
      KuikenKmzhWidget.updateAllWidgets(getApplication())
      KuikenDailyLessonWidget.updateAllWidgets(getApplication())
      LockScreenScheduleNotifier.refreshFromPrefs(getApplication())
    }
  }

  fun updateShortTermPlanGroup(
    userId: String,
    ids: List<String>,
    newCustomTitle: String,
    newClassName: String,
    newSubject: String? = null,
  ) {
    val cleanUid = userId.trim()
    if (cleanUid.isBlank() || ids.isEmpty()) return
    viewModelScope.launch {
      prefsRepository.updateShortTermPlanGroup(
        userId = cleanUid,
        ids = ids.toSet(),
        newCustomTitle = newCustomTitle,
        newClassName = newClassName,
        newSubject = newSubject,
      )
      KuikenKmzhWidget.updateAllWidgets(getApplication())
      KuikenDailyLessonWidget.updateAllWidgets(getApplication())
      LockScreenScheduleNotifier.refreshFromPrefs(getApplication())
    }
  }

  fun deleteAllNonAdminLocalAccounts() {
    viewModelScope.launch {
      localLoginErrorFlow.value = false
      localRegErrorFlow.value = null
      prefsRepository.deleteAllNonAdminLocalAccounts()
    }
  }

  fun markCloudNonAdminPurgeDone() {
    viewModelScope.launch {
      prefsRepository.markCloudNonAdminPurgeDone()
    }
  }

  fun navigateToHomeAuth() {
    activeDestinationFlow.value = AppDestination.HOME
    authFocusNonceFlow.value = System.currentTimeMillis()
  }

  fun saveTestAttempt(attempt: TestAttemptRecord) {
    viewModelScope.launch {
      prefsRepository.addTestAttempt(attempt)
    }
  }

  fun clearTestHistory(userId: String) {
    if (userId.isBlank()) return
    viewModelScope.launch {
      prefsRepository.clearTestHistory(userId)
    }
  }

  fun resetPasswordRecoveryState() {
    activeOtpHash = null
    activeOtpSalt = null
    _recoveryStateFlow.value = PasswordRecoveryUiState()
  }

  fun startPasswordRecovery(identifier: String, preferredChannel: RecoveryChannel) {
    val cleanId = identifier.trim()
    val strings = stringsFor(uiState.value.language)
    if (cleanId.isBlank()) {
      _recoveryStateFlow.value =
        _recoveryStateFlow.value.copy(
          identifierInput = identifier,
          errorMessage = strings.recoveryAccountNotFoundError,
        )
      return
    }
    viewModelScope.launch {
      _recoveryStateFlow.value =
        _recoveryStateFlow.value.copy(
          identifierInput = cleanId,
          isProcessing = true,
          errorMessage = null,
        )
      val matched = prefsRepository.findLocalAccountForRecovery(cleanId)
      if (matched == null) {
        _recoveryStateFlow.value =
          _recoveryStateFlow.value.copy(
            isProcessing = false,
            errorMessage = strings.recoveryAccountNotFoundError,
          )
        return@launch
      }
      val hasPhone = UserPrefsRepository.normalizePhone(matched.phone).length >= 7
      val hasEmail = matched.email.contains("@") && matched.email.contains(".")
      val effectiveChannel =
        when {
          preferredChannel == RecoveryChannel.PHONE && hasPhone -> RecoveryChannel.PHONE
          preferredChannel == RecoveryChannel.EMAIL && hasEmail -> RecoveryChannel.EMAIL
          hasPhone -> RecoveryChannel.PHONE
          hasEmail -> RecoveryChannel.EMAIL
          else -> null
        }
      if (effectiveChannel == null) {
        _recoveryStateFlow.value =
          _recoveryStateFlow.value.copy(
            isProcessing = false,
            errorMessage = strings.recoveryChannelMissingError,
          )
        return@launch
      }
      issueOtpChallenge(
        userId = matched.userId,
        fullName = matched.fullName,
        maskedPhone = UserPrefsRepository.maskPhone(matched.phone),
        maskedEmail = UserPrefsRepository.maskEmail(matched.email),
        hasPhone = hasPhone,
        hasEmail = hasEmail,
        channel = effectiveChannel,
        identifierInput = cleanId,
      )
    }
  }

  fun switchRecoveryChannel(channel: RecoveryChannel) {
    val cur = _recoveryStateFlow.value
    val strings = stringsFor(uiState.value.language)
    val allowed =
      when (channel) {
        RecoveryChannel.PHONE -> cur.hasPhone
        RecoveryChannel.EMAIL -> cur.hasEmail
      }
    if (!allowed) {
      _recoveryStateFlow.value = cur.copy(errorMessage = strings.recoveryChannelMissingError)
      return
    }
    val uid = cur.matchedUserId ?: return
    issueOtpChallenge(
      userId = uid,
      fullName = cur.matchedFullName.orEmpty(),
      maskedPhone = cur.maskedPhone,
      maskedEmail = cur.maskedEmail,
      hasPhone = cur.hasPhone,
      hasEmail = cur.hasEmail,
      channel = channel,
      identifierInput = cur.identifierInput,
    )
  }

  fun resendRecoveryOtp() {
    val cur = _recoveryStateFlow.value
    val uid = cur.matchedUserId ?: return
    issueOtpChallenge(
      userId = uid,
      fullName = cur.matchedFullName.orEmpty(),
      maskedPhone = cur.maskedPhone,
      maskedEmail = cur.maskedEmail,
      hasPhone = cur.hasPhone,
      hasEmail = cur.hasEmail,
      channel = cur.channel,
      identifierInput = cur.identifierInput,
    )
  }

  fun verifyRecoveryOtp(codeInput: String) {
    val cur = _recoveryStateFlow.value
    val strings = stringsFor(uiState.value.language)
    val cleanCode = codeInput.filter { it.isDigit() }
    val now = System.currentTimeMillis()
    val expectedHash = activeOtpHash
    val salt = activeOtpSalt
    if (expectedHash == null || salt == null || now > cur.expiresAtMillis || cur.remainingAttempts <= 0) {
      _recoveryStateFlow.value = cur.copy(errorMessage = strings.recoveryInvalidCodeError)
      return
    }
    val actualHash = hashOtp(salt, cleanCode)
    if (cleanCode.length != 6 || actualHash != expectedHash) {
      _recoveryStateFlow.value =
        cur.copy(
          remainingAttempts = (cur.remainingAttempts - 1).coerceAtLeast(0),
          errorMessage = strings.recoveryInvalidCodeError,
        )
      return
    }
    activeOtpHash = null
    activeOtpSalt = null
    _recoveryStateFlow.value =
      cur.copy(
        step = RecoveryStep.NEW_PASSWORD,
        inAppCodePreview = null,
        errorMessage = null,
      )
  }

  fun completePasswordRecovery(newPassword: String, confirmPassword: String) {
    val cur = _recoveryStateFlow.value
    val strings = stringsFor(uiState.value.language)
    val cleanNew = newPassword.trim()
    val cleanConfirm = confirmPassword.trim()
    val uid = cur.matchedUserId
    if (uid.isNullOrBlank() || cleanNew.length < 4 || cleanNew != cleanConfirm) {
      _recoveryStateFlow.value = cur.copy(errorMessage = strings.recoveryPasswordMismatchError)
      return
    }
    viewModelScope.launch {
      _recoveryStateFlow.value = cur.copy(isProcessing = true, errorMessage = null)
      val res = prefsRepository.resetLocalAccountPassword(uid, cleanNew)
      if (res.isSuccess) {
        localLoginErrorFlow.value = false
        localRegErrorFlow.value = null
        _recoveryStateFlow.value =
          _recoveryStateFlow.value.copy(
            step = RecoveryStep.SUCCESS,
            isProcessing = false,
            errorMessage = null,
          )
      } else {
        _recoveryStateFlow.value =
          _recoveryStateFlow.value.copy(
            isProcessing = false,
            errorMessage = strings.recoveryAccountNotFoundError,
          )
      }
    }
  }

  private fun issueOtpChallenge(
    userId: String,
    fullName: String,
    maskedPhone: String,
    maskedEmail: String,
    hasPhone: Boolean,
    hasEmail: Boolean,
    channel: RecoveryChannel,
    identifierInput: String,
  ) {
    val code = "%06d".format(otpSecureRandom.nextInt(1_000_000))
    val saltBytes = ByteArray(16).also { otpSecureRandom.nextBytes(it) }
    val salt = saltBytes.joinToString("") { "%02x".format(it) }
    activeOtpSalt = salt
    activeOtpHash = hashOtp(salt, code)
    val expiresAt = System.currentTimeMillis() + 5 * 60_000L

    maybePostOtpNotification(code)

    _recoveryStateFlow.value =
      PasswordRecoveryUiState(
        step = RecoveryStep.VERIFY_CODE,
        identifierInput = identifierInput,
        channel = channel,
        matchedUserId = userId,
        matchedFullName = fullName,
        maskedPhone = maskedPhone,
        maskedEmail = maskedEmail,
        hasPhone = hasPhone,
        hasEmail = hasEmail,
        inAppCodePreview = code,
        expiresAtMillis = expiresAt,
        remainingAttempts = 5,
        errorMessage = null,
        isProcessing = false,
      )
  }

  private fun hashOtp(salt: String, code: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest("$salt:$code".toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
  }

  private fun maybePostOtpNotification(code: String) {
    runCatching {
      val ctx = getApplication<Application>()
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val granted =
          ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) return
      }
      val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
      val channelId = "kuiken_otp_recovery"
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val chan =
          NotificationChannel(
            channelId,
            stringsFor(uiState.value.language).recoveryTitle,
            NotificationManager.IMPORTANCE_HIGH,
          )
        nm.createNotificationChannel(chan)
      }
      val strings = stringsFor(uiState.value.language)
      val notif =
        NotificationCompat.Builder(ctx, channelId)
          .setSmallIcon(R.drawable.ic_kuiken_logo)
          .setContentTitle(strings.recoveryTitle)
          .setContentText(strings.recoveryInAppCodeBanner(code))
          .setAutoCancel(true)
          .setPriority(NotificationCompat.PRIORITY_HIGH)
          .build()
      nm.notify(9401, notif)
    }
  }

  // --- Admin-only mutations (strictly guarded by isAdmin == true) ---

  fun saveBellPeriod(period: BellPeriod) {
    if (!uiState.value.isAdmin) return
    viewModelScope.launch {
      val currentList = getPeriodsForShift(period.shift).toMutableList()
      currentList.removeAll { it.lessonNumber == period.lessonNumber }
      currentList.add(period)
      val sorted = currentList.sortedBy { it.lessonNumber }
      if (period.shift == SchoolShift.FIRST) latestFirstShift = sorted
      else latestSecondShift = sorted
      prefsRepository.saveCustomSchedule(period.shift, sorted)
      recomputeBellClock()
      refreshWidgetsAndAlarms()
    }
  }

  fun deleteBellPeriod(shift: SchoolShift, lessonNumber: Int) {
    if (!uiState.value.isAdmin) return
    viewModelScope.launch {
      val currentList = getPeriodsForShift(shift).filterNot { it.lessonNumber == lessonNumber }
      if (currentList.isEmpty()) return@launch
      if (shift == SchoolShift.FIRST) latestFirstShift = currentList
      else latestSecondShift = currentList
      prefsRepository.saveCustomSchedule(shift, currentList)
      recomputeBellClock()
      refreshWidgetsAndAlarms()
    }
  }

  fun resetScheduleToDefault() {
    if (!uiState.value.isAdmin) return
    viewModelScope.launch {
      latestFirstShift = schoolRepository.firstShiftPeriods
      latestSecondShift = schoolRepository.secondShiftPeriods
      prefsRepository.resetCustomSchedule()
      recomputeBellClock()
      refreshWidgetsAndAlarms()
    }
  }

  fun canEditTeacherProfile(teacher: TeacherSchedule, activeUserId: String): Boolean {
    if (uiState.value.isAdmin) return true
    if (activeUserId.isBlank()) return false
    val local = uiState.value.localRegistration?.takeIf { it.isLoggedIn }
    val userIin = TeacherProfileHelper.normalizeIin(local?.iin.orEmpty())
    val teacherIin = TeacherProfileHelper.normalizeIin(teacher.iin.orEmpty())
    if (teacher.linkedUserId == activeUserId || local?.linkedTeacherId == teacher.teacherId) return true
    if (userIin.length == 12 && teacherIin == userIin) return true
    val isTeacherAccount =
      local?.roleLabel?.contains("Мұғалім", ignoreCase = true) == true ||
        local?.roleLabel?.contains("Учител", ignoreCase = true) == true
    return isTeacherAccount && teacher.linkedUserId == null
  }

  fun upsertTeacher(
    teacherId: Int?,
    name: String,
    defaultRoom: String?,
    homeroomClass: String?,
    phone: String? = null,
    email: String? = null,
    biography: String? = null,
    fullName: String? = null,
    experienceYears: String? = null,
    iin: String? = null,
    activeUserId: String = "",
  ) {
    if (name.isBlank()) return
    val targetTeacher = teacherId?.let { tid -> uiState.value.teacherSchedules.firstOrNull { it.teacherId == tid } }
    val authorized =
      uiState.value.isAdmin ||
        (targetTeacher != null && canEditTeacherProfile(targetTeacher, activeUserId))
    if (!authorized) return

    viewModelScope.launch {
      val cleanIin = TeacherProfileHelper.normalizeIin(iin.orEmpty())
      val effectiveLinkedUid =
        targetTeacher?.linkedUserId
          ?: if (!uiState.value.isAdmin && activeUserId.isNotBlank()) activeUserId else null
      val updated =
        ScheduleMutationHelper.upsertTeacher(
          current = uiState.value.teacherSchedules,
          teacherId = teacherId,
          name = name,
          defaultRoom = defaultRoom,
          homeroomClass = homeroomClass,
          phone = phone,
          email = email,
          biography = biography,
          fullName = fullName,
          experienceYears = experienceYears,
          iin = cleanIin,
          linkedUserId = effectiveLinkedUid,
        )
      prefsRepository.saveCustomTeachers(updated)

      val resolvedTeacher =
        if (teacherId != null) updated.firstOrNull { it.teacherId == teacherId }
        else updated.lastOrNull { it.teacherName == name.trim() }

      if (cleanIin.length == 12 && resolvedTeacher != null) {
        val mergedAccounts =
          prefsRepository.linkAndMergeAccountsByIin(
            iin = cleanIin,
            teacherId = resolvedTeacher.teacherId,
            teacherFullName = fullName ?: name,
            teacherPhone = phone,
            teacherEmail = email,
            teacherExperience = experienceYears,
          )
        // Also merge if another TeacherSchedule card already held the same 12-digit IIN
        val matchingAccount =
          prefsRepository.allLocalAccountsFlow.first().firstOrNull {
            TeacherProfileHelper.normalizeIin(it.iin) == cleanIin || it.linkedTeacherId == resolvedTeacher.teacherId
          }
        if (matchingAccount != null && resolvedTeacher.linkedUserId != matchingAccount.userId) {
          val relinked =
            updated.map { t ->
              if (t.teacherId == resolvedTeacher.teacherId) t.copy(linkedUserId = matchingAccount.userId)
              else t
            }
          prefsRepository.saveCustomTeachers(relinked)
        }
        if (mergedAccounts || matchingAccount != null) {
          _iinMergeMessageFlow.value = stringsFor(uiState.value.language).iinMergedSuccessMsg
        }
      }
      refreshWidgetsAndAlarms()
    }
  }

  fun deleteTeacher(teacherId: Int) {
    if (!uiState.value.isAdmin) return
    viewModelScope.launch {
      val updated = uiState.value.teacherSchedules.filterNot { it.teacherId == teacherId }
      prefsRepository.saveCustomTeachers(updated)
      if (uiState.value.selectedTeacherId == teacherId) {
        prefsRepository.setSelectedTeacherId(null)
      }
      refreshWidgetsAndAlarms()
    }
  }

  fun upsertTeacherLesson(teacherId: Int, weekdayIndex: Int, lesson: TeacherLessonItem) {
    if (!uiState.value.isAdmin || weekdayIndex !in 0..4) return
    viewModelScope.launch {
      val updated =
        ScheduleMutationHelper.upsertTeacherLesson(
          current = uiState.value.teacherSchedules,
          teacherId = teacherId,
          weekdayIndex = weekdayIndex,
          lesson = lesson,
        )
      prefsRepository.saveCustomTeachers(updated)
      refreshWidgetsAndAlarms()
    }
  }

  fun deleteTeacherLesson(teacherId: Int, weekdayIndex: Int, lessonId: String) {
    if (!uiState.value.isAdmin || weekdayIndex !in 0..4) return
    viewModelScope.launch {
      val updated =
        ScheduleMutationHelper.deleteTeacherLesson(
          current = uiState.value.teacherSchedules,
          teacherId = teacherId,
          weekdayIndex = weekdayIndex,
          lessonId = lessonId,
        )
      prefsRepository.saveCustomTeachers(updated)
      refreshWidgetsAndAlarms()
    }
  }

  fun resetTeachersToDefault() {
    if (!uiState.value.isAdmin) return
    viewModelScope.launch {
      prefsRepository.resetCustomTeachers()
      refreshWidgetsAndAlarms()
    }
  }

  fun upsertClassLesson(className: String, weekdayIndex: Int, lesson: ClassLessonItem) {
    if (!uiState.value.isAdmin || weekdayIndex !in 0..4) return
    viewModelScope.launch {
      val updated =
        ScheduleMutationHelper.upsertClassLesson(
          current = uiState.value.classSchedules,
          className = className,
          weekdayIndex = weekdayIndex,
          lesson = lesson,
        )
      prefsRepository.saveCustomClassSchedules(updated)
      LockScreenScheduleNotifier.refreshFromPrefs(getApplication())
    }
  }

  fun deleteClassLesson(className: String, weekdayIndex: Int, lessonNumber: Int) {
    if (!uiState.value.isAdmin || weekdayIndex !in 0..4) return
    viewModelScope.launch {
      val updated =
        ScheduleMutationHelper.deleteClassLesson(
          current = uiState.value.classSchedules,
          className = className,
          weekdayIndex = weekdayIndex,
          lessonNumber = lessonNumber,
        )
      prefsRepository.saveCustomClassSchedules(updated)
      LockScreenScheduleNotifier.refreshFromPrefs(getApplication())
    }
  }

  fun resetClassSchedulesToDefault() {
    if (!uiState.value.isAdmin) return
    viewModelScope.launch {
      prefsRepository.resetCustomClassSchedules()
      LockScreenScheduleNotifier.refreshFromPrefs(getApplication())
    }
  }

  fun upsertNewsItem(item: SchoolNewsItem, publishToFacebook: Boolean = true) {
    if (!uiState.value.isAdmin) return
    viewModelScope.launch {
      val lang = uiState.value.language
      val effectiveTs =
        item.publishedAtMillis.takeIf { it > 0L }
          ?: SchoolRepository.parseDateLabelToMillis(item.dateLabel).takeIf { it > 0L }
          ?: System.currentTimeMillis()
      val normalizedItem =
        item.copy(
          publishedAtMillis = effectiveTs,
          dateLabel =
            item.dateLabel.trim().ifBlank { SchoolRepository.formatNewsTimestamp(effectiveTs) },
        )
      val existingCustom = prefsRepository.customNewsFlow.first().orEmpty().toMutableList()
      val idx = existingCustom.indexOfFirst { it.id == normalizedItem.id }
      if (idx >= 0) existingCustom[idx] = normalizedItem else existingCustom.add(0, normalizedItem)
      prefsRepository.saveCustomNews(existingCustom)

      if (publishToFacebook) {
        val savedPageId = prefsRepository.customFacebookPageIdFlow.first().takeIf { it.isNotBlank() }
        val savedToken = prefsRepository.customFacebookTokenFlow.first().takeIf { it.isNotBlank() }
        val fbResult =
          schoolRepository.publishNewsToFacebook(
            item = normalizedItem,
            language = lang,
            pageIdOverride = savedPageId,
            graphTokenOverride = savedToken,
          )
        if (fbResult.publishedDirect && !fbResult.postUrl.isNullOrBlank()) {
          val withUrl = normalizedItem.copy(articleUrl = fbResult.postUrl, isLiveFromWeb = true)
          val updatedList =
            existingCustom.map { if (it.id == normalizedItem.id) withUrl else it }
          prefsRepository.saveCustomNews(updatedList)
          _facebookEventFlow.value = FacebookPublishEvent.PublishedDirect(fbResult.postUrl)
        } else {
          _facebookEventFlow.value =
            FacebookPublishEvent.OpenComposer(
              formattedMessage = fbResult.formattedMessage,
              pageUrl = fbResult.postUrl ?: SchoolRepository.defaultFacebookUrl(savedPageId),
            )
        }
      }
    }
  }

  fun saveFacebookConfig(pageIdInput: String, tokenInput: String) {
    if (!uiState.value.isAdmin) return
    viewModelScope.launch {
      prefsRepository.saveFacebookCredentials(pageIdInput, tokenInput)
      refreshNews(uiState.value.language)
    }
  }

  fun resetFacebookConfig() {
    if (!uiState.value.isAdmin) return
    viewModelScope.launch {
      prefsRepository.clearFacebookCredentials()
      refreshNews(uiState.value.language)
    }
  }

  fun deleteNewsItem(newsId: String) {
    if (!uiState.value.isAdmin) return
    viewModelScope.launch {
      val existingCustom = prefsRepository.customNewsFlow.first()
      if (existingCustom != null) {
        val updated = existingCustom.filterNot { it.id == newsId }
        if (updated.isEmpty()) {
          prefsRepository.resetCustomNews()
        } else {
          prefsRepository.saveCustomNews(updated)
        }
      }
      val curFetched = newsStateFlow.value
      if (curFetched is NewsUiState.Success && curFetched.items.any { it.id == newsId }) {
        newsStateFlow.value =
          curFetched.copy(items = curFetched.items.filterNot { it.id == newsId })
      }
    }
  }

  fun resetNewsToDefault() {
    if (!uiState.value.isAdmin) return
    viewModelScope.launch {
      prefsRepository.resetCustomNews()
      refreshNews(uiState.value.language)
    }
  }

  fun getPeriodsForShift(shift: SchoolShift): List<BellPeriod> =
    if (shift == SchoolShift.FIRST) uiState.value.firstShiftPeriods
    else uiState.value.secondShiftPeriods

  private suspend fun refreshWidgetsAndAlarms() {
    KuikenScheduleWidget.updateAllWidgets(getApplication())
    KuikenTeacherWidget.updateAllWidgets(getApplication())
    KuikenKmzhWidget.updateAllWidgets(getApplication())
    KuikenDailyLessonWidget.updateAllWidgets(getApplication())
    LessonReminderScheduler.scheduleFromPrefs(getApplication())
    LockScreenScheduleNotifier.refreshFromPrefs(getApplication())
  }

  private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

  private data class CustomContentBundle(
    val firstShift: List<BellPeriod>?,
    val secondShift: List<BellPeriod>?,
    val news: List<SchoolNewsItem>?,
    val classes: List<ClassSchedule>?,
    val teachers: List<TeacherSchedule>?,
  )

  private data class FilterStateBundle(
    val category: SchoolLifeCategory,
    val query: String,
    val filteredSections: List<SchoolLifeSection>,
  )

  private data class ComputedScheduleState(
    val firstShift: List<BellPeriod>,
    val secondShift: List<BellPeriod>,
    val customNews: List<SchoolNewsItem>?,
    val hasCustomSchedule: Boolean,
    val hasCustomClassSchedule: Boolean,
    val hasCustomTeachers: Boolean,
    val syncedClasses: List<ClassSchedule>,
    val syncedTeachers: List<TeacherSchedule>,
    val selectedTeacherId: Int?,
    val remindersEnabled: Boolean,
    val lockScreenWidgetEnabled: Boolean,
    val nextReminderText: String?,
  )

  private data class LocalAuthBundle(
    val activeRecord: LocalRegistrationRecord?,
    val loginError: Boolean,
    val regError: String?,
    val isAdmin: Boolean,
    val allUsers: List<LocalRegistrationRecord>,
  )

  companion object {
    internal const val INITIAL_NEWS_PAGE_SIZE = 8
    internal const val NEWS_PAGE_STEP = 8

    internal fun supplementNewsFeedItems(
      primaryLiveItems: List<SchoolNewsItem>,
      siteItems: List<SchoolNewsItem>,
      archiveItems: List<SchoolNewsItem>,
      nowMillis: Long = System.currentTimeMillis(),
      minDesiredCount: Int = 24,
    ): List<SchoolNewsItem> {
      val normalizedLive =
        primaryLiveItems.mapIndexed { idx, item ->
          val existingTs = SchoolRepository.effectivePublishedAtMillis(item)
          if (existingTs <= 0L) {
            item.copy(publishedAtMillis = nowMillis - idx * 60_000L)
          } else {
            item
          }
        }
      val normalizedSite =
        siteItems.mapIndexed { idx, item ->
          val existingTs = SchoolRepository.effectivePublishedAtMillis(item)
          if (existingTs <= 0L) {
            item.copy(publishedAtMillis = nowMillis - (normalizedLive.size + idx + 1) * 60_000L)
          } else {
            item
          }
        }

      val liveCombined = SchoolRepository.deduplicateFacebookItems(normalizedLive + normalizedSite)
      if (liveCombined.size >= minDesiredCount) {
        return SchoolRepository.sortNewsByPublishedTime(liveCombined)
      }

      val seenIds = liveCombined.map { it.id }.toHashSet()
      val seenTitles =
        liveCombined.map { it.title.kk.trim().lowercase() }.filter { it.isNotBlank() }.toHashSet()
      val remainingArchive =
        archiveItems.filter { item ->
          val normTitle = item.title.kk.trim().lowercase()
          item.id !in seenIds && (normTitle.isBlank() || normTitle !in seenTitles)
        }
      return SchoolRepository.sortNewsByPublishedTime(liveCombined + remainingArchive)
    }

    internal fun findMatchingScheduleClassName(
      rawClass: String,
      classes: List<ClassSchedule>,
    ): String? {
      val clean = rawClass.trim()
      if (clean.isEmpty() || classes.isEmpty()) return null
      classes.firstOrNull { it.className.equals(clean, ignoreCase = true) }?.let {
        return it.className
      }
      val compactTarget = clean.replace(Regex("[«»\"'\\s]"), "").lowercase()
      return classes.firstOrNull { cls ->
        cls.className.replace(Regex("[«»\"'\\s]"), "").lowercase() == compactTarget
      }?.className
    }
  }
}
