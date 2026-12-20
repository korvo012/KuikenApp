package com.example.ui

import com.example.model.AppLanguage

data class AppStrings(
  val appTitle: String,
  val schoolSubtitle: String,
  val navHome: String,
  val navSchedule: String,
  val navSchoolLife: String,
  val navPortal: String,
  val navContacts: String,
  val openPortal: String,
  val liveBellTitle: String,
  val shiftFirst: String,
  val shiftSecond: String,
  val lessonLabel: String,
  val breakLabel: String,
  val beforeSchoolLabel: String,
  val afterSchoolLabel: String,
  val minutesLeft: (Int) -> String,
  val nextLessonPrefix: String,
  val fullScheduleBtn: String,
  val onlineTimeBadge: String,
  val phoneTimeBadge: String,
  val currentPrefix: String,
  val quickSectionsTitle: String,
  val clubsShort: String,
  val canteenShort: String,
  val libraryShort: String,
  val safetyShort: String,
  val newsTitle: String,
  val liveBadge: String,
  val offlineBadge: String,
  val refresh: String,
  val loadingNews: String,
  val readOnSite: String,
  val scheduleHeader: String,
  val scheduleSubheader: String,
  val bellDurationNote: String,
  val currentLessonTag: String,
  val openLiveTimetable: String,
  val schoolLifeHeader: String,
  val searchHint: String,
  val filterAll: String,
  val filterClubs: String,
  val filterCanteen: String,
  val filterLibrary: String,
  val filterAchievements: String,
  val filterSafety: String,
  val filterAdmin: String,
  val filterDocs: String,
  val noMatchesTitle: String,
  val noMatchesTip: String,
  val openSectionOnSite: String,
  val portalHeader: String,
  val portalLoadingError: String,
  val retry: String,
  val openExternalBrowser: String,
  val shareLink: String,
  val contactsHeader: String,
  val schoolPassportTitle: String,
  val directorLabel: String,
  val addressLabel: String,
  val capacityLabel: String,
  val floorsLabel: String,
  val areaLabel: String,
  val callAction: String,
  val emailAction: String,
  val mapAction: String,
  val instagramAction: String,
  val websiteAction: String,
  val appearanceTitle: String,
  val languageLabel: String,
  val themeLabel: String,
  val themeSystem: String,
  val themeLight: String,
  val themeDark: String,
  val noAppError: String,
  val mapSectionTitle: String,
  val mapSectionSubtitle: String,
  val openInGoogleMaps: String,
  val expandMap: String,
  val closeMap: String,
  val registeredUsersTitle: String,
  val noRegisteredUsersYet: String,
  val googleSignInToRegister: String,
  val signInWithGoogleBtn: String,
  val signOutBtn: String,
  val registerTitle: String,
  val editProfileTitle: String,
  val fullNameLabel: String,
  val phoneLabel: String,
  val loginLabel: String,
  val passwordLabel: String,
  val emailInputLabel: String,
  val roleSelectLabel: String,
  val areaSelectLabel: String,
  val saveRegistrationBtn: String,
  val registrationSavedMsg: String,
  val validationErrorMsg: String,
  val googleMapsKeyHint: String,
  val mobileViewLabel: String,
  val desktopViewLabel: String,
  val liveMapBadge: String,
  val streetLayerLabel: String,
  val satelliteLayerLabel: String,
  val directRegisterTab: String,
  val directLoginTab: String,
  val loginBtn: String,
  val loginFailedMsg: String,
  val googleSyncBtn: String,
  val localSavedNotice: String,
  val schoolCoordsLabel: String,
  val adminModeActiveTitle: String,
  val adminModeSubtitle: String,
  val adminUsersTitle: String,
  val adminNoUsersMsg: String,
  val adminAddLessonBtn: String,
  val adminEditLessonTitle: String,
  val adminResetScheduleBtn: String,
  val adminLessonNumLabel: String,
  val adminStartTimeLabel: String,
  val adminEndTimeLabel: String,
  val adminTimeFormatError: String,
  val adminAddNewsBtn: String,
  val adminEditNewsTitle: String,
  val adminResetNewsBtn: String,
  val adminNewsTitleKkLabel: String,
  val adminNewsTitleRuLabel: String,
  val adminNewsCategoryLabel: String,
  val adminNewsDateLabel: String,
  val adminNewsSummaryLabel: String,
  val adminNewsUrlLabel: String,
  val saveAction: String,
  val cancelAction: String,
  val deleteAction: String,
  val editAction: String,
  val reservedAdminLoginError: String,
  val pinWidgetBtn: String,
  val pinWidgetHint: String,
  val classScheduleTab: String,
  val bellScheduleTab: String,
  val selectClassLabel: String,
  val allGradesLabel: String,
  val gradeShortSuffix: String,
  val homeroomTeacherLabel: String,
  val roomLabel: String,
  val teacherLabel: String,
  val groupLabel: (Int) -> String,
  val lessonCountLabel: (Int) -> String,
  val noLessonsDayMsg: String,
  val scheduleAcademicYearNote: String,
  val weekdayShortNames: List<String>,
  val weekdayFullNames: List<String>,
  val schoolSectionsTab: String,
  val teachersTab: String,
  val teacherSearchHint: String,
  val teachersCountLabel: (Int) -> String,
  val teacherDefaultRoomLabel: String,
  val teacherHomeroomBadge: (String) -> String,
  val backToTeachersBtn: String,
  val setForWidgetReminderBtn: String,
  val activeWidgetTeacherBadge: String,
  val teacherWidgetCardTitle: String,
  val pinTeacherWidgetBtn: String,
  val reminderToggleTitle: String,
  val reminderToggleSubtitle: String,
  val reminderNextSummary: (String) -> String,
  val reminderDisabledMsg: String,
  val reminderAllBellMode: String,
  val adminAddTeacherBtn: String,
  val adminEditTeacherTitle: String,
  val adminResetTeachersBtn: String,
  val adminTeacherNameLabel: String,
  val adminTeacherRoomLabel: String,
  val adminHomeroomClassLabel: String,
  val adminAddTeacherLessonBtn: String,
  val adminEditTeacherLessonTitle: String,
  val adminClassNameLabel: String,
  val adminSubjectLabel: String,
  val adminWeekdayLabel: String,
  val adminShiftLabel: String,
  val adminAddClassLessonBtn: String,
  val adminEditClassLessonTitle: String,
  val adminResetClassScheduleBtn: String,
  val selectTeacherForWidgetLabel: String,
  val chooseTeacherPlaceholder: String,
  val selectTeacherRequiredHint: String,
  val weekendLabel: String,
  val weekendSubtitle: String,
  val weekendShortBadge: String,
  val goToMondayBtn: String,
  val weekendBellBanner: String,
  val teacherBioTitle: String,
  val teacherContactTitle: String,
  val teacherFullScheduleTitle: String,
  val scheduleModeFullWeek: String,
  val scheduleModeByDay: String,
  val teacherSubjectsLabel: String,
  val teacherClassesLabel: String,
  val teacherReceptionPhoneNote: String,
  val teacherDirectPhoneNote: String,
  val teacherSchoolOfficeLabel: String,
  val teacherHoursPerWeek: (Int) -> String,
  val adminTeacherPhoneLabel: String,
  val adminTeacherEmailLabel: String,
  val adminTeacherBioLabel: String,
  val extended: AppExtendedStrings,
  val planner: AppPlannerStrings,
  val library: AppLibraryStrings,
) {
  val openFacebookPageBtn: String get() = extended.openFacebookPageBtn
  val publishToFacebookToggle: String get() = extended.publishToFacebookToggle
  val publishToFacebookHint: String get() = extended.publishToFacebookHint
  val fbPublishedSuccessMsg: String get() = extended.fbPublishedSuccessMsg
  val fbComposerFallbackMsg: String get() = extended.fbComposerFallbackMsg
  val fbCopiedToastMsg: String get() = extended.fbCopiedToastMsg
  val navNewsFeed: String get() = extended.navNewsFeed
  val newsFeedHeader: String get() = extended.newsFeedHeader
  val openNewsFeedBtn: String get() = extended.openNewsFeedBtn
  val newsFeedSearchHint: String get() = extended.newsFeedSearchHint
  val newsFeedFilterAll: String get() = extended.newsFeedFilterAll
  val newsFeedFilterLive: String get() = extended.newsFeedFilterLive
  val newsFeedFilterPhotos: String get() = extended.newsFeedFilterPhotos
  val newsFeedPostsCount: (Int) -> String get() = extended.newsFeedPostsCount
  val newsFeedReadMore: String get() = extended.newsFeedReadMore
  val newsFeedShowLess: String get() = extended.newsFeedShowLess
  val newsFeedOfflineNotice: String get() = extended.newsFeedOfflineNotice
  val newsFeedEmptyMsg: String get() = extended.newsFeedEmptyMsg
  val newsFeedClearFilterBtn: String get() = extended.newsFeedClearFilterBtn
  val schoolNewsShort: String get() = extended.schoolNewsShort
  val projectAuthorRole: String get() = extended.projectAuthorRole
  val projectAuthorName: String get() = extended.projectAuthorName
  val projectAuthorInstagramHandle: String get() = extended.projectAuthorInstagramHandle
  val projectAuthorInstagramUrl: String get() = extended.projectAuthorInstagramUrl
  val authOptionsTitle: String get() = extended.authOptionsTitle
  val authOptionsSubtitle: String get() = extended.authOptionsSubtitle
  val authOptionGoogleBtn: String get() = extended.authOptionGoogleBtn
  val authOptionDirectBtn: String get() = extended.authOptionDirectBtn
  val authRegisterViaGoogleBtn: String get() = extended.authRegisterViaGoogleBtn
  val authRegisterChoiceTitle: String get() = extended.authRegisterChoiceTitle
  val profileEditDataBtn: String get() = extended.profileEditDataBtn
  val profileEditLoginLockedHint: String get() = extended.profileEditLoginLockedHint
  val profileEditSavedMsg: String get() = extended.profileEditSavedMsg
  val mapGoogleOnlyNote: String get() = extended.mapGoogleOnlyNote
  val adminNewsImageUrlLabel: String get() = extended.adminNewsImageUrlLabel
  val adminNewsVideoUrlLabel: String get() = extended.adminNewsVideoUrlLabel
  val watchYoutubeVideoBtn: String get() = extended.watchYoutubeVideoBtn
  val openInYoutubeBtn: String get() = extended.openInYoutubeBtn
  val closePostBtn: String get() = extended.closePostBtn
  val readPostInApp: String get() = extended.readPostInApp
  val adminLoginBtn: String get() = extended.adminLoginBtn
  val adminLoginDialogTitle: String get() = extended.adminLoginDialogTitle
  val adminLoginHint: String get() = extended.adminLoginHint
  val mapReloadTilesBtn: String get() = extended.mapReloadTilesBtn
  val mapTileRetryHint: String get() = extended.mapTileRetryHint
  val newsDiagnosticsTitle: String get() = extended.newsDiagnosticsTitle
  val newsDiagnosticsHint: String get() = extended.newsDiagnosticsHint
  val lockScreenWidgetTitle: String get() = extended.lockScreenWidgetTitle
  val lockScreenWidgetSubtitle: String get() = extended.lockScreenWidgetSubtitle
  val lockScreenWidgetActiveNote: (String) -> String get() = extended.lockScreenWidgetActiveNote
  val lockScreenWidgetPermissionNote: String get() = extended.lockScreenWidgetPermissionNote
  val photoLoadFallbackLabel: String get() = extended.photoLoadFallbackLabel
  val fbAutoConfigTitle: String get() = extended.fbAutoConfigTitle
  val fbAutoConfigSubtitle: String get() = extended.fbAutoConfigSubtitle
  val fbPageIdLabel: String get() = extended.fbPageIdLabel
  val fbTokenLabel: String get() = extended.fbTokenLabel
  val fbTokenPlaceholder: String get() = extended.fbTokenPlaceholder
  val fbPasteBtn: String get() = extended.fbPasteBtn
  val fbOpenExplorerBtn: String get() = extended.fbOpenExplorerBtn
  val fbSaveAndSyncBtn: String get() = extended.fbSaveAndSyncBtn
  val fbResetConfigBtn: String get() = extended.fbResetConfigBtn
  val fbStatusConnected: (String, Int) -> String get() = extended.fbStatusConnected
  val fbStatusDisconnected: String get() = extended.fbStatusDisconnected
  val fbConfigBtnShort: String get() = extended.fbConfigBtnShort
  val fbTokenSecretsActive: String get() = extended.fbTokenSecretsActive
  val newsSocialLikeLabel: String get() = extended.newsSocialLikeLabel
  val newsSocialCommentsLabel: String get() = extended.newsSocialCommentsLabel
  val newsSocialSignInBannerTitle: String get() = extended.newsSocialSignInBannerTitle
  val newsSocialSignInBannerSubtitle: String get() = extended.newsSocialSignInBannerSubtitle
  val newsSocialSignedInAs: (String) -> String get() = extended.newsSocialSignedInAs
  val newsSocialCommentHint: String get() = extended.newsSocialCommentHint
  val newsSocialSendCommentBtn: String get() = extended.newsSocialSendCommentBtn
  val newsSocialNoCommentsMsg: String get() = extended.newsSocialNoCommentsMsg
  val newsSocialSignInRequiredMsg: String get() = extended.newsSocialSignInRequiredMsg
  val newsSocialEditCommentTitle: String get() = extended.newsSocialEditCommentTitle
  val newsSocialDefaultRole: String get() = extended.newsSocialDefaultRole
  val newsSocialLikedByPrefix: (Int) -> String get() = extended.newsSocialLikedByPrefix
  val newsSocialJustNow: String get() = extended.newsSocialJustNow
  val newsSocialAuthCancelledMsg: String get() = extended.newsSocialAuthCancelledMsg
  val newsSocialDeleteConfirmTitle: String get() = extended.newsSocialDeleteConfirmTitle
  val clubsEntTestsTitle: String get() = extended.clubsEntTestsTitle
  val clubsEntTestsSubtitle: String get() = extended.clubsEntTestsSubtitle
  val clubsOlympiadTitle: String get() = extended.clubsOlympiadTitle
  val clubsOlympiadSubtitle: String get() = extended.clubsOlympiadSubtitle
  val clubsScheduleTitle: String get() = extended.clubsScheduleTitle
  val clubsScheduleSubtitle: String get() = extended.clubsScheduleSubtitle
  val clubsOjsbPisaTitle: String get() = extended.clubsOjsbPisaTitle
  val clubsOjsbPisaSubtitle: String get() = extended.clubsOjsbPisaSubtitle
  val clubsScoreLabel: (Int, Int) -> String get() = extended.clubsScoreLabel
  val clubsResetQuizBtn: String get() = extended.clubsResetQuizBtn
  val clubsShowSolutionBtn: String get() = extended.clubsShowSolutionBtn
  val clubsHideSolutionBtn: String get() = extended.clubsHideSolutionBtn
  val clubsCoachLabel: String get() = extended.clubsCoachLabel
  val clubsGradesLabel: String get() = extended.clubsGradesLabel
  val entVariantsCountBadge: (Int, Int) -> String get() = extended.entVariantsCountBadge
  val entVariantTitle: (Int) -> String get() = extended.entVariantTitle
  val entQuestionsCountShort: (Int) -> String get() = extended.entQuestionsCountShort
  val entGeneralSectionBadge: String get() = extended.entGeneralSectionBadge
  val entUniqueQuestionsNote: String get() = extended.entUniqueQuestionsNote
  val entNextVariantBtn: (Int) -> String get() = extended.entNextVariantBtn
  val entBackBtn: String get() = extended.entBackBtn
  val entLoadingBankMsg: String get() = extended.entLoadingBankMsg
  val olympiadResourcesCount: (Int) -> String get() = extended.olympiadResourcesCount
  val olympiadOpenPdfBtn: String get() = extended.olympiadOpenPdfBtn
  val olympiadPdfCachedBadge: String get() = extended.olympiadPdfCachedBadge
  val olympiadPdfDownloadingMsg: String get() = extended.olympiadPdfDownloadingMsg
  val olympiadPdfErrorMsg: String get() = extended.olympiadPdfErrorMsg
  val olympiadPdfPagesCount: (Int) -> String get() = extended.olympiadPdfPagesCount
  val olympiadPdfPageLabel: (Int, Int) -> String get() = extended.olympiadPdfPageLabel
  val loadOlderNewsBtn: String get() = extended.loadOlderNewsBtn
  val loadingOlderNews: String get() = extended.loadingOlderNews
  val loginIdentifierLabel: String get() = extended.loginIdentifierLabel
  val forgotPasswordBtn: String get() = extended.forgotPasswordBtn
  val recoveryTitle: String get() = extended.recoveryTitle
  val recoveryStep1Hint: String get() = extended.recoveryStep1Hint
  val recoveryIdentifierInputLabel: String get() = extended.recoveryIdentifierInputLabel
  val recoveryChooseChannelLabel: String get() = extended.recoveryChooseChannelLabel
  val recoveryChannelPhone: String get() = extended.recoveryChannelPhone
  val recoveryChannelEmail: String get() = extended.recoveryChannelEmail
  val recoverySendCodeBtn: String get() = extended.recoverySendCodeBtn
  val recoveryCodeLabel: String get() = extended.recoveryCodeLabel
  val recoveryInAppCodeBanner: (String) -> String get() = extended.recoveryInAppCodeBanner
  val recoveryVerifyCodeBtn: String get() = extended.recoveryVerifyCodeBtn
  val recoveryNewPasswordLabel: String get() = extended.recoveryNewPasswordLabel
  val recoveryConfirmPasswordLabel: String get() = extended.recoveryConfirmPasswordLabel
  val recoveryResetSubmitBtn: String get() = extended.recoveryResetSubmitBtn
  val recoveryAccountNotFoundError: String get() = extended.recoveryAccountNotFoundError
  val recoveryInvalidCodeError: String get() = extended.recoveryInvalidCodeError
  val recoveryPasswordMismatchError: String get() = extended.recoveryPasswordMismatchError
  val recoverySuccessMsg: String get() = extended.recoverySuccessMsg
  val recoveryChannelMissingError: String get() = extended.recoveryChannelMissingError
  val recoveryResendCodeBtn: String get() = extended.recoveryResendCodeBtn
  val lockedRegistrationTitle: String get() = extended.lockedRegistrationTitle
  val lockedRegistrationMsg: String get() = extended.lockedRegistrationMsg
  val lockedGoToAuthBtn: String get() = extended.lockedGoToAuthBtn
  val entTestsTabLabel: String get() = extended.entTestsTabLabel
  val entHistoryTabLabel: (Int) -> String get() = extended.entHistoryTabLabel
  val entAnswerSheetTitle: String get() = extended.entAnswerSheetTitle
  val entAnswerSheetProgress: (Int, Int) -> String get() = extended.entAnswerSheetProgress
  val entSaveAttemptBtn: String get() = extended.entSaveAttemptBtn
  val entAttemptSavedBadge: String get() = extended.entAttemptSavedBadge
  val entTimerLabel: (String) -> String get() = extended.entTimerLabel
  val entHistoryEmptyTitle: String get() = extended.entHistoryEmptyTitle
  val entHistoryEmptyTip: String get() = extended.entHistoryEmptyTip
  val entHistorySummaryTitle: (Int, Int) -> String get() = extended.entHistorySummaryTitle
  val entHistoryTimeSpent: (String) -> String get() = extended.entHistoryTimeSpent
  val entHistoryWrongCount: (Int) -> String get() = extended.entHistoryWrongCount
  val entHistoryAllCorrect: String get() = extended.entHistoryAllCorrect
  val entHistoryYourAnswer: (String) -> String get() = extended.entHistoryYourAnswer
  val entHistoryCorrectAnswer: (String) -> String get() = extended.entHistoryCorrectAnswer
  val entHistoryNotAnswered: String get() = extended.entHistoryNotAnswered
  val entHistoryClearBtn: String get() = extended.entHistoryClearBtn
  val profileTitle: String get() = extended.profileTitle
  val profileTabInfo: String get() = extended.profileTabInfo
  val profileTabResults: (Int) -> String get() = extended.profileTabResults
  val profileDataSectionTitle: String get() = extended.profileDataSectionTitle
  val profileAuthMethodLabel: String get() = extended.profileAuthMethodLabel
  val profileAuthMethodLocal: String get() = extended.profileAuthMethodLocal
  val profileAuthMethodGoogle: String get() = extended.profileAuthMethodGoogle
  val profileAuthMethodAdmin: String get() = extended.profileAuthMethodAdmin
  val profileChangePasswordTitle: String get() = extended.profileChangePasswordTitle
  val profileCurrentPasswordLabel: String get() = extended.profileCurrentPasswordLabel
  val profileNewPasswordLabel: String get() = extended.profileNewPasswordLabel
  val profileConfirmPasswordLabel: String get() = extended.profileConfirmPasswordLabel
  val profileChangePasswordBtn: String get() = extended.profileChangePasswordBtn
  val profileWrongCurrentPasswordError: String get() = extended.profileWrongCurrentPasswordError
  val profilePasswordChangedSuccess: String get() = extended.profilePasswordChangedSuccess
  val profileGooglePasswordNote: String get() = extended.profileGooglePasswordNote
  val profileAdminPasswordNote: String get() = extended.profileAdminPasswordNote
  val profileNotSpecified: String get() = extended.profileNotSpecified
  val usersDbTitle: String get() = extended.usersDbTitle
  val usersDbSubtitle: String get() = extended.usersDbSubtitle
  val usersDbOpenBtn: String get() = extended.usersDbOpenBtn
  val usersDbSearchHint: String get() = extended.usersDbSearchHint
  val usersDbExportDriveBtn: String get() = extended.usersDbExportDriveBtn
  val usersDbShareSheetBtn: String get() = extended.usersDbShareSheetBtn
  val usersDbExportSuccessMsg: String get() = extended.usersDbExportSuccessMsg
  val usersDbExportErrorMsg: String get() = extended.usersDbExportErrorMsg
  val usersDbRegisteredAtLabel: String get() = extended.usersDbRegisteredAtLabel
  val usersDbPasswordChangedAtLabel: String get() = extended.usersDbPasswordChangedAtLabel
  val usersDbTotalCount: (Int) -> String get() = extended.usersDbTotalCount
  val usersDbCloudMethod: String get() = extended.usersDbCloudMethod
  val usersDbLocalMethod: String get() = extended.usersDbLocalMethod
  val emailOptionalLabel: String get() = extended.emailOptionalLabel
  val regNameError: String get() = extended.regNameError
  val regPhoneError: String get() = extended.regPhoneError
  val regLoginError: String get() = extended.regLoginError
  val regPasswordError: String get() = extended.regPasswordError
  val regEmailError: String get() = extended.regEmailError
  val duplicatePhoneError: String get() = extended.duplicatePhoneError
  val duplicateEmailError: String get() = extended.duplicateEmailError
  val duplicateLoginError: String get() = extended.duplicateLoginError
  val birthDateLabel: String get() = extended.birthDateLabel
  val birthDayLabel: String get() = extended.birthDayLabel
  val birthMonthLabel: String get() = extended.birthMonthLabel
  val birthYearLabel: String get() = extended.birthYearLabel
  val regBirthDateError: String get() = extended.regBirthDateError
  val genderLabel: String get() = extended.genderLabel
  val regGenderError: String get() = extended.regGenderError
  val studentClassLabel: String get() = extended.studentClassLabel
  val gradeNumberLabel: String get() = extended.gradeNumberLabel
  val classLetterLabel: String get() = extended.classLetterLabel
  val regClassError: String get() = extended.regClassError
  val teacherSubjectLabel: String get() = extended.teacherSubjectLabel
  val selectSubjectHint: String get() = extended.selectSubjectHint
  val regSubjectError: String get() = extended.regSubjectError
  val usersDbDeleteAllBtn: String get() = extended.usersDbDeleteAllBtn
  val usersDbDeleteConfirmTitle: String get() = extended.usersDbDeleteConfirmTitle
  val usersDbDeleteConfirmMsg: String get() = extended.usersDbDeleteConfirmMsg
  val usersDbDeleteConfirmAction: String get() = extended.usersDbDeleteConfirmAction
  val usersDbDeletedAllMsg: String get() = extended.usersDbDeletedAllMsg
  val iinLabel: String get() = extended.iinLabel
  val regIinError: String get() = extended.regIinError
  val teacherExperienceLabel: String get() = extended.teacherExperienceLabel
  val teacherExperiencePlaceholder: String get() = extended.teacherExperiencePlaceholder
  val teacherFullNameLabel: String get() = extended.teacherFullNameLabel
  val teacherIinLabel: String get() = extended.teacherIinLabel
  val fillOrEditTeacherProfileBtn: String get() = extended.fillOrEditTeacherProfileBtn
  val openMyTeacherProfileBtn: String get() = extended.openMyTeacherProfileBtn
  val iinMergedBadge: String get() = extended.iinMergedBadge
  val iinMergedSuccessMsg: String get() = extended.iinMergedSuccessMsg
  val profileTeacherDetailsTitle: String get() = extended.profileTeacherDetailsTitle
  val entTrackStandardLabel: String get() = extended.entTrackStandardLabel
  val entTrackCreativeLabel: String get() = extended.entTrackCreativeLabel
  val entCoreSubjectsTitle: String get() = extended.entCoreSubjectsTitle
  val entProfilePairSelectTitle: String get() = extended.entProfilePairSelectTitle
  val entCreativeSubjectsNote: String get() = extended.entCreativeSubjectsNote
  val entCoreStandardSummary: String get() = extended.entCoreStandardSummary
  val entMultiChoiceBadge: String get() = extended.entMultiChoiceBadge
  val entScorePointsLabel: (Int, Int) -> String get() = extended.entScorePointsLabel
  val entFinishAndCheckBtn: String get() = extended.entFinishAndCheckBtn
  val entFinishIncompleteTitle: String get() = extended.entFinishIncompleteTitle
  val entFinishIncompleteMsg: (Int, Int) -> String get() = extended.entFinishIncompleteMsg
  val entContinueTestBtn: String get() = extended.entContinueTestBtn
  val entAnsweredCheckPendingNote: String get() = extended.entAnsweredCheckPendingNote
  val entBottomSheetShowLabel: String get() = extended.entBottomSheetShowLabel
  val entAllSubjectsChip: String get() = extended.entAllSubjectsChip
  val widgetAuthRequiredTitle: String get() = planner.widgetAuthRequiredTitle
  val widgetAuthRequiredMsg: String get() = planner.widgetAuthRequiredMsg
  val profileTabTempSchedule: String get() = planner.profileTabTempSchedule
  val profileTabKmzh: String get() = planner.profileTabKmzh
  val tempScheduleTitle: String get() = planner.tempScheduleTitle
  val tempScheduleIsolationNote: String get() = planner.tempScheduleIsolationNote
  val addTempLessonBtn: String get() = planner.addTempLessonBtn
  val editTempLessonTitle: String get() = planner.editTempLessonTitle
  val tempStartDateLabel: String get() = planner.tempStartDateLabel
  val tempEndDateLabel: String get() = planner.tempEndDateLabel
  val tempActiveBadge: String get() = planner.tempActiveBadge
  val tempInactiveBadge: String get() = planner.tempInactiveBadge
  val tempBadgeShort: String get() = planner.tempBadgeShort
  val tempConflictBannerTitle: String get() = planner.tempConflictBannerTitle
  val tempConflictBannerMsg: (Int) -> String get() = planner.tempConflictBannerMsg
  val tempMoveSwapBtn: String get() = planner.tempMoveSwapBtn
  val tempResetMovesBtn: String get() = planner.tempResetMovesBtn
  val tempMovedBadge: String get() = planner.tempMovedBadge
  val tempChooseSlotTitle: String get() = planner.tempChooseSlotTitle
  val tempSwapWithLabel: (String) -> String get() = planner.tempSwapWithLabel
  val tempEmptySlotLabel: String get() = planner.tempEmptySlotLabel
  val tempNoTeacherLinkedHint: String get() = planner.tempNoTeacherLinkedHint
  val tempQuickWeekBtn: String get() = planner.tempQuickWeekBtn
  val tempQuickTwoWeeksBtn: String get() = planner.tempQuickTwoWeeksBtn
  val tempQuickMonthBtn: String get() = planner.tempQuickMonthBtn
  val tempListSectionTitle: String get() = planner.tempListSectionTitle
  val tempDateRangeSummary: (String, String) -> String get() = planner.tempDateRangeSummary
  val kmzhTitle: String get() = planner.kmzhTitle
  val kmzhSubtitle: String get() = planner.kmzhSubtitle
  val addKmzhBtn: String get() = planner.addKmzhBtn
  val editKmzhTitle: String get() = planner.editKmzhTitle
  val kmzhDateLabel: String get() = planner.kmzhDateLabel
  val kmzhTodayChip: String get() = planner.kmzhTodayChip
  val kmzhTomorrowChip: String get() = planner.kmzhTomorrowChip
  val kmzhAllFilterChip: String get() = planner.kmzhAllFilterChip
  val kmzhTodayFilterChip: String get() = planner.kmzhTodayFilterChip
  val kmzhTopicLabel: String get() = planner.kmzhTopicLabel
  val kmzhObjectiveLabel: String get() = planner.kmzhObjectiveLabel
  val kmzhAttachPdfBtn: String get() = planner.kmzhAttachPdfBtn
  val kmzhReplacePdfBtn: String get() = planner.kmzhReplacePdfBtn
  val kmzhRemovePdfBtn: String get() = planner.kmzhRemovePdfBtn
  val kmzhOpenPdfBtn: String get() = planner.kmzhOpenPdfBtn
  val kmzhPdfAttachedBadge: String get() = planner.kmzhPdfAttachedBadge
  val kmzhPinWidgetCardTitle: String get() = planner.kmzhPinWidgetCardTitle
  val kmzhPinWidgetCardSubtitle: String get() = planner.kmzhPinWidgetCardSubtitle
  val kmzhPinWidgetBtn: String get() = planner.kmzhPinWidgetBtn
  val kmzhEmptyMsg: String get() = planner.kmzhEmptyMsg
  val kmzhPdfReadError: String get() = planner.kmzhPdfReadError
  val kmzhTodayWidgetHeader: String get() = planner.kmzhTodayWidgetHeader
  val tempSelectTeacherLabel: String get() = planner.tempSelectTeacherLabel
  val tempSelectClassLabel: String get() = planner.tempSelectClassLabel
  val tempSearchTeacherHint: String get() = planner.tempSearchTeacherHint
  val tempTeacherLessonsPreview: (Int) -> String get() = planner.tempTeacherLessonsPreview
  val tempAutoExpireNote: String get() = planner.tempAutoExpireNote
  val tempNoClassesForTeacherMsg: String get() = planner.tempNoClassesForTeacherMsg
  val tempImportLessonsBtn: String get() = planner.tempImportLessonsBtn
  val kmzhUploadPdfAiBtn: String get() = planner.kmzhUploadPdfAiBtn
  val kmzhAiScanningMsg: String get() = planner.kmzhAiScanningMsg
  val kmzhAiSuccessMsg: (Int) -> String get() = planner.kmzhAiSuccessMsg
  val kmzhAiEmptyError: String get() = planner.kmzhAiEmptyError
  val kmzhChapterLabel: String get() = planner.kmzhChapterLabel
  val kmzhTableDateHeader: String get() = planner.kmzhTableDateHeader
  val kmzhTableTopicHeader: String get() = planner.kmzhTableTopicHeader
  val kmzhTableObjectiveHeader: String get() = planner.kmzhTableObjectiveHeader
  val kmzhPdfGroupTitle: (String) -> String get() = planner.kmzhPdfGroupTitle
  val kmzhTodayAllClassesHeader: (Int) -> String get() = planner.kmzhTodayAllClassesHeader
  val kmzhClassUnspecified: String get() = planner.kmzhClassUnspecified
  val kmzhLessonsCountBadge: (Int) -> String get() = planner.kmzhLessonsCountBadge
  val kmzhNoLessonToday: String get() = planner.kmzhNoLessonToday
  val kmzhNextTopicLabel: (String, String) -> String get() = planner.kmzhNextTopicLabel
  val kmzhTodayBadge: String get() = planner.kmzhTodayBadge
  val kmzhRemoveClassBtn: String get() = planner.kmzhRemoveClassBtn
  val kmzhRemoveClassConfirmTitle: String get() = planner.kmzhRemoveClassConfirmTitle
  val kmzhRemoveClassConfirmMsg: (String, Int) -> String get() = planner.kmzhRemoveClassConfirmMsg
  val kmzhClassCountChip: (Int) -> String get() = planner.kmzhClassCountChip
  val kmzhAiScanningProgressMsg: (Int, Int, Int) -> String get() = planner.kmzhAiScanningProgressMsg
  val kmzhClassesGridTitle: String get() = planner.kmzhClassesGridTitle
  val widgetPrevBtn: String get() = planner.widgetPrevBtn
  val widgetNextBtn: String get() = planner.widgetNextBtn
  val profileTabPersonalSchedule: String get() = planner.profileTabPersonalSchedule
  val personalScheduleTitle: String get() = planner.personalScheduleTitle
  val personalSchedulePickTeacherTitle: String get() = planner.personalSchedulePickTeacherTitle
  val personalSchedulePickTeacherSubtitle: String get() = planner.personalSchedulePickTeacherSubtitle
  val personalScheduleChooseTeacherBtn: String get() = planner.personalScheduleChooseTeacherBtn
  val personalScheduleChangeTeacherBtn: String get() = planner.personalScheduleChangeTeacherBtn
  val personalScheduleDialogTitle: String get() = planner.personalScheduleDialogTitle
  val personalScheduleTempMergedBadge: (Int) -> String get() = planner.personalScheduleTempMergedBadge
  val personalScheduleAddTempShortcut: String get() = planner.personalScheduleAddTempShortcut
  val personalScheduleLockScreenCardTitle: String get() = planner.personalScheduleLockScreenCardTitle
  val personalScheduleLockScreenCardSubtitle: String get() = planner.personalScheduleLockScreenCardSubtitle
  val personalSchedulePinDailyWidgetBtn: String get() = planner.personalSchedulePinDailyWidgetBtn
  val dailyWidgetTitle: String get() = planner.dailyWidgetTitle
  val dailyWidgetSelectTeacherHint: String get() = planner.dailyWidgetSelectTeacherHint
  val dailyWidgetTodayChip: String get() = planner.dailyWidgetTodayChip
  val dailyWidgetPastDayStatus: String get() = planner.dailyWidgetPastDayStatus
  val dailyWidgetFutureDayStatus: (Int) -> String get() = planner.dailyWidgetFutureDayStatus
  val dailyWidgetLessonRunning: (Int) -> String get() = planner.dailyWidgetLessonRunning
  val dailyWidgetLessonFinished: String get() = planner.dailyWidgetLessonFinished
  val dailyWidgetLessonUpcoming: (Int) -> String get() = planner.dailyWidgetLessonUpcoming
  val dailyWidgetLessonUpcomingBadge: String get() = planner.dailyWidgetLessonUpcomingBadge
  val dailyWidgetNoTopicLabel: String get() = planner.dailyWidgetNoTopicLabel
  val dailyWidgetTopicPrefix: (String) -> String get() = planner.dailyWidgetTopicPrefix
  val dailyWidgetPrevDayBtn: String get() = planner.dailyWidgetPrevDayBtn
  val dailyWidgetNextDayBtn: String get() = planner.dailyWidgetNextDayBtn
  val kmzhEditGroupBtn: String get() = planner.kmzhEditGroupBtn
  val kmzhEditGroupDialogTitle: String get() = planner.kmzhEditGroupDialogTitle
  val kmzhCustomTitleLabel: String get() = planner.kmzhCustomTitleLabel
  val kmzhCustomTitleHint: String get() = planner.kmzhCustomTitleHint
  val kmzhLinkClassLabel: String get() = planner.kmzhLinkClassLabel
  val kmzhNoClassLinkedOption: String get() = planner.kmzhNoClassLinkedOption
  val kmzhCustomClassPlaceholder: String get() = planner.kmzhCustomClassPlaceholder
  val kmzhSubjectMatchLabel: String get() = planner.kmzhSubjectMatchLabel
  val kmzhLinkedClassBadge: (String) -> String get() = planner.kmzhLinkedClassBadge
  val kmzhUnmatchedWidgetSection: String get() = planner.kmzhUnmatchedWidgetSection
  val libraryTitle: String get() = library.libraryTitle
  val librarySubtitle: String get() = library.librarySubtitle
  val libraryLangKk: String get() = library.libraryLangKk
  val libraryLangEn: String get() = library.libraryLangEn
  val libraryLangRu: String get() = library.libraryLangRu
  val libraryLangAll: String get() = library.libraryLangAll
  val libraryGenreTop100: String get() = library.libraryGenreTop100
  val libraryGenreFiction: String get() = library.libraryGenreFiction
  val libraryGenreScience: String get() = library.libraryGenreScience
  val libraryGenreHistory: String get() = library.libraryGenreHistory
  val libraryGenreComputers: String get() = library.libraryGenreComputers
  val libraryGenrePsychology: String get() = library.libraryGenrePsychology
  val libraryGenreJuvenile: String get() = library.libraryGenreJuvenile
  val libraryGenreBiography: String get() = library.libraryGenreBiography
  val libraryGenreBusiness: String get() = library.libraryGenreBusiness
  val librarySearchBooksTitle: String get() = library.librarySearchBooksTitle
  val librarySearchBooksHint: String get() = library.librarySearchBooksHint
  val librarySearchBooksAction: String get() = library.librarySearchBooksAction
  val librarySearchFabDesc: String get() = library.librarySearchFabDesc
  val libraryLoadingBooks: String get() = library.libraryLoadingBooks
  val libraryLoadMoreBooksBtn: String get() = library.libraryLoadMoreBooksBtn
  val libraryEmptyBooks: String get() = library.libraryEmptyBooks
  val libraryRetryBtn: String get() = library.libraryRetryBtn
  val libraryPagesBadge: (Int) -> String get() = library.libraryPagesBadge
  val libraryOpenBookBtn: String get() = library.libraryOpenBookBtn
  val libraryAuthorsUnknown: String get() = library.libraryAuthorsUnknown
  val libraryNoDescription: String get() = library.libraryNoDescription
  val libraryBooksCountBadge: (Int) -> String get() = library.libraryBooksCountBadge
  val librarySearchPromptTip: String get() = library.librarySearchPromptTip
  val libraryGenreOffline: String get() = library.libraryGenreOffline
  val libraryOfflineEmptyMsg: String get() = library.libraryOfflineEmptyMsg
  val libraryOfflineSaveBtn: String get() = library.libraryOfflineSaveBtn
  val libraryOfflineSavedBadge: String get() = library.libraryOfflineSavedBadge
  val libraryOfflineRemoveBtn: String get() = library.libraryOfflineRemoveBtn
  val libraryOfflineSavingMsg: String get() = library.libraryOfflineSavingMsg
  val libraryReaderReadBtn: String get() = library.libraryReaderReadBtn
  val libraryReaderTextMode: String get() = library.libraryReaderTextMode
  val libraryReaderWebMode: String get() = library.libraryReaderWebMode
  val libraryReaderPageCounter: (Int, Int) -> String get() = library.libraryReaderPageCounter
  val libraryReaderPrevPage: String get() = library.libraryReaderPrevPage
  val libraryReaderNextPage: String get() = library.libraryReaderNextPage
  val libraryReaderLoadingText: String get() = library.libraryReaderLoadingText
  val libraryReaderPaperLight: String get() = library.libraryReaderPaperLight
  val libraryReaderPaperSepia: String get() = library.libraryReaderPaperSepia
  val libraryReaderPaperDark: String get() = library.libraryReaderPaperDark
  val libraryGenreFavorites: String get() = library.libraryGenreFavorites
  val libraryFavoritesEmptyMsg: String get() = library.libraryFavoritesEmptyMsg
  val libraryAddFavoriteBtn: String get() = library.libraryAddFavoriteBtn
  val libraryRemoveFavoriteBtn: String get() = library.libraryRemoveFavoriteBtn
  val libraryBookmarkBtn: String get() = library.libraryBookmarkBtn
  val libraryBookmarkedBadge: (Int) -> String get() = library.libraryBookmarkedBadge
  val libraryResumeFromBookmarkBtn: (Int) -> String get() = library.libraryResumeFromBookmarkBtn
  val libraryFinishBookBtn: String get() = library.libraryFinishBookBtn
  val libraryFinishedBadge: String get() = library.libraryFinishedBadge
  val libraryAuthRequiredMsg: String get() = library.libraryAuthRequiredMsg
  val profileTabLibrary: String get() = library.profileTabLibrary
  val profileFinishedBooksTitle: String get() = library.profileFinishedBooksTitle
  val profileBookmarksTitle: String get() = library.profileBookmarksTitle
  val profileFavoritesEmptyMsg: String get() = library.profileFavoritesEmptyMsg
  val profileFinishedEmptyMsg: String get() = library.profileFinishedEmptyMsg
  val profileBookmarksEmptyMsg: String get() = library.profileBookmarksEmptyMsg
  val libraryBookmarkSavedToast: (Int) -> String get() = library.libraryBookmarkSavedToast
  val libraryBookFinishedToast: String get() = library.libraryBookFinishedToast
}

data class AppLibraryStrings(
  val libraryTitle: String,
  val librarySubtitle: String,
  val libraryLangKk: String,
  val libraryLangEn: String,
  val libraryLangRu: String,
  val libraryLangAll: String,
  val libraryGenreTop100: String,
  val libraryGenreFiction: String,
  val libraryGenreScience: String,
  val libraryGenreHistory: String,
  val libraryGenreComputers: String,
  val libraryGenrePsychology: String,
  val libraryGenreJuvenile: String,
  val libraryGenreBiography: String,
  val libraryGenreBusiness: String,
  val librarySearchBooksTitle: String,
  val librarySearchBooksHint: String,
  val librarySearchBooksAction: String,
  val librarySearchFabDesc: String,
  val libraryLoadingBooks: String,
  val libraryLoadMoreBooksBtn: String,
  val libraryEmptyBooks: String,
  val libraryRetryBtn: String,
  val libraryPagesBadge: (Int) -> String,
  val libraryOpenBookBtn: String,
  val libraryAuthorsUnknown: String,
  val libraryNoDescription: String,
  val libraryBooksCountBadge: (Int) -> String,
  val librarySearchPromptTip: String,
  val libraryGenreOffline: String,
  val libraryOfflineEmptyMsg: String,
  val libraryOfflineSaveBtn: String,
  val libraryOfflineSavedBadge: String,
  val libraryOfflineRemoveBtn: String,
  val libraryOfflineSavingMsg: String,
  val libraryReaderReadBtn: String,
  val libraryReaderTextMode: String,
  val libraryReaderWebMode: String,
  val libraryReaderPageCounter: (Int, Int) -> String,
  val libraryReaderPrevPage: String,
  val libraryReaderNextPage: String,
  val libraryReaderLoadingText: String,
  val libraryReaderPaperLight: String,
  val libraryReaderPaperSepia: String,
  val libraryReaderPaperDark: String,
  val libraryGenreFavorites: String,
  val libraryFavoritesEmptyMsg: String,
  val libraryAddFavoriteBtn: String,
  val libraryRemoveFavoriteBtn: String,
  val libraryBookmarkBtn: String,
  val libraryBookmarkedBadge: (Int) -> String,
  val libraryResumeFromBookmarkBtn: (Int) -> String,
  val libraryFinishBookBtn: String,
  val libraryFinishedBadge: String,
  val libraryAuthRequiredMsg: String,
  val profileTabLibrary: String,
  val profileFinishedBooksTitle: String,
  val profileBookmarksTitle: String,
  val profileFavoritesEmptyMsg: String,
  val profileFinishedEmptyMsg: String,
  val profileBookmarksEmptyMsg: String,
  val libraryBookmarkSavedToast: (Int) -> String,
  val libraryBookFinishedToast: String,
)

data class AppPlannerStrings(
  val widgetAuthRequiredTitle: String,
  val widgetAuthRequiredMsg: String,
  val profileTabTempSchedule: String,
  val profileTabKmzh: String,
  val tempScheduleTitle: String,
  val tempScheduleIsolationNote: String,
  val addTempLessonBtn: String,
  val editTempLessonTitle: String,
  val tempStartDateLabel: String,
  val tempEndDateLabel: String,
  val tempActiveBadge: String,
  val tempInactiveBadge: String,
  val tempBadgeShort: String,
  val tempConflictBannerTitle: String,
  val tempConflictBannerMsg: (Int) -> String,
  val tempMoveSwapBtn: String,
  val tempResetMovesBtn: String,
  val tempMovedBadge: String,
  val tempChooseSlotTitle: String,
  val tempSwapWithLabel: (String) -> String,
  val tempEmptySlotLabel: String,
  val tempNoTeacherLinkedHint: String,
  val tempQuickWeekBtn: String,
  val tempQuickTwoWeeksBtn: String,
  val tempQuickMonthBtn: String,
  val tempListSectionTitle: String,
  val tempDateRangeSummary: (String, String) -> String,
  val kmzhTitle: String,
  val kmzhSubtitle: String,
  val addKmzhBtn: String,
  val editKmzhTitle: String,
  val kmzhDateLabel: String,
  val kmzhTodayChip: String,
  val kmzhTomorrowChip: String,
  val kmzhAllFilterChip: String,
  val kmzhTodayFilterChip: String,
  val kmzhTopicLabel: String,
  val kmzhObjectiveLabel: String,
  val kmzhAttachPdfBtn: String,
  val kmzhReplacePdfBtn: String,
  val kmzhRemovePdfBtn: String,
  val kmzhOpenPdfBtn: String,
  val kmzhPdfAttachedBadge: String,
  val kmzhPinWidgetCardTitle: String,
  val kmzhPinWidgetCardSubtitle: String,
  val kmzhPinWidgetBtn: String,
  val kmzhEmptyMsg: String,
  val kmzhPdfReadError: String,
  val kmzhTodayWidgetHeader: String,
  val tempSelectTeacherLabel: String,
  val tempSelectClassLabel: String,
  val tempSearchTeacherHint: String,
  val tempTeacherLessonsPreview: (Int) -> String,
  val tempAutoExpireNote: String,
  val tempNoClassesForTeacherMsg: String,
  val tempImportLessonsBtn: String,
  val kmzhUploadPdfAiBtn: String,
  val kmzhAiScanningMsg: String,
  val kmzhAiSuccessMsg: (Int) -> String,
  val kmzhAiEmptyError: String,
  val kmzhChapterLabel: String,
  val kmzhTableDateHeader: String,
  val kmzhTableTopicHeader: String,
  val kmzhTableObjectiveHeader: String,
  val kmzhPdfGroupTitle: (String) -> String,
  val kmzhTodayAllClassesHeader: (Int) -> String,
  val kmzhClassUnspecified: String,
  val kmzhLessonsCountBadge: (Int) -> String,
  val kmzhNoLessonToday: String,
  val kmzhNextTopicLabel: (String, String) -> String,
  val kmzhTodayBadge: String,
  val kmzhRemoveClassBtn: String,
  val kmzhRemoveClassConfirmTitle: String,
  val kmzhRemoveClassConfirmMsg: (String, Int) -> String,
  val kmzhClassCountChip: (Int) -> String,
  val kmzhAiScanningProgressMsg: (Int, Int, Int) -> String,
  val kmzhClassesGridTitle: String,
  val widgetPrevBtn: String,
  val widgetNextBtn: String,
  val profileTabPersonalSchedule: String,
  val personalScheduleTitle: String,
  val personalSchedulePickTeacherTitle: String,
  val personalSchedulePickTeacherSubtitle: String,
  val personalScheduleChooseTeacherBtn: String,
  val personalScheduleChangeTeacherBtn: String,
  val personalScheduleDialogTitle: String,
  val personalScheduleTempMergedBadge: (Int) -> String,
  val personalScheduleAddTempShortcut: String,
  val personalScheduleLockScreenCardTitle: String,
  val personalScheduleLockScreenCardSubtitle: String,
  val personalSchedulePinDailyWidgetBtn: String,
  val dailyWidgetTitle: String,
  val dailyWidgetSelectTeacherHint: String,
  val dailyWidgetTodayChip: String,
  val dailyWidgetPastDayStatus: String,
  val dailyWidgetFutureDayStatus: (Int) -> String,
  val dailyWidgetLessonRunning: (Int) -> String,
  val dailyWidgetLessonFinished: String,
  val dailyWidgetLessonUpcoming: (Int) -> String,
  val dailyWidgetLessonUpcomingBadge: String,
  val dailyWidgetNoTopicLabel: String,
  val dailyWidgetTopicPrefix: (String) -> String,
  val dailyWidgetPrevDayBtn: String,
  val dailyWidgetNextDayBtn: String,
  val kmzhEditGroupBtn: String,
  val kmzhEditGroupDialogTitle: String,
  val kmzhCustomTitleLabel: String,
  val kmzhCustomTitleHint: String,
  val kmzhLinkClassLabel: String,
  val kmzhNoClassLinkedOption: String,
  val kmzhCustomClassPlaceholder: String,
  val kmzhSubjectMatchLabel: String,
  val kmzhLinkedClassBadge: (String) -> String,
  val kmzhUnmatchedWidgetSection: String,
)

data class AppExtendedStrings(
  val openFacebookPageBtn: String,
  val publishToFacebookToggle: String,
  val publishToFacebookHint: String,
  val fbPublishedSuccessMsg: String,
  val fbComposerFallbackMsg: String,
  val fbCopiedToastMsg: String,
  val navNewsFeed: String,
  val newsFeedHeader: String,
  val openNewsFeedBtn: String,
  val newsFeedSearchHint: String,
  val newsFeedFilterAll: String,
  val newsFeedFilterLive: String,
  val newsFeedFilterPhotos: String,
  val newsFeedPostsCount: (Int) -> String,
  val newsFeedReadMore: String,
  val newsFeedShowLess: String,
  val newsFeedOfflineNotice: String,
  val newsFeedEmptyMsg: String,
  val newsFeedClearFilterBtn: String,
  val schoolNewsShort: String,
  val projectAuthorRole: String,
  val projectAuthorName: String,
  val projectAuthorInstagramHandle: String,
  val projectAuthorInstagramUrl: String,
  val authOptionsTitle: String,
  val authOptionsSubtitle: String,
  val authOptionGoogleBtn: String,
  val authOptionDirectBtn: String,
  val authRegisterViaGoogleBtn: String,
  val authRegisterChoiceTitle: String,
  val profileEditDataBtn: String,
  val profileEditLoginLockedHint: String,
  val profileEditSavedMsg: String,
  val mapGoogleOnlyNote: String,
  val adminNewsImageUrlLabel: String,
  val adminNewsVideoUrlLabel: String,
  val watchYoutubeVideoBtn: String,
  val openInYoutubeBtn: String,
  val closePostBtn: String,
  val readPostInApp: String,
  val adminLoginBtn: String,
  val adminLoginDialogTitle: String,
  val adminLoginHint: String,
  val mapReloadTilesBtn: String,
  val mapTileRetryHint: String,
  val newsDiagnosticsTitle: String,
  val newsDiagnosticsHint: String,
  val lockScreenWidgetTitle: String,
  val lockScreenWidgetSubtitle: String,
  val lockScreenWidgetActiveNote: (String) -> String,
  val lockScreenWidgetPermissionNote: String,
  val photoLoadFallbackLabel: String,
  val fbAutoConfigTitle: String,
  val fbAutoConfigSubtitle: String,
  val fbPageIdLabel: String,
  val fbTokenLabel: String,
  val fbTokenPlaceholder: String,
  val fbPasteBtn: String,
  val fbOpenExplorerBtn: String,
  val fbSaveAndSyncBtn: String,
  val fbResetConfigBtn: String,
  val fbStatusConnected: (String, Int) -> String,
  val fbStatusDisconnected: String,
  val fbConfigBtnShort: String,
  val fbTokenSecretsActive: String,
  val newsSocialLikeLabel: String,
  val newsSocialCommentsLabel: String,
  val newsSocialSignInBannerTitle: String,
  val newsSocialSignInBannerSubtitle: String,
  val newsSocialSignedInAs: (String) -> String,
  val newsSocialCommentHint: String,
  val newsSocialSendCommentBtn: String,
  val newsSocialNoCommentsMsg: String,
  val newsSocialSignInRequiredMsg: String,
  val newsSocialEditCommentTitle: String,
  val newsSocialDefaultRole: String,
  val newsSocialLikedByPrefix: (Int) -> String,
  val newsSocialJustNow: String,
  val newsSocialAuthCancelledMsg: String,
  val newsSocialDeleteConfirmTitle: String,
  val clubsEntTestsTitle: String,
  val clubsEntTestsSubtitle: String,
  val clubsOlympiadTitle: String,
  val clubsOlympiadSubtitle: String,
  val clubsScheduleTitle: String,
  val clubsScheduleSubtitle: String,
  val clubsOjsbPisaTitle: String,
  val clubsOjsbPisaSubtitle: String,
  val clubsScoreLabel: (Int, Int) -> String,
  val clubsResetQuizBtn: String,
  val clubsShowSolutionBtn: String,
  val clubsHideSolutionBtn: String,
  val clubsCoachLabel: String,
  val clubsGradesLabel: String,
  val entVariantsCountBadge: (Int, Int) -> String,
  val entVariantTitle: (Int) -> String,
  val entQuestionsCountShort: (Int) -> String,
  val entGeneralSectionBadge: String,
  val entUniqueQuestionsNote: String,
  val entNextVariantBtn: (Int) -> String,
  val entBackBtn: String,
  val entLoadingBankMsg: String,
  val olympiadResourcesCount: (Int) -> String,
  val olympiadOpenPdfBtn: String,
  val olympiadPdfCachedBadge: String,
  val olympiadPdfDownloadingMsg: String,
  val olympiadPdfErrorMsg: String,
  val olympiadPdfPagesCount: (Int) -> String,
  val olympiadPdfPageLabel: (Int, Int) -> String,
  val loadOlderNewsBtn: String,
  val loadingOlderNews: String,
  val loginIdentifierLabel: String,
  val forgotPasswordBtn: String,
  val recoveryTitle: String,
  val recoveryStep1Hint: String,
  val recoveryIdentifierInputLabel: String,
  val recoveryChooseChannelLabel: String,
  val recoveryChannelPhone: String,
  val recoveryChannelEmail: String,
  val recoverySendCodeBtn: String,
  val recoveryCodeLabel: String,
  val recoveryInAppCodeBanner: (String) -> String,
  val recoveryVerifyCodeBtn: String,
  val recoveryNewPasswordLabel: String,
  val recoveryConfirmPasswordLabel: String,
  val recoveryResetSubmitBtn: String,
  val recoveryAccountNotFoundError: String,
  val recoveryInvalidCodeError: String,
  val recoveryPasswordMismatchError: String,
  val recoverySuccessMsg: String,
  val recoveryChannelMissingError: String,
  val recoveryResendCodeBtn: String,
  val lockedRegistrationTitle: String,
  val lockedRegistrationMsg: String,
  val lockedGoToAuthBtn: String,
  val entTestsTabLabel: String,
  val entHistoryTabLabel: (Int) -> String,
  val entAnswerSheetTitle: String,
  val entAnswerSheetProgress: (Int, Int) -> String,
  val entSaveAttemptBtn: String,
  val entAttemptSavedBadge: String,
  val entTimerLabel: (String) -> String,
  val entHistoryEmptyTitle: String,
  val entHistoryEmptyTip: String,
  val entHistorySummaryTitle: (Int, Int) -> String,
  val entHistoryTimeSpent: (String) -> String,
  val entHistoryWrongCount: (Int) -> String,
  val entHistoryAllCorrect: String,
  val entHistoryYourAnswer: (String) -> String,
  val entHistoryCorrectAnswer: (String) -> String,
  val entHistoryNotAnswered: String,
  val entHistoryClearBtn: String,
  val profileTitle: String,
  val profileTabInfo: String,
  val profileTabResults: (Int) -> String,
  val profileDataSectionTitle: String,
  val profileAuthMethodLabel: String,
  val profileAuthMethodLocal: String,
  val profileAuthMethodGoogle: String,
  val profileAuthMethodAdmin: String,
  val profileChangePasswordTitle: String,
  val profileCurrentPasswordLabel: String,
  val profileNewPasswordLabel: String,
  val profileConfirmPasswordLabel: String,
  val profileChangePasswordBtn: String,
  val profileWrongCurrentPasswordError: String,
  val profilePasswordChangedSuccess: String,
  val profileGooglePasswordNote: String,
  val profileAdminPasswordNote: String,
  val profileNotSpecified: String,
  val usersDbTitle: String,
  val usersDbSubtitle: String,
  val usersDbOpenBtn: String,
  val usersDbSearchHint: String,
  val usersDbExportDriveBtn: String,
  val usersDbShareSheetBtn: String,
  val usersDbExportSuccessMsg: String,
  val usersDbExportErrorMsg: String,
  val usersDbRegisteredAtLabel: String,
  val usersDbPasswordChangedAtLabel: String,
  val usersDbTotalCount: (Int) -> String,
  val usersDbCloudMethod: String,
  val usersDbLocalMethod: String,
  val emailOptionalLabel: String,
  val regNameError: String,
  val regPhoneError: String,
  val regLoginError: String,
  val regPasswordError: String,
  val regEmailError: String,
  val duplicatePhoneError: String,
  val duplicateEmailError: String,
  val duplicateLoginError: String,
  val birthDateLabel: String,
  val birthDayLabel: String,
  val birthMonthLabel: String,
  val birthYearLabel: String,
  val regBirthDateError: String,
  val genderLabel: String,
  val regGenderError: String,
  val studentClassLabel: String,
  val gradeNumberLabel: String,
  val classLetterLabel: String,
  val regClassError: String,
  val teacherSubjectLabel: String,
  val selectSubjectHint: String,
  val regSubjectError: String,
  val usersDbDeleteAllBtn: String,
  val usersDbDeleteConfirmTitle: String,
  val usersDbDeleteConfirmMsg: String,
  val usersDbDeleteConfirmAction: String,
  val usersDbDeletedAllMsg: String,
  val iinLabel: String,
  val regIinError: String,
  val teacherExperienceLabel: String,
  val teacherExperiencePlaceholder: String,
  val teacherFullNameLabel: String,
  val teacherIinLabel: String,
  val fillOrEditTeacherProfileBtn: String,
  val openMyTeacherProfileBtn: String,
  val iinMergedBadge: String,
  val iinMergedSuccessMsg: String,
  val profileTeacherDetailsTitle: String,
  val entTrackStandardLabel: String,
  val entTrackCreativeLabel: String,
  val entCoreSubjectsTitle: String,
  val entProfilePairSelectTitle: String,
  val entCreativeSubjectsNote: String,
  val entCoreStandardSummary: String,
  val entMultiChoiceBadge: String,
  val entScorePointsLabel: (Int, Int) -> String,
  val entFinishAndCheckBtn: String,
  val entFinishIncompleteTitle: String,
  val entFinishIncompleteMsg: (Int, Int) -> String,
  val entContinueTestBtn: String,
  val entAnsweredCheckPendingNote: String,
  val entBottomSheetShowLabel: String,
  val entAllSubjectsChip: String,
)

fun stringsFor(language: AppLanguage): AppStrings =
  when (language) {
    AppLanguage.KK ->
      AppStrings(
        appTitle = "«Күйкен жалпы білім беретін мектеп» КММ",
        schoolSubtitle = "Бейнеу ауданы",
        navHome = "Басты",
        navSchedule = "Кесте",
        navSchoolLife = "Мектеп",
        navPortal = "Портал",
        navContacts = "Байланыс",
        openPortal = "Сайтты ашу",
        liveBellTitle = "Қоңырау мәртебесі",
        shiftFirst = "1-ауысым",
        shiftSecond = "2-ауысым",
        lessonLabel = "сабақ өтіп жатыр",
        breakLabel = "Үзіліс уақыты",
        beforeSchoolLabel = "Сабаққа дейін",
        afterSchoolLabel = "Сабақтар аяқталды",
        minutesLeft = { min -> "$min мин қалды" },
        nextLessonPrefix = "Келесі",
        fullScheduleBtn = "Толық кесте",
        onlineTimeBadge = "Онлайн уақыт (GMT+5)",
        phoneTimeBadge = "Телефон уақыты",
        currentPrefix = "Қазір",
        quickSectionsTitle = "Жылдам бөлімдер",
        clubsShort = "Үйірмелер",
        canteenShort = "Асхана",
        libraryShort = "Кітапхана",
        safetyShort = "Қауіпсіздік",
        newsTitle = "Мектеп жаңалықтары",
        liveBadge = "Facebook",
        offlineBadge = "Facebook",
        refresh = "Жаңарту",
        loadingNews = "Жаңалықтар жүктелуде...",
        readOnSite = "Толық оқу",
        scheduleHeader = "Қоңырау және сабақ кестесі",
        scheduleSubheader = "Оқу үдерісінің уақыт тәртібі",
        bellDurationNote = "Әр сабақ 40 минут • Негізгі үзіліс 10 минут",
        currentLessonTag = "Қазір",
        openLiveTimetable = "Сайттан сабақ кестесін көру",
        schoolLifeHeader = "Мектеп өмірі мен құжаттар",
        searchHint = "Бөлімді іздеу (мысалы: асхана, үйірме)...",
        filterAll = "Барлығы",
        filterClubs = "Үйірмелер",
        filterCanteen = "Асхана",
        filterLibrary = "Кітапхана",
        filterAchievements = "Мектеп жетістіктері",
        filterSafety = "Қауіпсіздік",
        filterAdmin = "Әкімшілік",
        filterDocs = "Құжаттар",
        noMatchesTitle = "Ештеңе табылмады",
        noMatchesTip = "Іздеу сөзін өзгертіп көріңіз немесе «Барлығы» сүзгісін таңдаңыз.",
        openSectionOnSite = "Порталда ашу",
        portalHeader = "Ресми сайт",
        portalLoadingError = "Бетті жүктеу мүмкін болмады. Интернет байланысын тексеріңіз.",
        retry = "Қайталау",
        openExternalBrowser = "Браузерде ашу",
        shareLink = "Бөлісу",
        contactsHeader = "Байланыс және баптаулар",
        schoolPassportTitle = "Мектеп паспорты",
        directorLabel = "Мектеп директоры",
        addressLabel = "Мекенжайы",
        capacityLabel = "Жобалық қуаты",
        floorsLabel = "Қабат саны",
        areaLabel = "Жалпы аумағы",
        callAction = "Қоңырау шалу",
        emailAction = "Пошта жазу",
        mapAction = "Картадан көру",
        instagramAction = "Instagram парақшасы",
        websiteAction = "Ресми сайт",
        appearanceTitle = "Тіл және безендіру",
        languageLabel = "Қосымша тілі",
        themeLabel = "Түс режимі",
        themeSystem = "Жүйелік",
        themeLight = "Ашық",
        themeDark = "Қараңғы",
        noAppError = "Бұл әрекетті орындайтын қосымша табылмады.",
        mapSectionTitle = "Күйкен мектебі және карта",
        mapSectionSubtitle = "Мектептің орналасқан жері және бағыт",
        openInGoogleMaps = "Google Maps-та ашу",
        expandMap = "Үлкейту",
        closeMap = "Жабу",
        registeredUsersTitle = "Тіркелген қолданушылар",
        noRegisteredUsersYet = "Әзірге тіркелген қолданушылар жоқ. Алғашқы болып тіркеліңіз!",
        googleSignInToRegister = "Қосымшаға тіркеліп, картадан көріну және басқа тіркелген адамдарды көру үшін Google арқылы кіріңіз.",
        signInWithGoogleBtn = "Google арқылы кіру / Тіркелу",
        signOutBtn = "Шығу",
        registerTitle = "Қолданушыны тіркеу",
        editProfileTitle = "Тіркеу деректерін жаңарту",
        fullNameLabel = "Аты-жөні",
        phoneLabel = "Телефон нөмірі",
        loginLabel = "Логин (кемі 3 таңба)",
        passwordLabel = "Құпиясөз / Пароль (кемі 4 таңба)",
        emailInputLabel = "Пошта (Email)",
        roleSelectLabel = "Мәртебесі",
        areaSelectLabel = "Бейнеудегі аумағы",
        saveRegistrationBtn = "Тіркелуді сақтау",
        registrationSavedMsg = "Тіркелу сәтті сақталды! Сіз картада көрініп тұрсыз.",
        validationErrorMsg = "Барлық өрістерді дұрыс толтырыңыз (Аты-жөні, телефон, логин, пароль, email).",
        googleMapsKeyHint = "Онлайн карта (Күйкен мектебі • Бейнеу)",
        mobileViewLabel = "Телефон",
        desktopViewLabel = "Компьютер",
        liveMapBadge = "LIVE • Нақты уақыт",
        streetLayerLabel = "Карта",
        satelliteLayerLabel = "Спутник",
        directRegisterTab = "Тіркелу",
        directLoginTab = "Логинмен кіру",
        loginBtn = "Кіру",
        loginFailedMsg = "Логин немесе құпиясөз қате. Алдымен тіркеліп алыңыз.",
        googleSyncBtn = "Google арқылы бұлтқа қосу (жалпы карта)",
        localSavedNotice = "Сіз картада көрініп тұрсыз! Барлық қолданушылармен онлайн синхрондау үшін Google арқылы қосыңыз.",
        schoolCoordsLabel = "45.305234° N, 55.169442° E • Бейнеу, Шағырлы к-сі, 1",
        adminModeActiveTitle = "Әкімші режимі белсенді (admin)",
        adminModeSubtitle = "Сабақ кестесін, жаңалықтарды өңдеу және тіркелгендер тізімін көру ашық",
        adminUsersTitle = "Тіркелген қолданушылар тізімі (Әкімші доступы)",
        adminNoUsersMsg = "Тіркелген қолданушылар әзірге жоқ.",
        adminAddLessonBtn = "+ Сабақ қосу",
        adminEditLessonTitle = "Сабақ уақытын өңдеу",
        adminResetScheduleBtn = "Әдепкі кестеге қайтару",
        adminLessonNumLabel = "Сабақ нөмірі (1–10)",
        adminStartTimeLabel = "Басталуы (СС:ММ)",
        adminEndTimeLabel = "Аяқталуы (СС:ММ)",
        adminTimeFormatError = "Уақытты дұрыс енгізіңіз (мыс: 08:00 және 08:45, басталуы аяқталуынан кіші болуы керек).",
        adminAddNewsBtn = "+ Жаңалық қосу",
        adminEditNewsTitle = "Жаңалықты өңдеу",
        adminResetNewsBtn = "Бастапқы жаңалықтарға қайтару",
        adminNewsTitleKkLabel = "Тақырыбы (Қазақша)",
        adminNewsTitleRuLabel = "Тақырыбы (Орысша, міндетті емес)",
        adminNewsCategoryLabel = "Санаты (мыс: Хабарландыру)",
        adminNewsDateLabel = "Күні (мыс: 27.11.2026)",
        adminNewsSummaryLabel = "Қысқаша мазмұны",
        adminNewsUrlLabel = "Сілтеме (URL)",
        saveAction = "Сақтау",
        cancelAction = "Бас тарту",
        deleteAction = "Өшіру",
        editAction = "Өңдеу",
        reservedAdminLoginError = "«admin» логині жүйе әкімшісіне бекітілген. Басқа логин таңдаңыз.",
        pinWidgetBtn = "Басты және құлыптау экранына виджет қосу",
        pinWidgetHint = "Телефонның басты немесе құлыптау экранына сабақ кестесінің виджетін орнатыңыз",
        classScheduleTab = "Сабақ кестесі",
        bellScheduleTab = "Қоңырау кестесі",
        selectClassLabel = "Сынып",
        allGradesLabel = "Барлығы",
        gradeShortSuffix = "-сын.",
        homeroomTeacherLabel = "Сынып жетекшісі",
        roomLabel = "Кабинет",
        teacherLabel = "Мұғалім",
        groupLabel = { idx -> "$idx-топ" },
        lessonCountLabel = { count -> "$count сабақ" },
        noLessonsDayMsg = "Бұл күнге сабақтар белгіленбеген.",
        scheduleAcademicYearNote = "2026–2027 оқу жылы • Әр сабақ 40 мин",
        weekdayShortNames = listOf("Дс", "Сс", "Ср", "Бс", "Жм", "Сб", "Жс"),
        weekdayFullNames = listOf("Дүйсенбі", "Сейсенбі", "Сәрсенбі", "Бейсенбі", "Жұма", "Сенбі", "Жексенбі"),
        schoolSectionsTab = "Мектеп бөлімдері",
        teachersTab = "Мұғалімдер",
        teacherSearchHint = "Мұғалімді немесе кабинетті іздеу...",
        teachersCountLabel = { count -> "Барлығы: $count мұғалім" },
        teacherDefaultRoomLabel = "Негізгі кабинет",
        teacherHomeroomBadge = { cls -> "$cls жетекшісі" },
        backToTeachersBtn = "Мұғалімдер тізімі",
        setForWidgetReminderBtn = "Виджетке және еске салғышқа таңдау",
        activeWidgetTeacherBadge = "Виджетте белсенді",
        teacherWidgetCardTitle = "Мұғалім виджеті және 10 мин еске салғыш",
        pinTeacherWidgetBtn = "Мұғалімдер виджетін экранға қосу",
        reminderToggleTitle = "Сабаққа 10 мин қалғанда хабарлама",
        reminderToggleSubtitle = "Таңдалған мұғалімнің немесе ауысымның келесі сабағына 10 минут қалғанда ескерту",
        reminderNextSummary = { t -> "Келесі ескерту: $t" },
        reminderDisabledMsg = "Хабарлама алу үшін рұқсат беріп, қосқышты қосыңыз",
        reminderAllBellMode = "Барлық ауысым қоңыраулары",
        adminAddTeacherBtn = "+ Мұғалім қосу",
        adminEditTeacherTitle = "Мұғалім деректері",
        adminResetTeachersBtn = "Мұғалімдерді қалпына келтіру",
        adminTeacherNameLabel = "Мұғалімнің аты-жөні",
        adminTeacherRoomLabel = "Негізгі кабинет (мыс: №34)",
        adminHomeroomClassLabel = "Сынып жетекшілігі (мыс: 8 «Б»)",
        adminAddTeacherLessonBtn = "+ Сабақ қосу",
        adminEditTeacherLessonTitle = "Мұғалім сабағын өңдеу",
        adminClassNameLabel = "Сынып (мыс: 11 «А»)",
        adminSubjectLabel = "Пән атауы",
        adminWeekdayLabel = "Апта күні",
        adminShiftLabel = "Ауысым (1 немесе 2)",
        adminAddClassLessonBtn = "+ Сабақ қосу",
        adminEditClassLessonTitle = "Сынып сабағын өңдеу",
        adminResetClassScheduleBtn = "Әдепкі кестеге қайтару",
        selectTeacherForWidgetLabel = "Виджет пен еске салғыш мұғалімі",
        chooseTeacherPlaceholder = "Мұғалімді таңдау (мыс: Ахметова Н)",
        selectTeacherRequiredHint = "Виджет пен 10 мин еске салғыш үшін мұғалімді таңдаңыз",
        weekendLabel = "Демалыс күні",
        weekendSubtitle = "Сенбі және жексенбі — мектепте сабақ жоқ",
        weekendShortBadge = "Демалыс",
        goToMondayBtn = "Дүйсенбі кестесін көру",
        weekendBellBanner = "Бүгін демалыс күні (Сенбі / Жексенбі) — мектепте қоңырау соғылмайды",
        teacherBioTitle = "Кәсіби өмірбаян",
        teacherContactTitle = "Байланыс ақпараты",
        teacherFullScheduleTitle = "Толық апталық кесте",
        scheduleModeFullWeek = "Толық апта",
        scheduleModeByDay = "Күн бойынша",
        teacherSubjectsLabel = "Жүргізетін пәндері",
        teacherClassesLabel = "Сабақ беретін сыныптары",
        teacherReceptionPhoneNote = "Мектеп қабылдау бөлімі",
        teacherDirectPhoneNote = "Тікелей байланыс нөмірі",
        teacherSchoolOfficeLabel = "Оқу кабинеті және мекенжайы",
        teacherHoursPerWeek = { hours -> "$hours сағ/апта" },
        adminTeacherPhoneLabel = "Телефон (міндетті емес)",
        adminTeacherEmailLabel = "Электрондық пошта (міндетті емес)",
        adminTeacherBioLabel = "Кәсіби өмірбаян (міндетті емес)",
        extended =
          AppExtendedStrings(
            openFacebookPageBtn = "Facebook парақша",
            publishToFacebookToggle = "Facebook-ке жариялау",
            publishToFacebookHint = "Сақталған жаңалық мектептің Facebook парақшасына жіберіледі",
            fbPublishedSuccessMsg = "Жаңалық Facebook парақшасына жарияланды!",
            fbComposerFallbackMsg = "Facebook жазба терезесі ашылды (мәтін буферге көшірілді)",
            fbCopiedToastMsg = "Жаңалық мәтіні көшірілді — Facebook-ке қоюға дайын",
            navNewsFeed = "Жаңалықтар",
            newsFeedHeader = "Мектеп жаңалықтары",
            openNewsFeedBtn = "Барлық жазбалар",
            newsFeedSearchHint = "Жазбалар ішінен іздеу...",
            newsFeedFilterAll = "Барлығы",
            newsFeedFilterLive = "Facebook",
            newsFeedFilterPhotos = "Фото / Видео",
            newsFeedPostsCount = { count -> "$count жарияланым" },
            newsFeedReadMore = "Толық мәтін",
            newsFeedShowLess = "Қысқарту",
            newsFeedOfflineNotice = "Facebook парақшасынан жаңалықтар жүктелмеді. Интернетті тексеріңіз немесе «Жаңарту» батырмасын басыңыз.",
            newsFeedEmptyMsg = "Таңдалған сүзгі бойынша жарияланым табылмады.",
            newsFeedClearFilterBtn = "Сүзгіні тазалау",
            schoolNewsShort = "Мектеп жаңалықтары",
            projectAuthorRole = "Жоба авторы",
            projectAuthorName = "Жиенов Коблан Нурниязович",
            projectAuthorInstagramHandle = "@koblan_zhienov",
            projectAuthorInstagramUrl = "https://www.instagram.com/koblan_zhienov",
            authOptionsTitle = "Тіркелу немесе кіру",
            authOptionsSubtitle = "Қосылу тәсілін таңдаңыз: картада көріну үшін Google аккаунтпен немесе қарапайым логинмен тіркеліңіз",
            authOptionGoogleBtn = "Google аккаунт",
            authOptionDirectBtn = "Былай тіркелу",
            authRegisterViaGoogleBtn = "Google арқылы тіркелу",
            authRegisterChoiceTitle = "Тіркелу",
            profileEditDataBtn = "Деректерді өзгерту",
            profileEditLoginLockedHint = "Тіркелген логинді өзгертуге болмайды",
            profileEditSavedMsg = "Деректер сәтті жаңартылды!",
            mapGoogleOnlyNote = "Картада мектептің нақты орны және Google аккаунт арқылы тіркелген қолданушылар ғана көрсетіледі",
            adminNewsImageUrlLabel = "Фото сілтемесі (URL, міндетті емес)",
            adminNewsVideoUrlLabel = "YouTube видео сілтемесі (URL, міндетті емес)",
            watchYoutubeVideoBtn = "Видеоны көру (YouTube)",
            openInYoutubeBtn = "YouTube-та ашу",
            closePostBtn = "Жабу",
            readPostInApp = "Толық оқу",
            adminLoginBtn = "Әкімші кіруі",
            adminLoginDialogTitle = "Әкімші ретінде кіру",
            adminLoginHint = "Жаңалық қосу және кестені өңдеу үшін әкімші логині мен құпиясөзін енгізіңіз.",
            mapReloadTilesBtn = "Картаны жаңарту",
            mapTileRetryHint = "Карта қабаты жүктелмеді. Жаңартуды басыңыз немесе Google Maps-та ашыңыз.",
            newsDiagnosticsTitle = "Желі журналы (Facebook / RSS)",
            newsDiagnosticsHint = "Толық ақпарат Logcat (KuikenNewsRepo) журналында. Тікелей Facebook лентасы үшін AI Studio Secrets ішінде FACEBOOK_ACCESS_TOKEN немесе NEWS_RSS_URL орнатыңыз.",
            lockScreenWidgetTitle = "Құлыптау экранындағы сабақ кестесі",
            lockScreenWidgetSubtitle = "Телефон бұғатталған кезде де ағымдағы және келесі сабақтарды көрсетіп тұрады",
            lockScreenWidgetActiveNote = { cls -> "Белсенді: $cls • Құлыптау экранында көрінеді" },
            lockScreenWidgetPermissionNote = "Құлыптау экранында көрсету үшін хабарлама рұқсатын беріп, қосқышты қосыңыз",
            photoLoadFallbackLabel = "Мектеп жаңалығы",
            fbAutoConfigTitle = "Facebook лентасын автоматты қосу",
            fbAutoConfigSubtitle = "Парақша сілтемесін (немесе ID) және Page Access Token қойыңыз — жаңалықтар бірден жүктеледі",
            fbPageIdLabel = "Facebook парақша (сілтеме немесе ID)",
            fbTokenLabel = "Page Access Token (кілт)",
            fbTokenPlaceholder = "Graph API Explorer-ден алынған токенді қойыңыз",
            fbPasteBtn = "Қою",
            fbOpenExplorerBtn = "Graph API Explorer ашу",
            fbSaveAndSyncBtn = "Сақтау және жүктеу",
            fbResetConfigBtn = "Әдепкі күйге қайтару",
            fbStatusConnected = { src, count -> "Қосылды ($src) • $count жарияланым" },
            fbStatusDisconnected = "Токен енгізілмеген немесе парақша ашық емес",
            fbConfigBtnShort = "Facebook баптау",
            fbTokenSecretsActive = "AI Studio Secrets арқылы автоматты қосылған",
            newsSocialLikeLabel = "Ұнайды",
            newsSocialCommentsLabel = "Пікірлер",
            newsSocialSignInBannerTitle = "Тіркелген қолданушылар қауымдастығы",
            newsSocialSignInBannerSubtitle = "Лайк басу және пікір қалдыру үшін Google арқылы кіріңіз",
            newsSocialSignedInAs = { name -> "Белсенді: $name • Лайк пен пікір ашық" },
            newsSocialCommentHint = "Пікіріңізді жазыңыз...",
            newsSocialSendCommentBtn = "Жіберу",
            newsSocialNoCommentsMsg = "Әзірге пікір жоқ. Бірінші болып пікір қалдырыңыз!",
            newsSocialSignInRequiredMsg = "Лайк басу және пікір қалдыру үшін тіркелген Google аккаунтымен кіріңіз.",
            newsSocialEditCommentTitle = "Пікірді өңдеу",
            newsSocialDefaultRole = "Қатысушы",
            newsSocialLikedByPrefix = { count -> "$count адамға ұнады" },
            newsSocialJustNow = "жаңа ғана",
            newsSocialAuthCancelledMsg = "Кіру тоқтатылды",
            newsSocialDeleteConfirmTitle = "Пікірді өшіру керек пе?",
            clubsEntTestsTitle = "ҰБТ дайындық тесттер",
            clubsEntTestsSubtitle = "Пәндер бойынша интерактивті жаттығу тесттері",
            clubsOlympiadTitle = "Олимпиадаға дайындық",
            clubsOlympiadSubtitle = "Пәндік олимпиада бағыттары және есептер талдауы",
            clubsScheduleTitle = "Үйірмелер кестесі",
            clubsScheduleSubtitle = "Апта күндері, кабинеттер және жетекшілер",
            clubsOjsbPisaTitle = "ОЖСБ және PISA",
            clubsOjsbPisaSubtitle = "Функционалдық сауаттылық тапсырмалары",
            clubsScoreLabel = { correct, total -> "Нәтиже: $correct / $total" },
            clubsResetQuizBtn = "Қайта тапсыру",
            clubsShowSolutionBtn = "Шешімін көру",
            clubsHideSolutionBtn = "Шешімін жасыру",
            clubsCoachLabel = "Жетекші",
            clubsGradesLabel = "Сыныптар",
            entVariantsCountBadge = { vars, qs -> "$vars нұсқа • $qs сұрақ" },
            entVariantTitle = { num -> "$num-нұсқа" },
            entQuestionsCountShort = { qs -> "$qs сұрақ" },
            entGeneralSectionBadge = "Қорытынды бөлім",
            entUniqueQuestionsNote = "Барлық 30 нұсқадағы сұрақтар қайталанбайды",
            entNextVariantBtn = { nextNum -> "Келесі ($nextNum-нұсқа)" },
            entBackBtn = "Артқа",
            entLoadingBankMsg = "ҰБТ тест базасы жүктелуде...",
            olympiadResourcesCount = { count -> "$count PDF кітап / жинақ" },
            olympiadOpenPdfBtn = "PDF ашу",
            olympiadPdfCachedBadge = "Жүктелген",
            olympiadPdfDownloadingMsg = "PDF файл жүктелуде...",
            olympiadPdfErrorMsg = "PDF файлын жүктеу мүмкін болмады. Интернетті тексеріңіз.",
            olympiadPdfPagesCount = { count -> "$count бет" },
            olympiadPdfPageLabel = { page, total -> "$page / $total бет" },
            loadOlderNewsBtn = "Бұрынғыларды ашу",
            loadingOlderNews = "Бұрынғы жазбалар жүктелуде...",
            loginIdentifierLabel = "Логин, телефон немесе почта",
            forgotPasswordBtn = "Құпиясөзді ұмыттыңыз ба?",
            recoveryTitle = "Құпиясөзді қалпына келтіру",
            recoveryStep1Hint = "Тіркелген почта, телефон нөмірі немесе логиніңізді енгізіңіз — қосымша ішінде бір реттік код жасалады.",
            recoveryIdentifierInputLabel = "Пошта (Email), телефон немесе логин",
            recoveryChooseChannelLabel = "Бір реттік код алу тәсілі:",
            recoveryChannelPhone = "Телефонға код",
            recoveryChannelEmail = "Поштаға код",
            recoverySendCodeBtn = "Бір реттік код алу",
            recoveryCodeLabel = "Бір реттік код (6 цифр)",
            recoveryInAppCodeBanner = { code -> "Қосымша ішіндегі бір реттік код: $code (5 мин жарамды)" },
            recoveryVerifyCodeBtn = "Кодты растау",
            recoveryNewPasswordLabel = "Жаңа құпиясөз (кемі 4 таңба)",
            recoveryConfirmPasswordLabel = "Құпиясөзді қайталаңыз",
            recoveryResetSubmitBtn = "Құпиясөзді жаңарту және кіру",
            recoveryAccountNotFoundError = "Бұл телефон, почта немесе логин бойынша тіркелген аккаунт табылмады.",
            recoveryInvalidCodeError = "Бір реттік код қате немесе мерзімі өтіп кетті.",
            recoveryPasswordMismatchError = "Құпиясөз кемі 4 таңба болуы және екі өрісте сәйкес келуі керек.",
            recoverySuccessMsg = "Құпиясөз сәтті жаңартылды!",
            recoveryChannelMissingError = "Таңдалған арна (телефон немесе почта) аккаунтта көрсетілмеген.",
            recoveryResendCodeBtn = "Кодты жаңарту",
            lockedRegistrationTitle = "Тіркелу қажет",
            lockedRegistrationMsg = "ҰБТ тесттері мен олимпиада материалдары тек аккаунтқа кіргеннен кейін ғана ашылады.",
            lockedGoToAuthBtn = "Тіркелу / Кіру",
            entTestsTabLabel = "Тесттер",
            entHistoryTabLabel = { n -> "Тест тарихы ($n)" },
            entAnswerSheetTitle = "Жауап парақшасы",
            entAnswerSheetProgress = { a, t -> "Белгіленді: $a / $t" },
            entSaveAttemptBtn = "Тапсыру және тарихқа сақтау",
            entAttemptSavedBadge = "Тарихқа сақталды ✓",
            entTimerLabel = { t -> "Уақыт: $t" },
            entHistoryEmptyTitle = "Тест тарихы әзірге бос",
            entHistoryEmptyTip = "ҰБТ нұсқаларының бірін тапсырсаңыз, жинаған ұпай, күні-уақыты, жұмсалған уақыт және қате сұрақтар осында сақталады.",
            entHistorySummaryTitle = { count, avg -> "Тапсырылған тест: $count • Орташа: $avg%" },
            entHistoryTimeSpent = { dur -> "Жұмсалған уақыт: $dur" },
            entHistoryWrongCount = { w -> "Қате сұрақтар: $w" },
            entHistoryAllCorrect = "Барлық жауап дұрыс! ✓",
            entHistoryYourAnswer = { ans -> "Сіздің жауабыңыз: $ans" },
            entHistoryCorrectAnswer = { ans -> "Дұрыс жауап: $ans" },
            entHistoryNotAnswered = "Белгіленбеген",
            entHistoryClearBtn = "Тарихты тазалау",
            profileTitle = "Менің профилім",
            profileTabInfo = "Профиль",
            profileTabResults = { n -> "Тест нәтижелері ($n)" },
            profileDataSectionTitle = "Барлық деректер",
            profileAuthMethodLabel = "Кіру тәсілі",
            profileAuthMethodLocal = "Қарапайым логин",
            profileAuthMethodGoogle = "Google аккаунт",
            profileAuthMethodAdmin = "Әкімші (admin)",
            profileChangePasswordTitle = "Құпиясөзді ауыстыру",
            profileCurrentPasswordLabel = "Қазіргі құпиясөз",
            profileNewPasswordLabel = "Жаңа құпиясөз (кемі 4 таңба)",
            profileConfirmPasswordLabel = "Жаңа құпиясөзді қайталаңыз",
            profileChangePasswordBtn = "Құпиясөзді жаңарту",
            profileWrongCurrentPasswordError = "Қазіргі құпиясөз қате енгізілді.",
            profilePasswordChangedSuccess = "Құпиясөз сәтті ауыстырылды!",
            profileGooglePasswordNote = "Google аккаунт құпиясөзі Google есептік жазбасының баптаулары арқылы басқарылады.",
            profileAdminPasswordNote = "Әкімші құпиясөзі қосымша ішінен өзгертілмейді.",
            profileNotSpecified = "Көрсетілмеген",
            usersDbTitle = "Тіркелген қолданушылар базасы",
            usersDbSubtitle = "Құпиясөздер қауіпсіздік үшін шифрланады және кестеге шығарылмайды — тек профиль деректері мен жаңарту уақыты сақталады.",
            usersDbOpenBtn = "Базаны ашу және кестеге жүктеу",
            usersDbSearchHint = "Аты-жөні, логин, телефон немесе почта...",
            usersDbExportDriveBtn = "Google Drive / Файлға сақтау (.csv)",
            usersDbShareSheetBtn = "Google Sheets-ке жіберу",
            usersDbExportSuccessMsg = "Кесте (.csv) сәтті сақталды!",
            usersDbExportErrorMsg = "Кестені сақтау мүмкін болмады.",
            usersDbRegisteredAtLabel = "Тіркелді",
            usersDbPasswordChangedAtLabel = "Құпиясөз жаңартылды",
            usersDbTotalCount = { n -> "Базада: $n адам" },
            usersDbCloudMethod = "Google бұлт",
            usersDbLocalMethod = "Қосымша ішінде",
            emailOptionalLabel = "Пошта (Email, міндетті емес)",
            regNameError = "Аты-жөніңізді жазыңыз (кемі 2 әріп)",
            regPhoneError = "Телефон нөмірін толық енгізіңіз (+7 XXX XXX XX XX)",
            regLoginError = "Логин кемі 3 таңба болуы керек",
            regPasswordError = "Құпиясөз кемі 4 таңба болуы керек",
            regEmailError = "Электрондық пошта міндетті (мыс: name@mail.ru)",
            duplicatePhoneError = "Бұл телефон нөмірі бұрын тіркелген. Қайта тіркелуге болмайды — «Кіру» арқылы кіріңіз.",
            duplicateEmailError = "Бұл электрондық пошта бұрын тіркелген. Қайта тіркелуге болмайды — «Кіру» арқылы кіріңіз.",
            duplicateLoginError = "Бұл логин / аккаунт бұрын тіркелген. Басқа логин таңдаңыз немесе «Кіру» арқылы кіріңіз.",
            birthDateLabel = "Туған күні, айы, жылы (таңдаңыз)",
            birthDayLabel = "Күні",
            birthMonthLabel = "Айы",
            birthYearLabel = "Жылы",
            regBirthDateError = "Туған күні, айы және жылын таңдаңыз",
            genderLabel = "Жынысы",
            regGenderError = "Жынысыңызды таңдаңыз",
            studentClassLabel = "Оқитын сыныбы (таңдаңыз)",
            gradeNumberLabel = "Сынып",
            classLetterLabel = "Литері",
            regClassError = "Оқитын сыныбыңызды таңдаңыз",
            teacherSubjectLabel = "Сабақ беретін пәні (таңдаңыз)",
            selectSubjectHint = "Пәнді таңдау...",
            regSubjectError = "Сабақ беретін пәніңізді таңдаңыз",
            usersDbDeleteAllBtn = "Барлық логиндерді жою (тек админ қалады)",
            usersDbDeleteConfirmTitle = "Барлық тіркелген логиндерді жою керек пе?",
            usersDbDeleteConfirmMsg = "Бұрын тіркелген барлық қолданушы аккаунттары жойылады. Тек әкімші (admin) логині сақталады.",
            usersDbDeleteConfirmAction = "Барлығын жою",
            usersDbDeletedAllMsg = "Барлық қолданушы логиндері жойылды — тек әкімші қалды.",
            iinLabel = "ЖСН (12 сан)",
            regIinError = "ЖСН 12 саннан тұруы тиіс",
            teacherExperienceLabel = "Педагогикалық өтілі (стаж)",
            teacherExperiencePlaceholder = "Мыс: 10 жыл",
            teacherFullNameLabel = "Толық аты-жөні",
            teacherIinLabel = "ЖСН (ИИН)",
            fillOrEditTeacherProfileBtn = "Профильді толтыру / өңдеу",
            openMyTeacherProfileBtn = "Менің мұғалім профилім",
            iinMergedBadge = "ЖСН бойынша біріктірілген профиль",
            iinMergedSuccessMsg = "ЖСН сәйкес келгендіктен екі аккаунт сәтті біріктірілді!",
            profileTeacherDetailsTitle = "Мұғалім профилі және стаж",
            entTrackStandardLabel = "Стандартты ҰБТ (120 сұрақ)",
            entTrackCreativeLabel = "Шығармашылық (30 сұрақ)",
            entCoreSubjectsTitle = "Міндетті негізгі пәндер (автоматты таңдалды)",
            entProfilePairSelectTitle = "Бейіндік пәндер жұбын таңдаңыз (40 + 40 сұрақ)",
            entCreativeSubjectsNote = "Шығармашылық бағытта тек Оқу сауаттылығы (10) және Қазақстан тарихы (20) тапсырылады.",
            entCoreStandardSummary = "Оқу сауаттылығы (10) • Матем. сауаттылық (10) • Қазақстан тарихы (20)",
            entMultiChoiceBadge = "2 балл • Бір немесе бірнеше дұрыс жауап",
            entScorePointsLabel = { earned, max -> "Ұпай: $earned / $max балл" },
            entFinishAndCheckBtn = "Тексеру және аяқтау",
            entFinishIncompleteTitle = "Тестті аяқтау керек пе?",
            entFinishIncompleteMsg = { a, t -> "Барлығы $t сұрақтың $a-і белгіленді. Қалған сұрақтар белгіленбей тексерілсін бе?" },
            entContinueTestBtn = "Жалғастыру",
            entAnsweredCheckPendingNote = "Жауаптар төменгі жауап парағында «Тексеру және аяқтау» басқаннан кейін көрсетіледі",
            entBottomSheetShowLabel = "Жауап парағы",
            entAllSubjectsChip = "Барлығы",
          ),
        planner =
          AppPlannerStrings(
            widgetAuthRequiredTitle = "Виджет қосу — аккаунт арқылы",
            widgetAuthRequiredMsg = "Сабақ кестесін виджет етіп қосу үшін алдымен аккаунтқа кіріңіз немесе тіркеліңіз.",
            profileTabTempSchedule = "Уақытша сабақ",
            profileTabKmzh = "КТЖ",
            tempScheduleTitle = "Ауысым / уақытша сабақ кестесі",
            tempScheduleIsolationNote = "Мұндағы ауысым сабақтары мен орын ауыстырулар тек сіздің жеке кестеңізде сақталады — жалпы мектеп кестесіне еш қатысты болмайды.",
            addTempLessonBtn = "+ Ауысым сабағын қосу",
            editTempLessonTitle = "Ауысым сабағы (уақытша)",
            tempStartDateLabel = "Басталу күні",
            tempEndDateLabel = "Аяқталу күні",
            tempActiveBadge = "Қазір белсенді",
            tempInactiveBadge = "Аралықтан тыс",
            tempBadgeShort = "Уақытша",
            tempConflictBannerTitle = "Сабақтар соғысып тұр!",
            tempConflictBannerMsg = { n -> "Уақыты қабаттасқан $n сабақ табылды. Төмендегі «Орнын ауыстыру» арқылы жеке кестеңізде бос сабаққа жылжытыңыз." },
            tempMoveSwapBtn = "Орнын ауыстыру",
            tempResetMovesBtn = "Бастапқы орнына қайтару",
            tempMovedBadge = "Уақытша ауыстырылған",
            tempChooseSlotTitle = "Сабақтың уақытша орнын таңдау",
            tempSwapWithLabel = { other -> "Орын алмастыру: $other" },
            tempEmptySlotLabel = "Бос уақыт — жылжыту",
            tempNoTeacherLinkedHint = "Жеке мұғалім профилі байланыспаған болса да, ауысым сабақтарын осында уақытша қосып басқара аласыз.",
            tempQuickWeekBtn = "1 апта",
            tempQuickTwoWeeksBtn = "2 апта",
            tempQuickMonthBtn = "1 ай",
            tempListSectionTitle = "Қосылған ауысым сабақтары",
            tempDateRangeSummary = { s, e -> "Аралығы: $s — $e" },
            kmzhTitle = "Күнтізбелік-тақырыптық жоспар (КТЖ)",
            kmzhSubtitle = "Күнтізбелік-тақырыптық жоспар (КТЖ) PDF файлын салыңыз — ЖИ бүкіл кестені күнімен бірге көшіріп береді.",
            addKmzhBtn = "+ КТЖ жоспар салу",
            editKmzhTitle = "Күнтізбелік-тақырыптық жоспар (КТЖ)",
            kmzhDateLabel = "Өткізілетін күні",
            kmzhTodayChip = "Бүгін",
            kmzhTomorrowChip = "Ертең",
            kmzhAllFilterChip = "Барлығы",
            kmzhTodayFilterChip = "Бүгінгі КТЖ",
            kmzhTopicLabel = "Сабақ тақырыбы",
            kmzhObjectiveLabel = "Оқу мақсаты / ескертпе (міндетті емес)",
            kmzhAttachPdfBtn = "PDF форматта салу",
            kmzhReplacePdfBtn = "PDF-ті ауыстыру",
            kmzhRemovePdfBtn = "PDF-ті өшіру",
            kmzhOpenPdfBtn = "PDF ашу",
            kmzhPdfAttachedBadge = "PDF салынды",
            kmzhPinWidgetCardTitle = "Күнделікті КТЖ виджеті",
            kmzhPinWidgetCardSubtitle = "Телефон экранына күнтізбелік-тақырыптық жоспарыңызды күнделікті көрсететін виджет қосыңыз.",
            kmzhPinWidgetBtn = "Күнделікті КТЖ виджетін қосу",
            kmzhEmptyMsg = "Әзірге КТЖ салынбаған. Жоғарыдан PDF файл жүктеңіз — ЖИ тек КТЖ кестесін бүкіл датасымен өзі көшіріп береді.",
            kmzhPdfReadError = "PDF файлын оқу мүмкін болмады. Басқа PDF файл таңдаңыз.",
            kmzhTodayWidgetHeader = "Бүгінгі КТЖ",
            tempSelectTeacherLabel = "Пән мұғалімін таңдаңыз",
            tempSelectClassLabel = "Сабақ беретін сыныпты таңдаңыз",
            tempSearchTeacherHint = "Мұғалімнің атын іздеу...",
            tempTeacherLessonsPreview = { count -> "Таңдалған сыныпта аптасына $count сабақ кестеңізге қосылады:" },
            tempAutoExpireNote = "Көрсетілген аралық біткеннен кейін бұл сабақтар жеке кестеңізден өзі автоматты түрде кетіп қалады.",
            tempNoClassesForTeacherMsg = "Бұл мұғалімде тағайындалған сынып табылмады.",
            tempImportLessonsBtn = "Сабақтарды қосу",
            kmzhUploadPdfAiBtn = "КТЖ PDF салу (ЖИ кестені көшіру)",
            kmzhAiScanningMsg = "ЖИ PDF ішіндегі КТЖ кестесін бүкіл датасымен сканерлеп көшіруде...",
            kmzhAiSuccessMsg = { count -> "ЖИ КТЖ кестесінен $count жолды датасымен сәтті көшірді." },
            kmzhAiEmptyError = "PDF ішінен КТЖ кестесін алу мүмкін болмады. Анық КТЖ PDF файлын таңдап көріңіз.",
            kmzhChapterLabel = "Тарау / Бөлім",
            kmzhTableDateHeader = "Күні",
            kmzhTableTopicHeader = "Сабақ тақырыбы",
            kmzhTableObjectiveHeader = "Сабақ мақсаты",
            kmzhPdfGroupTitle = { name -> "PDF: $name" },
            kmzhTodayAllClassesHeader = { count -> "Бүгінгі сабақ тақырыптары ($count сынып)" },
            kmzhClassUnspecified = "Сынып көрсетілмеген",
            kmzhLessonsCountBadge = { count -> "$count сабақ" },
            kmzhNoLessonToday = "Бүгінге сабақ қойылмаған",
            kmzhNextTopicLabel = { date, topic -> "Келесі ($date): $topic" },
            kmzhTodayBadge = "Бүгін",
            kmzhRemoveClassBtn = "Кетіру",
            kmzhRemoveClassConfirmTitle = "Сынып КТЖ-сын кетіру",
            kmzhRemoveClassConfirmMsg = { title, count -> "«$title» бөліміндегі барлық $count сабақты өшіргіңіз келе ме?" },
            kmzhClassCountChip = { count -> "$count сынып" },
            kmzhAiScanningProgressMsg = { cur, tot, rows ->
              when {
                tot > 0 && cur > 0 ->
                  "ЖИ $cur / $tot-бетті сканерлеуде (табылды: $rows сабақ)..."
                tot > 0 -> "ЖИ КТЖ кестесін сканерлеуде ($tot бет)..."
                else -> "ЖИ PDF ішіндегі КТЖ кестесін бүкіл датасымен сканерлеп көшіруде..."
              }
            },
            kmzhClassesGridTitle = "Сыныптар мен пәндер",
            widgetPrevBtn = "Артқа",
            widgetNextBtn = "Алдыға",
            profileTabPersonalSchedule = "Сабақ кестесі",
            personalScheduleTitle = "Менің сабақ кестем",
            personalSchedulePickTeacherTitle = "Мұғалімдер тізімінен таңдау",
            personalSchedulePickTeacherSubtitle = "Мұғалімдер тізімінен өз есіміңізді таңдаңыз — сабақ кестеңіз бен уақытша сабақтар осында және виджетте көрінеді.",
            personalScheduleChooseTeacherBtn = "Өз есімімді таңдау",
            personalScheduleChangeTeacherBtn = "Ауыстыру",
            personalScheduleDialogTitle = "Мұғалімдер тізімінен өз есіміңізді таңдаңыз",
            personalScheduleTempMergedBadge = { n -> "Уақытша сабақтар қосылды: $n" },
            personalScheduleAddTempShortcut = "Уақытша сабақ қосу / өңдеу",
            personalScheduleLockScreenCardTitle = "Құлыптау экраны және виджет",
            personalScheduleLockScreenCardSubtitle = "Телефон бұғаттаулы (блокировка) бетінде және негізгі экранда сол күнгі сабақтар, тақырып және өтіп жатқан уақыты көрінеді.",
            personalSchedulePinDailyWidgetBtn = "Сабақ кестесі + КТЖ виджетін қосу",
            dailyWidgetTitle = "Сабақ кестесі • КТЖ",
            dailyWidgetSelectTeacherHint = "Профиль → «Сабақ кестесі» ішінен мұғалімдер тізімінен өз есіміңізді таңдаңыз.",
            dailyWidgetTodayChip = "Бүгін",
            dailyWidgetPastDayStatus = "Өткен күн • Сабақтар өтіп кеткен",
            dailyWidgetFutureDayStatus = { n -> "Алдағы күн • $n сабақ" },
            dailyWidgetLessonRunning = { m -> "Өтіп жатыр • $m мин қалды" },
            dailyWidgetLessonFinished = "Өтті ✓",
            dailyWidgetLessonUpcoming = { m -> "$m мин кейін" },
            dailyWidgetLessonUpcomingBadge = "Алда",
            dailyWidgetNoTopicLabel = "КТЖ тақырыбы осы күнге табылмады",
            dailyWidgetTopicPrefix = { t -> "Тақырып: $t" },
            dailyWidgetPrevDayBtn = "Алдыңғы",
            dailyWidgetNextDayBtn = "Келесі",
            kmzhEditGroupBtn = "Өзгерту",
            kmzhEditGroupDialogTitle = "КТЖ атауы мен сыныбы",
            kmzhCustomTitleLabel = "КТЖ атауы",
            kmzhCustomTitleHint = "Мыс: 7 «А» Алгебра (2-тоқсан)",
            kmzhLinkClassLabel = "Байланыстырылған сынып",
            kmzhNoClassLinkedOption = "Сынып таңдалмаған",
            kmzhCustomClassPlaceholder = "немесе сыныпты жазыңыз (мыс: 7 «А»)",
            kmzhSubjectMatchLabel = "Пән атауы (кестемен байланыстыру)",
            kmzhLinkedClassBadge = { cls -> "Сынып: $cls" },
            kmzhUnmatchedWidgetSection = "Бүгінгі КТЖ тақырыптары",
          ),
        library =
          AppLibraryStrings(
            libraryTitle = "Мектеп кітапханасы",
        librarySubtitle = "Google Books • Қазақ, ағылшын, орыс кітаптары және Топ 100",
        libraryLangKk = "Қазақша",
        libraryLangEn = "Ағылшынша",
        libraryLangRu = "Орысша",
        libraryLangAll = "Барлық тіл",
        libraryGenreTop100 = "Топ 100",
        libraryGenreFiction = "Көркем әдебиет",
        libraryGenreScience = "Ғылым",
        libraryGenreHistory = "Тарих",
        libraryGenreComputers = "IT және Код",
        libraryGenrePsychology = "Психология",
        libraryGenreJuvenile = "Балалар әдебиеті",
        libraryGenreBiography = "Өмірбаян",
        libraryGenreBusiness = "Бизнес",
        librarySearchBooksTitle = "Кітаптарды іздеу",
        librarySearchBooksHint = "Кітап атауын немесе авторын енгізіңіз...",
        librarySearchBooksAction = "Іздеу",
        librarySearchFabDesc = "Кітап іздеу",
        libraryLoadingBooks = "Google Books-тан кітаптар жүктелуде...",
        libraryLoadMoreBooksBtn = "Тағы кітаптарды ашу",
        libraryEmptyBooks = "Сұраныс бойынша кітаптар табылмады",
        libraryRetryBtn = "Қайта жүктеу",
        libraryPagesBadge = { pages -> "$pages бет" },
        libraryOpenBookBtn = "Кітапты ашу / Оқу",
        libraryAuthorsUnknown = "Авторы көрсетілмеген",
        libraryNoDescription = "Бұл кітап бойынша сипаттама әзірге қолжетімсіз.",
        libraryBooksCountBadge = { count -> "$count кітап" },
        librarySearchPromptTip = "Тек кітапханадағы кітаптарды атауы немесе авторы бойынша іздеңіз.",
        libraryGenreOffline = "Оффлайн кітаптар",
        libraryOfflineEmptyMsg = "Оффлайн оқуға сақталған кітаптар әлі жоқ. Кез келген кітаптан «Оффлайн сақтау» батырмасын басыңыз.",
        libraryOfflineSaveBtn = "Оффлайн сақтау",
        libraryOfflineSavedBadge = "Оффлайнда бар",
        libraryOfflineRemoveBtn = "Оффлайннан өшіру",
        libraryOfflineSavingMsg = "Кітап оффлайн оқуға сақталуда...",
        libraryReaderReadBtn = "Оқу",
        libraryReaderTextMode = "Мәтін",
        libraryReaderWebMode = "Веб-нұсқа",
        libraryReaderPageCounter = { cur, tot -> "$cur / $tot-бет" },
        libraryReaderPrevPage = "Алдыңғы бет",
        libraryReaderNextPage = "Келесі бет",
        libraryReaderLoadingText = "Кітап мәтіні дайындалуда...",
        libraryReaderPaperLight = "Ақ",
        libraryReaderPaperSepia = "Сепия",
        libraryReaderPaperDark = "Түнгі",
        libraryGenreFavorites = "Таңдаулы",
        libraryFavoritesEmptyMsg = "Таңдаулы кітаптар әлі бос. Кез келген кітаптағы жүрекшені басып таңдаулыға қосыңыз.",
        libraryAddFavoriteBtn = "Таңдаулыға қосу",
        libraryRemoveFavoriteBtn = "Таңдаулыдан алу",
        libraryBookmarkBtn = "Закладка",
        libraryBookmarkedBadge = { p -> "Закладка: $p-бет" },
        libraryResumeFromBookmarkBtn = { p -> "Тоқтаған жерден: $p-бет" },
        libraryFinishBookBtn = "Оқып болдым ✓",
        libraryFinishedBadge = "Оқып болдым ✓",
        libraryAuthRequiredMsg = "Таңдаулы, закладка және оқып болған кітаптар жеке профильде сақталуы үшін тіркеліңіз немесе кіріңіз.",
        profileTabLibrary = "Кітаптар",
        profileFinishedBooksTitle = "Оқып болған кітаптар",
        profileBookmarksTitle = "Закладкалар (тоқтаған жері)",
        profileFavoritesEmptyMsg = "Таңдаулыға әлі кітап қосылмаған.",
        profileFinishedEmptyMsg = "Оқып бітірген кітаптар әлі жоқ. Кітап соңындағы «Оқып болдым» батырмасын басыңыз.",
        profileBookmarksEmptyMsg = "Закладкалар әлі қойылмаған. Онлайн немесе оффлайн оқу кезінде «Закладка» батырмасын басыңыз.",
        libraryBookmarkSavedToast = { p -> "Закладка $p-бетке сақталды ✓" },
        libraryBookFinishedToast = "Кітап «Оқып болған кітаптар» тізіміне қосылды ✓",
          ),
      )
    AppLanguage.RU ->
      AppStrings(
        appTitle = "КГУ «Общеобразовательная школа Куйкен»",
        schoolSubtitle = "Бейнеуский район",
        navHome = "Главная",
        navSchedule = "Звонки",
        navSchoolLife = "Школа",
        navPortal = "Портал",
        navContacts = "Контакты",
        openPortal = "Открыть сайт",
        liveBellTitle = "Статус звонков",
        shiftFirst = "1-смена",
        shiftSecond = "2-смена",
        lessonLabel = "урок идет",
        breakLabel = "Перемена",
        beforeSchoolLabel = "До начала уроков",
        afterSchoolLabel = "Уроки завершены",
        minutesLeft = { min -> "осталось $min мин" },
        nextLessonPrefix = "Далее",
        fullScheduleBtn = "Все звонки",
        onlineTimeBadge = "Онлайн время (GMT+5)",
        phoneTimeBadge = "Время телефона",
        currentPrefix = "Сейчас",
        quickSectionsTitle = "Быстрые разделы",
        clubsShort = "Кружки",
        canteenShort = "Столовая",
        libraryShort = "Библиотека",
        safetyShort = "Безопасность",
        newsTitle = "Новости школы",
        liveBadge = "Facebook",
        offlineBadge = "Facebook",
        refresh = "Обновить",
        loadingNews = "Загружаем новости...",
        readOnSite = "Читать полностью",
        scheduleHeader = "Расписание звонков и уроков",
        scheduleSubheader = "Режим учебного процесса",
        bellDurationNote = "Длительность урока 40 мин • Большая перемена 10 мин",
        currentLessonTag = "Сейчас",
        openLiveTimetable = "Открыть расписание на сайте",
        schoolLifeHeader = "Школьная жизнь и документы",
        searchHint = "Поиск раздела (столовая, кружки)...",
        filterAll = "Все",
        filterClubs = "Кружки",
        filterCanteen = "Столовая",
        filterLibrary = "Библиотека",
        filterAchievements = "Достижения школы",
        filterSafety = "Безопасность",
        filterAdmin = "Администрация",
        filterDocs = "Документы",
        noMatchesTitle = "Ничего не найдено",
        noMatchesTip = "Измените поисковый запрос или выберите фильтр «Все».",
        openSectionOnSite = "Открыть на портале",
        portalHeader = "Официальный сайт",
        portalLoadingError = "Не удалось загрузить страницу. Проверьте подключение к интернету.",
        retry = "Повторить",
        openExternalBrowser = "В браузере",
        shareLink = "Поделиться",
        contactsHeader = "Контакты и настройки",
        schoolPassportTitle = "Паспорт школы",
        directorLabel = "Директор школы",
        addressLabel = "Адрес",
        capacityLabel = "Проектная мощность",
        floorsLabel = "Этажность",
        areaLabel = "Общая площадь",
        callAction = "Позвонить",
        emailAction = "Написать на почту",
        mapAction = "Открыть на карте",
        instagramAction = "Страница Instagram",
        websiteAction = "Официальный сайт",
        appearanceTitle = "Язык и оформление",
        languageLabel = "Язык приложения",
        themeLabel = "Тема оформления",
        themeSystem = "Системная",
        themeLight = "Светлая",
        themeDark = "Темная",
        noAppError = "Не найдено приложение для выполнения действия.",
        mapSectionTitle = "Школа Куйкен на карте",
        mapSectionSubtitle = "Расположение школы и маршрут на карте",
        openInGoogleMaps = "Открыть в Google Maps",
        expandMap = "Развернуть",
        closeMap = "Закрыть",
        registeredUsersTitle = "Зарегистрированные пользователи",
        noRegisteredUsersYet = "Пока нет зарегистрированных пользователей. Станьте первым!",
        googleSignInToRegister = "Войдите через Google, чтобы зарегистрироваться, появиться на карте и видеть других участников.",
        signInWithGoogleBtn = "Войти через Google / Регистрация",
        signOutBtn = "Выйти",
        registerTitle = "Регистрация пользователя",
        editProfileTitle = "Редактировать профиль",
        fullNameLabel = "ФИО (Аты-жөні)",
        phoneLabel = "Номер телефона",
        loginLabel = "Логин (от 3 символов)",
        passwordLabel = "Пароль (от 4 символов)",
        emailInputLabel = "Электронная почта",
        roleSelectLabel = "Статус",
        areaSelectLabel = "Район в Бейнеу",
        saveRegistrationBtn = "Сохранить регистрацию",
        registrationSavedMsg = "Регистрация сохранена! Ваш маркер отображается на карте.",
        validationErrorMsg = "Заполните все поля корректно (ФИО, телефон, логин, пароль, email).",
        googleMapsKeyHint = "Онлайн-карта (Школа Куйкен • Бейнеу)",
        mobileViewLabel = "Телефон",
        desktopViewLabel = "Компьютер",
        liveMapBadge = "LIVE • Реальное время",
        streetLayerLabel = "Карта",
        satelliteLayerLabel = "Спутник",
        directRegisterTab = "Регистрация",
        directLoginTab = "Вход по логину",
        loginBtn = "Войти",
        loginFailedMsg = "Неверный логин или пароль. Сначала пройдите регистрацию.",
        googleSyncBtn = "Синхронизация через Google (общая карта)",
        localSavedNotice = "Вы отображаетесь на карте! Подключите Google для онлайн-синхронизации со всеми участниками.",
        schoolCoordsLabel = "45.305234° N, 55.169442° E • Бейнеу, ул. Шагырлы, 1",
        adminModeActiveTitle = "Режим администратора (admin)",
        adminModeSubtitle = "Доступно редактирование расписания, новостей и список зарегистрированных",
        adminUsersTitle = "Список зарегистрированных пользователей (Админ)",
        adminNoUsersMsg = "Зарегистрированных пользователей пока нет.",
        adminAddLessonBtn = "+ Добавить урок",
        adminEditLessonTitle = "Редактировать урок",
        adminResetScheduleBtn = "Сбросить расписание",
        adminLessonNumLabel = "Номер урока (1–10)",
        adminStartTimeLabel = "Начало (ЧЧ:ММ)",
        adminEndTimeLabel = "Конец (ЧЧ:ММ)",
        adminTimeFormatError = "Введите корректное время (напр. 08:00 и 08:45, начало раньше конца).",
        adminAddNewsBtn = "+ Добавить новость",
        adminEditNewsTitle = "Редактировать новость",
        adminResetNewsBtn = "Сбросить новости",
        adminNewsTitleKkLabel = "Заголовок (Каз)",
        adminNewsTitleRuLabel = "Заголовок (Рус, необязательно)",
        adminNewsCategoryLabel = "Категория (напр. Объявление)",
        adminNewsDateLabel = "Дата (напр. 27.11.2026)",
        adminNewsSummaryLabel = "Краткое содержание",
        adminNewsUrlLabel = "Ссылка (URL)",
        saveAction = "Сохранить",
        cancelAction = "Отмена",
        deleteAction = "Удалить",
        editAction = "Изменить",
        reservedAdminLoginError = "Логин «admin» зарезервирован для администратора. Выберите другой логин.",
        pinWidgetBtn = "Виджет на главный и экран блокировки",
        pinWidgetHint = "Добавьте виджет расписания уроков на главный экран или экран блокировки",
        classScheduleTab = "Расписание уроков",
        bellScheduleTab = "Звонки",
        selectClassLabel = "Класс",
        allGradesLabel = "Все",
        gradeShortSuffix = " кл.",
        homeroomTeacherLabel = "Классный руководитель",
        roomLabel = "Кабинет",
        teacherLabel = "Учитель",
        groupLabel = { idx -> "$idx-группа" },
        lessonCountLabel = { count -> "$count ур." },
        noLessonsDayMsg = "На этот день уроки не назначены.",
        scheduleAcademicYearNote = "2026–2027 учебный год • Урок 40 мин",
        weekdayShortNames = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс"),
        weekdayFullNames = listOf("Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье"),
        schoolSectionsTab = "Разделы",
        teachersTab = "Учителя",
        teacherSearchHint = "Поиск учителя или кабинета...",
        teachersCountLabel = { count -> "Всего: $count учителей" },
        teacherDefaultRoomLabel = "Основной кабинет",
        teacherHomeroomBadge = { cls -> "Кл. рук. $cls" },
        backToTeachersBtn = "Список учителей",
        setForWidgetReminderBtn = "Выбрать для виджета и уведомлений",
        activeWidgetTeacherBadge = "Активен в виджете",
        teacherWidgetCardTitle = "Виджет учителя и уведомление за 10 мин",
        pinTeacherWidgetBtn = "Добавить виджет учителей на экран",
        reminderToggleTitle = "Уведомление за 10 мин до урока",
        reminderToggleSubtitle = "Напоминание за 10 минут до начала следующего урока учителя или смены",
        reminderNextSummary = { t -> "Следующее уведомление: $t" },
        reminderDisabledMsg = "Разрешите уведомления и включите переключатель",
        reminderAllBellMode = "Все звонки смены",
        adminAddTeacherBtn = "+ Добавить учителя",
        adminEditTeacherTitle = "Данные учителя",
        adminResetTeachersBtn = "Сбросить список",
        adminTeacherNameLabel = "ФИО учителя",
        adminTeacherRoomLabel = "Кабинет (напр. №34)",
        adminHomeroomClassLabel = "Классное руководство (необяз.)",
        adminAddTeacherLessonBtn = "+ Добавить урок",
        adminEditTeacherLessonTitle = "Урок учителя",
        adminClassNameLabel = "Класс (напр. 11 «А»)",
        adminSubjectLabel = "Предмет",
        adminWeekdayLabel = "День недели",
        adminShiftLabel = "Смена (1 или 2)",
        adminAddClassLessonBtn = "+ Добавить урок",
        adminEditClassLessonTitle = "Урок класса",
        adminResetClassScheduleBtn = "Сбросить расписание класса",
        selectTeacherForWidgetLabel = "Учитель для виджета и уведомлений",
        chooseTeacherPlaceholder = "Выберите учителя (напр. Ахметова Н)",
        selectTeacherRequiredHint = "Выберите учителя для виджета и уведомления за 10 мин",
        weekendLabel = "Выходной день",
        weekendSubtitle = "Суббота и воскресенье — занятий в школе нет",
        weekendShortBadge = "Выходной",
        goToMondayBtn = "Перейти к понедельнику",
        weekendBellBanner = "Сегодня выходной день (Суббота / Воскресенье) — звонки не звенят",
        teacherBioTitle = "Профессиональная биография",
        teacherContactTitle = "Контактная информация",
        teacherFullScheduleTitle = "Полное расписание",
        scheduleModeFullWeek = "Вся неделя",
        scheduleModeByDay = "По дням",
        teacherSubjectsLabel = "Преподаваемые предметы",
        teacherClassesLabel = "Классы обучения",
        teacherReceptionPhoneNote = "Приёмная школы",
        teacherDirectPhoneNote = "Прямой телефон",
        teacherSchoolOfficeLabel = "Кабинет и адрес школы",
        teacherHoursPerWeek = { hours -> "$hours ч/нед" },
        adminTeacherPhoneLabel = "Телефон (необяз.)",
        adminTeacherEmailLabel = "Эл. почта (необяз.)",
        adminTeacherBioLabel = "Краткая биография (необяз.)",
        extended =
          AppExtendedStrings(
            openFacebookPageBtn = "Страница Facebook",
            publishToFacebookToggle = "Опубликовать в Facebook",
            publishToFacebookHint = "После сохранения новость будет отправлена на страницу школы в Facebook",
            fbPublishedSuccessMsg = "Новость опубликована на странице Facebook!",
            fbComposerFallbackMsg = "Открыт Facebook для публикации (текст скопирован)",
            fbCopiedToastMsg = "Текст новости скопирован — вставьте в Facebook",
            navNewsFeed = "Новости",
            newsFeedHeader = "Новости школы",
            openNewsFeedBtn = "Вся лента",
            newsFeedSearchHint = "Поиск по публикациям...",
            newsFeedFilterAll = "Все",
            newsFeedFilterLive = "Facebook",
            newsFeedFilterPhotos = "Фото / Видео",
            newsFeedPostsCount = { count -> "Публикаций: $count" },
            newsFeedReadMore = "Читать полностью",
            newsFeedShowLess = "Свернуть",
            newsFeedOfflineNotice = "Не удалось загрузить новости со страницы Facebook. Проверьте интернет или нажмите «Обновить».",
            newsFeedEmptyMsg = "По выбранному фильтру публикаций не найдено.",
            newsFeedClearFilterBtn = "Сбросить фильтр",
            schoolNewsShort = "Новости школы",
            projectAuthorRole = "Автор проекта",
            projectAuthorName = "Жиенов Коблан Нурниязович",
            projectAuthorInstagramHandle = "@koblan_zhienov",
            projectAuthorInstagramUrl = "https://www.instagram.com/koblan_zhienov",
            authOptionsTitle = "Регистрация или вход",
            authOptionsSubtitle = "Выберите способ: вход через Google для отображения на карте или обычная регистрация",
            authOptionGoogleBtn = "Google аккаунт",
            authOptionDirectBtn = "Обычная регистрация",
            authRegisterViaGoogleBtn = "Регистрация через Google",
            authRegisterChoiceTitle = "Регистрация",
            profileEditDataBtn = "Изменить данные",
            profileEditLoginLockedHint = "Зарегистрированный логин изменить нельзя",
            profileEditSavedMsg = "Данные профиля успешно обновлены!",
            mapGoogleOnlyNote = "На карте отображается точное местоположение школы и участники, вошедшие через Google",
            adminNewsImageUrlLabel = "Ссылка на фото (URL, необяз.)",
            adminNewsVideoUrlLabel = "Ссылка на YouTube видео (URL, необяз.)",
            watchYoutubeVideoBtn = "Смотреть видео (YouTube)",
            openInYoutubeBtn = "Открыть в YouTube",
            closePostBtn = "Закрыть",
            readPostInApp = "Читать полностью",
            adminLoginBtn = "Вход админа",
            adminLoginDialogTitle = "Вход администратора",
            adminLoginHint = "Введите логин и пароль администратора для добавления новостей и редактирования расписания.",
            mapReloadTilesBtn = "Обновить карту",
            mapTileRetryHint = "Слой карты не загрузился. Нажмите обновить или откройте Google Maps.",
            newsDiagnosticsTitle = "Сетевой журнал (Facebook / RSS)",
            newsDiagnosticsHint = "Подробные ответы сервера пишутся в Logcat (KuikenNewsRepo). Для прямой ленты задайте FACEBOOK_ACCESS_TOKEN или NEWS_RSS_URL в Secrets.",
            lockScreenWidgetTitle = "Виджет расписания на экране блокировки",
            lockScreenWidgetSubtitle = "Показывает текущий урок, перемену и расписание на заблокированном телефоне",
            lockScreenWidgetActiveNote = { cls -> "Активно: $cls • Показывается на экране блокировки" },
            lockScreenWidgetPermissionNote = "Разрешите уведомления и включите переключатель для показа на экране блокировки",
            photoLoadFallbackLabel = "Новости школы",
            fbAutoConfigTitle = "Автоподключение ленты Facebook",
            fbAutoConfigSubtitle = "Вставьте ссылку (или ID) страницы и Page Access Token — лента загрузится автоматически",
            fbPageIdLabel = "Страница Facebook (ссылка или ID)",
            fbTokenLabel = "Page Access Token (ключ)",
            fbTokenPlaceholder = "Вставьте токен из Graph API Explorer",
            fbPasteBtn = "Вставить",
            fbOpenExplorerBtn = "Открыть Graph API Explorer",
            fbSaveAndSyncBtn = "Сохранить и загрузить",
            fbResetConfigBtn = "Сбросить настройки",
            fbStatusConnected = { src, count -> "Подключено ($src) • Постов: $count" },
            fbStatusDisconnected = "Токен не задан или требуется настройка",
            fbConfigBtnShort = "Настройка FB",
            fbTokenSecretsActive = "Подключено автоматически через AI Studio Secrets",
            newsSocialLikeLabel = "Нравится",
            newsSocialCommentsLabel = "Комментарии",
            newsSocialSignInBannerTitle = "Сообщество зарегистрированных пользователей",
            newsSocialSignInBannerSubtitle = "Войдите через Google, чтобы ставить лайки и оставлять комментарии",
            newsSocialSignedInAs = { name -> "Активно: $name • Лайки и комментарии открыты" },
            newsSocialCommentHint = "Напишите комментарий...",
            newsSocialSendCommentBtn = "Отправить",
            newsSocialNoCommentsMsg = "Пока нет комментариев. Станьте первым!",
            newsSocialSignInRequiredMsg = "Войдите через зарегистрированный Google аккаунт, чтобы ставить лайки и оставлять комментарии.",
            newsSocialEditCommentTitle = "Редактировать комментарий",
            newsSocialDefaultRole = "Участник",
            newsSocialLikedByPrefix = { count -> "Понравилось: $count" },
            newsSocialJustNow = "только что",
            newsSocialAuthCancelledMsg = "Вход отменён",
            newsSocialDeleteConfirmTitle = "Удалить комментарий?",
            clubsEntTestsTitle = "Подготовительные тесты ЕНТ",
            clubsEntTestsSubtitle = "Интерактивные тренировочные тесты по предметам",
            clubsOlympiadTitle = "Подготовка к олимпиаде",
            clubsOlympiadSubtitle = "Олимпиадные направления и разбор задач",
            clubsScheduleTitle = "Расписание кружков",
            clubsScheduleSubtitle = "Дни недели, кабинеты и руководители",
            clubsOjsbPisaTitle = "МОДО (ОЖСБ) и PISA",
            clubsOjsbPisaSubtitle = "Задания по функциональной грамотности",
            clubsScoreLabel = { correct, total -> "Результат: $correct / $total" },
            clubsResetQuizBtn = "Пройти заново",
            clubsShowSolutionBtn = "Показать решение",
            clubsHideSolutionBtn = "Скрыть решение",
            clubsCoachLabel = "Руководитель",
            clubsGradesLabel = "Классы",
            entVariantsCountBadge = { vars, qs -> "$vars вар. • $qs вопр." },
            entVariantTitle = { num -> "Вариант $num" },
            entQuestionsCountShort = { qs -> "$qs вопр." },
            entGeneralSectionBadge = "Итоговый раздел",
            entUniqueQuestionsNote = "Вопросы во всех 30 вариантах не повторяются",
            entNextVariantBtn = { nextNum -> "Далее (Вариант $nextNum)" },
            entBackBtn = "Назад",
            entLoadingBankMsg = "Загрузка базы тестов ЕНТ...",
            olympiadResourcesCount = { count -> "$count PDF книг / сборников" },
            olympiadOpenPdfBtn = "Открыть PDF",
            olympiadPdfCachedBadge = "Сохранено",
            olympiadPdfDownloadingMsg = "Загрузка PDF файла...",
            olympiadPdfErrorMsg = "Не удалось загрузить PDF. Проверьте подключение к интернету.",
            olympiadPdfPagesCount = { count -> "$count стр." },
            olympiadPdfPageLabel = { page, total -> "Стр. $page / $total" },
            loadOlderNewsBtn = "Показать более ранние",
            loadingOlderNews = "Загружаем более ранние посты...",
            loginIdentifierLabel = "Логин, телефон или почта",
            forgotPasswordBtn = "Забыли пароль?",
            recoveryTitle = "Восстановление пароля",
            recoveryStep1Hint = "Введите зарегистрированную почту, номер телефона или логин — внутри приложения будет создан одноразовый код.",
            recoveryIdentifierInputLabel = "Почта (Email), телефон или логин",
            recoveryChooseChannelLabel = "Способ получения кода:",
            recoveryChannelPhone = "Код на телефон",
            recoveryChannelEmail = "Код на почту",
            recoverySendCodeBtn = "Получить одноразовый код",
            recoveryCodeLabel = "Одноразовый код (6 цифр)",
            recoveryInAppCodeBanner = { code -> "Одноразовый код в приложении: $code (действует 5 мин)" },
            recoveryVerifyCodeBtn = "Подтвердить код",
            recoveryNewPasswordLabel = "Новый пароль (от 4 символов)",
            recoveryConfirmPasswordLabel = "Повторите пароль",
            recoveryResetSubmitBtn = "Обновить пароль и войти",
            recoveryAccountNotFoundError = "Аккаунт с указанным телефоном, почтой или логином не найден.",
            recoveryInvalidCodeError = "Неверный или просроченный одноразовый код.",
            recoveryPasswordMismatchError = "Пароль должен содержать от 4 символов и совпадать в обоих полях.",
            recoverySuccessMsg = "Пароль успешно обновлён!",
            recoveryChannelMissingError = "Выбранный контакт (телефон или почта) не указан в аккаунте.",
            recoveryResendCodeBtn = "Новый код",
            lockedRegistrationTitle = "Требуется регистрация",
            lockedRegistrationMsg = "Тесты ЕНТ и материалы олимпиады открываются только после входа в аккаунт.",
            lockedGoToAuthBtn = "Регистрация / Вход",
            entTestsTabLabel = "Тесты",
            entHistoryTabLabel = { n -> "История ($n)" },
            entAnswerSheetTitle = "Лист ответов",
            entAnswerSheetProgress = { a, t -> "Отмечено: $a / $t" },
            entSaveAttemptBtn = "Завершить и сохранить",
            entAttemptSavedBadge = "Сохранено в истории ✓",
            entTimerLabel = { t -> "Время: $t" },
            entHistoryEmptyTitle = "История тестов пока пуста",
            entHistoryEmptyTip = "После прохождения любого варианта ЕНТ здесь сохранятся баллы, дата и время, затраченное время и ошибочные вопросы.",
            entHistorySummaryTitle = { count, avg -> "Пройдено тестов: $count • Средний: $avg%" },
            entHistoryTimeSpent = { dur -> "Затрачено времени: $dur" },
            entHistoryWrongCount = { w -> "Ошибок: $w" },
            entHistoryAllCorrect = "Все ответы верны! ✓",
            entHistoryYourAnswer = { ans -> "Ваш ответ: $ans" },
            entHistoryCorrectAnswer = { ans -> "Правильный ответ: $ans" },
            entHistoryNotAnswered = "Не отмечено",
            entHistoryClearBtn = "Очистить историю",
            profileTitle = "Мой профиль",
            profileTabInfo = "Профиль",
            profileTabResults = { n -> "Результаты ($n)" },
            profileDataSectionTitle = "Личные данные",
            profileAuthMethodLabel = "Способ входа",
            profileAuthMethodLocal = "Обычный логин",
            profileAuthMethodGoogle = "Google аккаунт",
            profileAuthMethodAdmin = "Администратор",
            profileChangePasswordTitle = "Смена пароля",
            profileCurrentPasswordLabel = "Текущий пароль",
            profileNewPasswordLabel = "Новый пароль (от 4 символов)",
            profileConfirmPasswordLabel = "Повторите новый пароль",
            profileChangePasswordBtn = "Обновить пароль",
            profileWrongCurrentPasswordError = "Текущий пароль введён неверно.",
            profilePasswordChangedSuccess = "Пароль успешно изменён!",
            profileGooglePasswordNote = "Пароль Google-аккаунта управляется через настройки аккаунта Google.",
            profileAdminPasswordNote = "Пароль администратора не изменяется в приложении.",
            profileNotSpecified = "Не указано",
            usersDbTitle = "База зарегистрированных пользователей",
            usersDbSubtitle = "Пароли хранятся в зашифрованном виде и не экспортируются — сохраняются только данные профиля и время обновления.",
            usersDbOpenBtn = "Открыть базу и экспорт в таблицу",
            usersDbSearchHint = "Поиск по ФИО, логину, телефону или почте...",
            usersDbExportDriveBtn = "Сохранить в Google Drive / файл (.csv)",
            usersDbShareSheetBtn = "Отправить в Google Sheets",
            usersDbExportSuccessMsg = "Таблица (.csv) успешно сохранена!",
            usersDbExportErrorMsg = "Не удалось сохранить таблицу.",
            usersDbRegisteredAtLabel = "Регистрация",
            usersDbPasswordChangedAtLabel = "Пароль обновлён",
            usersDbTotalCount = { n -> "В базе: $n чел." },
            usersDbCloudMethod = "Google облако",
            usersDbLocalMethod = "В приложении",
            emailOptionalLabel = "Почта (Email, необязательно)",
            regNameError = "Введите ФИО (минимум 2 символа)",
            regPhoneError = "Введите полный номер (+7 XXX XXX XX XX)",
            regLoginError = "Логин должен быть от 3 символов",
            regPasswordError = "Пароль должен быть от 4 символов",
            regEmailError = "Почта обязательна — укажите корректный email (напр.: name@mail.ru)",
            duplicatePhoneError = "Этот номер телефона уже зарегистрирован. Повторная регистрация запрещена — войдите через «Вход».",
            duplicateEmailError = "Эта электронная почта уже зарегистрирована. Повторная регистрация запрещена — войдите через «Вход».",
            duplicateLoginError = "Этот логин / аккаунт уже зарегистрирован. Выберите другой логин или войдите.",
            birthDateLabel = "Дата рождения (выберите день, месяц, год)",
            birthDayLabel = "День",
            birthMonthLabel = "Месяц",
            birthYearLabel = "Год",
            regBirthDateError = "Выберите день, месяц и год рождения",
            genderLabel = "Пол",
            regGenderError = "Выберите пол",
            studentClassLabel = "Класс обучения (выберите)",
            gradeNumberLabel = "Класс",
            classLetterLabel = "Буква",
            regClassError = "Выберите ваш класс обучения",
            teacherSubjectLabel = "Преподаваемый предмет (выберите)",
            selectSubjectHint = "Выбрать предмет...",
            regSubjectError = "Выберите преподаваемый предмет",
            usersDbDeleteAllBtn = "Удалить все логины (оставить админа)",
            usersDbDeleteConfirmTitle = "Удалить все зарегистрированные логины?",
            usersDbDeleteConfirmMsg = "Все ранее зарегистрированные аккаунты пользователей будут удалены. Останется только вход администратора.",
            usersDbDeleteConfirmAction = "Удалить все",
            usersDbDeletedAllMsg = "Все пользовательские логины удалены — остался только администратор.",
            iinLabel = "ИИН (12 цифр)",
            regIinError = "ИИН должен содержать 12 цифр",
            teacherExperienceLabel = "Педагогический стаж",
            teacherExperiencePlaceholder = "Напр.: 10 лет",
            teacherFullNameLabel = "Полное ФИО",
            teacherIinLabel = "ИИН",
            fillOrEditTeacherProfileBtn = "Заполнить / редактировать профиль",
            openMyTeacherProfileBtn = "Мой профиль учителя",
            iinMergedBadge = "Аккаунты объединены по ИИН",
            iinMergedSuccessMsg = "Аккаунты с совпадающим ИИН успешно объединены!",
            profileTeacherDetailsTitle = "Профиль учителя и стаж",
            entTrackStandardLabel = "Стандартный ЕНТ (120 вопр.)",
            entTrackCreativeLabel = "Творческий (30 вопр.)",
            entCoreSubjectsTitle = "Обязательные предметы (выбраны автоматически)",
            entProfilePairSelectTitle = "Выберите пару профильных предметов (40 + 40 вопр.)",
            entCreativeSubjectsNote = "По творческому направлению сдаются только Грамотность чтения (10) и История Казахстана (20).",
            entCoreStandardSummary = "Грамотность чтения (10) • Матем. грамотность (10) • История Казахстана (20)",
            entMultiChoiceBadge = "2 балла • Один или несколько правильных ответов",
            entScorePointsLabel = { earned, max -> "Баллы: $earned / $max" },
            entFinishAndCheckBtn = "Проверить и завершить",
            entFinishIncompleteTitle = "Завершить тест?",
            entFinishIncompleteMsg = { a, t -> "Отмечено $a из $t вопросов. Проверить тест с текущими ответами?" },
            entContinueTestBtn = "Продолжить",
            entAnsweredCheckPendingNote = "Правильные ответы откроются после нажатия «Проверить и завершить» в нижнем листе ответов",
            entBottomSheetShowLabel = "Лист ответов",
            entAllSubjectsChip = "Все",
          ),
        planner =
          AppPlannerStrings(
            widgetAuthRequiredTitle = "Виджет доступен после входа",
            widgetAuthRequiredMsg = "Чтобы добавить расписание уроков в виде виджета, сначала войдите в аккаунт или зарегистрируйтесь.",
            profileTabTempSchedule = "Замена",
            profileTabKmzh = "КТП",
            tempScheduleTitle = "Временное расписание замены",
            tempScheduleIsolationNote = "Уроки замены и перестановки сохраняются только в вашем личном расписании и не затрагивают общее расписание школы.",
            addTempLessonBtn = "+ Добавить урок замены",
            editTempLessonTitle = "Урок замены (временно)",
            tempStartDateLabel = "Дата начала",
            tempEndDateLabel = "Дата окончания",
            tempActiveBadge = "Активно сейчас",
            tempInactiveBadge = "Вне периода",
            tempBadgeShort = "Временно",
            tempConflictBannerTitle = "Обнаружены накладки уроков!",
            tempConflictBannerMsg = { n -> "Найдено пересечений по времени: $n. Нажмите «Перенести», чтобы временно переставить урок в своём расписании." },
            tempMoveSwapBtn = "Перенести",
            tempResetMovesBtn = "Сбросить переносы",
            tempMovedBadge = "Временно перенесён",
            tempChooseSlotTitle = "Временный перенос урока",
            tempSwapWithLabel = { other -> "Поменять местами: $other" },
            tempEmptySlotLabel = "Свободное окно — перенести",
            tempNoTeacherLinkedHint = "Даже если аккаунт не привязан к карточке учителя, вы можете добавлять уроки замены здесь.",
            tempQuickWeekBtn = "1 нед.",
            tempQuickTwoWeeksBtn = "2 нед.",
            tempQuickMonthBtn = "1 мес.",
            tempListSectionTitle = "Добавленные уроки замены",
            tempDateRangeSummary = { s, e -> "Период: $s — $e" },
            kmzhTitle = "Календарно-тематический план (КТП / КТЖ)",
            kmzhSubtitle = "Загрузите PDF календарно-тематического плана — ИИ перенесёт всю таблицу вместе с датами.",
            addKmzhBtn = "+ Добавить КТП",
            editKmzhTitle = "Календарно-тематический план (КТП)",
            kmzhDateLabel = "Дата проведения",
            kmzhTodayChip = "Сегодня",
            kmzhTomorrowChip = "Завтра",
            kmzhAllFilterChip = "Все",
            kmzhTodayFilterChip = "КТП на сегодня",
            kmzhTopicLabel = "Тема урока",
            kmzhObjectiveLabel = "Цели обучения / заметка (необязательно)",
            kmzhAttachPdfBtn = "Прикрепить PDF",
            kmzhReplacePdfBtn = "Заменить PDF",
            kmzhRemovePdfBtn = "Удалить PDF",
            kmzhOpenPdfBtn = "Открыть PDF",
            kmzhPdfAttachedBadge = "PDF прикреплён",
            kmzhPinWidgetCardTitle = "Ежедневный виджет КТП",
            kmzhPinWidgetCardSubtitle = "Добавьте на главный экран виджет, ежедневно показывающий ваш календарно-тематический план.",
            kmzhPinWidgetBtn = "Добавить виджет КТП на экран",
            kmzhEmptyMsg = "КТП пока не добавлены. Загрузите PDF-файл — ИИ автоматически скопирует всю таблицу с датами.",
            kmzhPdfReadError = "Не удалось прочитать PDF-файл. Выберите другой документ.",
            kmzhTodayWidgetHeader = "КТП на сегодня",
            tempSelectTeacherLabel = "Выберите учителя-предметника",
            tempSelectClassLabel = "Выберите класс этого учителя",
            tempSearchTeacherHint = "Поиск учителя по имени...",
            tempTeacherLessonsPreview = { count -> "В выбранном классе будет добавлено уроков в неделю: $count" },
            tempAutoExpireNote = "После окончания выбранного периода эти уроки автоматически удалятся из вашего личного расписания.",
            tempNoClassesForTeacherMsg = "У этого учителя не найдено закреплённых классов.",
            tempImportLessonsBtn = "Добавить уроки",
            kmzhUploadPdfAiBtn = "Загрузить КТП PDF (ИИ-копия таблицы)",
            kmzhAiScanningMsg = "ИИ сканирует всю таблицу КТП из PDF вместе с датами...",
            kmzhAiSuccessMsg = { count -> "ИИ скопировал из таблицы КТП уроков: $count." },
            kmzhAiEmptyError = "Не удалось извлечь таблицу КТП из PDF. Попробуйте другой файл КТП.",
            kmzhChapterLabel = "Раздел",
            kmzhTableDateHeader = "Дата",
            kmzhTableTopicHeader = "Тема урока",
            kmzhTableObjectiveHeader = "Цель урока",
            kmzhPdfGroupTitle = { name -> "PDF: $name" },
            kmzhTodayAllClassesHeader = { count -> "Темы на сегодня ($count кл.)" },
            kmzhClassUnspecified = "Класс не указан",
            kmzhLessonsCountBadge = { count -> "$count ур." },
            kmzhNoLessonToday = "На сегодня урока нет",
            kmzhNextTopicLabel = { date, topic -> "След. ($date): $topic" },
            kmzhTodayBadge = "Сегодня",
            kmzhRemoveClassBtn = "Удалить",
            kmzhRemoveClassConfirmTitle = "Удалить раздел КТП",
            kmzhRemoveClassConfirmMsg = { title, count -> "Удалить все $count уроков раздела «$title»?" },
            kmzhClassCountChip = { count -> "$count кл." },
            kmzhAiScanningProgressMsg = { cur, tot, rows ->
              when {
                tot > 0 && cur > 0 ->
                  "ИИ сканирует стр. $cur / $tot (найдено уроков: $rows)..."
                tot > 0 -> "ИИ сканирует таблицу КТП ($tot стр.)..."
                else -> "ИИ сканирует всю таблицу КТП из PDF вместе с датами..."
              }
            },
            kmzhClassesGridTitle = "Классы и предметы",
            widgetPrevBtn = "Назад",
            widgetNextBtn = "Вперёд",
            profileTabPersonalSchedule = "Расписание",
            personalScheduleTitle = "Моё расписание уроков",
            personalSchedulePickTeacherTitle = "Выбор из списка учителей",
            personalSchedulePickTeacherSubtitle = "Выберите своё имя из списка учителей — ваше расписание и уроки замены будут отображаться здесь и в виджете.",
            personalScheduleChooseTeacherBtn = "Выбрать своё имя",
            personalScheduleChangeTeacherBtn = "Сменить",
            personalScheduleDialogTitle = "Выберите себя из списка учителей",
            personalScheduleTempMergedBadge = { n -> "Добавлены уроки замены: $n" },
            personalScheduleAddTempShortcut = "Добавить / изменить замену",
            personalScheduleLockScreenCardTitle = "Экран блокировки и виджет",
            personalScheduleLockScreenCardSubtitle = "Отображает уроки выбранного дня, темы КТП и текущее время урока на экране блокировки и главном экране.",
            personalSchedulePinDailyWidgetBtn = "Добавить виджет расписания и КТП",
            dailyWidgetTitle = "Расписание • КТП",
            dailyWidgetSelectTeacherHint = "Выберите своё имя из списка учителей в разделе Профиль → «Расписание».",
            dailyWidgetTodayChip = "Сегодня",
            dailyWidgetPastDayStatus = "Прошедший день • Уроки завершены",
            dailyWidgetFutureDayStatus = { n -> "Предстоящий день • $n ур." },
            dailyWidgetLessonRunning = { m -> "Идёт сейчас • осталось $m мин" },
            dailyWidgetLessonFinished = "Прошёл ✓",
            dailyWidgetLessonUpcoming = { m -> "через $m мин" },
            dailyWidgetLessonUpcomingBadge = "Далее",
            dailyWidgetNoTopicLabel = "Тема КТП на этот день не указана",
            dailyWidgetTopicPrefix = { t -> "Тема: $t" },
            dailyWidgetPrevDayBtn = "Предыдущий",
            dailyWidgetNextDayBtn = "Следующий",
            kmzhEditGroupBtn = "Изменить",
            kmzhEditGroupDialogTitle = "Название и класс КТП",
            kmzhCustomTitleLabel = "Название КТП",
            kmzhCustomTitleHint = "Напр: 7 «А» Алгебра (2 четверть)",
            kmzhLinkClassLabel = "Привязанный класс",
            kmzhNoClassLinkedOption = "Класс не выбран",
            kmzhCustomClassPlaceholder = "или введите класс (напр: 7 «А»)",
            kmzhSubjectMatchLabel = "Предмет (для связи с расписанием)",
            kmzhLinkedClassBadge = { cls -> "Класс: $cls" },
            kmzhUnmatchedWidgetSection = "Темы КТП на этот день",
          ),
        library =
          AppLibraryStrings(
            libraryTitle = "Школьная библиотека",
        librarySubtitle = "Google Books • Книги на казахском, английском, русском и Топ 100",
        libraryLangKk = "Казахский",
        libraryLangEn = "Английский",
        libraryLangRu = "Русский",
        libraryLangAll = "Все языки",
        libraryGenreTop100 = "Топ 100",
        libraryGenreFiction = "Художественная",
        libraryGenreScience = "Наука",
        libraryGenreHistory = "История",
        libraryGenreComputers = "IT и Код",
        libraryGenrePsychology = "Психология",
        libraryGenreJuvenile = "Детские книги",
        libraryGenreBiography = "Биографии",
        libraryGenreBusiness = "Бизнес",
        librarySearchBooksTitle = "Поиск книг",
        librarySearchBooksHint = "Введите название книги или автора...",
        librarySearchBooksAction = "Найти",
        librarySearchFabDesc = "Поиск книг",
        libraryLoadingBooks = "Загружаем книги из Google Books...",
        libraryLoadMoreBooksBtn = "Загрузить ещё книги",
        libraryEmptyBooks = "Книги по запросу не найдены",
        libraryRetryBtn = "Повторить",
        libraryPagesBadge = { pages -> "$pages стр." },
        libraryOpenBookBtn = "Открыть книгу / Читать",
        libraryAuthorsUnknown = "Автор не указан",
        libraryNoDescription = "Описание для этой книги пока отсутствует.",
        libraryBooksCountBadge = { count -> "$count книг" },
        librarySearchPromptTip = "Ищите только книги по названию, автору или тематике.",
        libraryGenreOffline = "Офлайн-книги",
        libraryOfflineEmptyMsg = "Пока нет сохранённых книг для чтения офлайн. Нажмите «Сохранить офлайн» в любой книге.",
        libraryOfflineSaveBtn = "Сохранить офлайн",
        libraryOfflineSavedBadge = "Доступно офлайн",
        libraryOfflineRemoveBtn = "Удалить офлайн",
        libraryOfflineSavingMsg = "Сохраняем книгу для офлайн-чтения...",
        libraryReaderReadBtn = "Читать",
        libraryReaderTextMode = "Текст",
        libraryReaderWebMode = "Веб-читалка",
        libraryReaderPageCounter = { cur, tot -> "Стр. $cur / $tot" },
        libraryReaderPrevPage = "Назад",
        libraryReaderNextPage = "Далее",
        libraryReaderLoadingText = "Подготавливаем текст книги...",
        libraryReaderPaperLight = "Светлая",
        libraryReaderPaperSepia = "Сепия",
        libraryReaderPaperDark = "Ночная",
        libraryGenreFavorites = "Избранное",
        libraryFavoritesEmptyMsg = "В избранном пока нет книг. Нажмите на сердце в карточке или читалке, чтобы добавить книгу.",
        libraryAddFavoriteBtn = "В избранное",
        libraryRemoveFavoriteBtn = "Убрать из избранного",
        libraryBookmarkBtn = "Закладка",
        libraryBookmarkedBadge = { p -> "Закладка: стр. $p" },
        libraryResumeFromBookmarkBtn = { p -> "Продолжить со стр. $p" },
        libraryFinishBookBtn = "Прочитал(а) ✓",
        libraryFinishedBadge = "Прочитано ✓",
        libraryAuthRequiredMsg = "Зарегистрируйтесь или войдите в аккаунт, чтобы сохранять избранные книги, закладки и прочитанные книги в профиле.",
        profileTabLibrary = "Книги",
        profileFinishedBooksTitle = "Прочитанные книги",
        profileBookmarksTitle = "Закладки (где остановились)",
        profileFavoritesEmptyMsg = "Список избранных книг пуст.",
        profileFinishedEmptyMsg = "Прочитанных книг пока нет. Нажмите «Прочитал(а)» в конце книги.",
        profileBookmarksEmptyMsg = "Закладок пока нет. Нажмите «Закладка» во время онлайн или офлайн чтения.",
        libraryBookmarkSavedToast = { p -> "Закладка сохранена на стр. $p ✓" },
        libraryBookFinishedToast = "Книга добавлена в список прочитанных ✓",
          ),
      )
  }
