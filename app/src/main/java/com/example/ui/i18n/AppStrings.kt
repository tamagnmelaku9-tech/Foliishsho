package com.example.ui.i18n

import androidx.compose.runtime.Immutable
import com.example.data.model.AppLanguage
import com.example.data.model.FuelType
import com.example.data.model.QueueStatus
import com.example.data.model.VehicleType

@Immutable
data class AppStrings(
  val appTitle: String,
  val coordinatorTagline: String,
  val languageSwitchLabel: String,
  // Login
  val loginTitle: String,
  val loginSubtitle: String,
  val stationIdLabel: String,
  val stationIdPlaceholder: String,
  val accessPinLabel: String,
  val accessPinHint: String,
  val signInButton: String,
  val quickLiveSectionTitle: String,
  val quickLiveSectionSubtitle: String,
  val quickLiveButton: String,
  val presetHint: String,
  val errorEmptyStation: String,
  val errorPinFormat: String,
  val errorInvalidCredentials: String,
  val syncBadgeLocalReady: String,
  val syncConnectedBadge: String,
  val syncConnectingBadge: String,
  val syncMissingKeyBadge: String,
  val syncErrorBadge: String,
  // Header & Station Controls
  val liveSyncBadge: String,
  val voiceOnLabel: String,
  val voiceOffLabel: String,
  val logoutLabel: String,
  val refreshQueuesLabel: String,
  val retryButton: String,
  val stationOpenLabel: String,
  val stationOutOfStockLabel: String,
  val benzeneAvailableLabel: String,
  val dieselAvailableLabel: String,
  val outOfStockBanner: String,
  // Summary Cards
  val summaryWaiting: String,
  val summaryCalled: String,
  val summaryFueling: String,
  val summaryCompleted: String,
  // Queue Controls
  val addWalkInButton: String,
  val searchPlaceholder: String,
  val filterAllStatus: String,
  val filterAllFuels: String,
  val filterAllStations: String,
  val filterThisStationOnly: String,
  val queueListTitle: String,
  val emptyQueueTitle: String,
  val emptyQueueSubtitle: String,
  // Item Labels & Actions
  val waitingMinutesFormat: String,
  val justArrived: String,
  val callNextButton: String,
  val startFuelingButton: String,
  val recallButton: String,
  val completeButton: String,
  val cancelButton: String,
  val calledHighlightBadge: String,
  // Cancel Dialog
  val cancelDialogTitle: String,
  val cancelDialogMessage: String,
  val cancelDialogConfirm: String,
  val cancelDialogDismiss: String,
  // Add Walk-in Sheet
  val addSheetTitle: String,
  val addSheetSubtitle: String,
  val nextQueuePreviewLabel: String,
  val plateNumberLabel: String,
  val plateNumberPlaceholder: String,
  val plateRequiredError: String,
  val vehicleTypeLabel: String,
  val fuelTypeLabel: String,
  val phoneOptionalLabel: String,
  val phonePlaceholder: String,
  val submitVehicleButton: String,
  val submittingButton: String,
  val cancelSheetButton: String,
  // Announcements
  val calledToastFormat: String,
  val addedToastFormat: String,
) {
  fun statusLabel(status: QueueStatus): String =
    when (this) {
      AmharicStrings ->
        when (status) {
          QueueStatus.WAITING -> "በመጠባበቅ ላይ"
          QueueStatus.CALLED -> "የተጠሩ"
          QueueStatus.FUELING -> "ነዳጅ እየቀዱ"
          QueueStatus.COMPLETED -> "የተጠናቀቁ"
          QueueStatus.CANCELLED -> "የተሰረዙ"
        }
      else ->
        when (status) {
          QueueStatus.WAITING -> "Waiting"
          QueueStatus.CALLED -> "Called"
          QueueStatus.FUELING -> "Fueling"
          QueueStatus.COMPLETED -> "Completed"
          QueueStatus.CANCELLED -> "Cancelled"
        }
    }

  fun vehicleLabel(type: VehicleType): String =
    when (this) {
      AmharicStrings ->
        when (type) {
          VehicleType.BAJAJ -> "ባጃጅ"
          VehicleType.AUTOMOBILE -> "አውቶሞቢል"
          VehicleType.MINIBUS -> "ሚኒባስ"
          VehicleType.TRUCK -> "የጭነት መኪና"
          VehicleType.MOTORBIKE -> "ሞተር ሳይክል"
        }
      else -> type.wireValue
    }

  fun fuelLabel(fuel: FuelType): String =
    when (this) {
      AmharicStrings ->
        when (fuel) {
          FuelType.BENZENE -> "ቤንዚን"
          FuelType.DIESEL -> "ናፍታ"
        }
      else -> fuel.wireValue
    }
}

val EnglishStrings =
  AppStrings(
    appTitle = "Foliisho Coordinator",
    coordinatorTagline = "Live Supabase Queue Dispatch",
    languageSwitchLabel = "አማርኛ",
    loginTitle = "Station Coordinator Login",
    loginSubtitle = "Enter your assigned Station ID and 4 or 6-digit Access PIN to manage live Supabase queues.",
    stationIdLabel = "Station ID",
    stationIdPlaceholder = "e.g. STN-BOLE-04",
    accessPinLabel = "Access PIN (4 or 6 digits)",
    accessPinHint = "Enter 4 or 6 digit numeric PIN",
    signInButton = "Sign In to Live Station",
    quickLiveSectionTitle = "Quick Live Connect",
    quickLiveSectionSubtitle = "Connect directly to live public.queues on Supabase for station STN-BOLE-04.",
    quickLiveButton = "Open Live Station (STN-BOLE-04)",
    presetHint = "Default station: STN-BOLE-04  •  PIN: 1234",
    errorEmptyStation = "Please enter a Station ID.",
    errorPinFormat = "Access PIN must be 4 or 6 digits.",
    errorInvalidCredentials = "Invalid Access PIN for this Station ID.",
    syncBadgeLocalReady = "Supabase Live Primary Database • public.queues",
    syncConnectedBadge = "SUPABASE LIVE",
    syncConnectingBadge = "CONNECTING...",
    syncMissingKeyBadge = "SET ANON KEY",
    syncErrorBadge = "SYNC ERROR",
    liveSyncBadge = "QUEUE LIVE",
    voiceOnLabel = "Voice On",
    voiceOffLabel = "Muted",
    logoutLabel = "Sign Out",
    refreshQueuesLabel = "Refresh public.queues",
    retryButton = "Retry",
    stationOpenLabel = "Fuel Available",
    stationOutOfStockLabel = "Out of Stock",
    benzeneAvailableLabel = "Benzene",
    dieselAvailableLabel = "Diesel",
    outOfStockBanner = "STATION OUT OF STOCK — Pause new queue calls until tanker refill",
    summaryWaiting = "Waiting",
    summaryCalled = "Called",
    summaryFueling = "Fueling Now",
    summaryCompleted = "Completed",
    addWalkInButton = "Add Walk-in Vehicle",
    searchPlaceholder = "Search plate or #number...",
    filterAllStatus = "All Active",
    filterAllFuels = "All Fuels",
    filterAllStations = "All public.queues",
    filterThisStationOnly = "This Station Only",
    queueListTitle = "Live Queue Dispatch",
    emptyQueueTitle = "No vehicles in Supabase public.queues",
    emptyQueueSubtitle = "Add a walk-in vehicle to insert into Supabase or clear your filters.",
    waitingMinutesFormat = "%dm wait",
    justArrived = "Just arrived",
    callNextButton = "Call Next",
    startFuelingButton = "Start Fueling",
    recallButton = "Recall",
    completeButton = "Complete",
    cancelButton = "Cancel",
    calledHighlightBadge = "PROCEED TO PUMP",
    cancelDialogTitle = "Cancel Vehicle Queue?",
    cancelDialogMessage = "Mark plate %s (#%d) as cancelled in Supabase?",
    cancelDialogConfirm = "Yes, Cancel",
    cancelDialogDismiss = "Keep in Queue",
    addSheetTitle = "Add Walk-in Vehicle",
    addSheetSubtitle = "Inserts directly into Supabase public.queues.",
    nextQueuePreviewLabel = "Next Ticket",
    plateNumberLabel = "Plate Number",
    plateNumberPlaceholder = "AA-2-B12345",
    plateRequiredError = "Enter the vehicle plate number.",
    vehicleTypeLabel = "Vehicle Type",
    fuelTypeLabel = "Fuel Type",
    phoneOptionalLabel = "Driver Phone (Optional)",
    phonePlaceholder = "09XXXXXXXX",
    submitVehicleButton = "Insert to Supabase",
    submittingButton = "Inserting...",
    cancelSheetButton = "Close",
    calledToastFormat = "Called #%d • %s",
    addedToastFormat = "Inserted #%d • %s to Supabase",
  )

val AmharicStrings =
  AppStrings(
    appTitle = "ፎሊሾ አስተባባሪ",
    coordinatorTagline = "የነዳጅ ሰልፍ ቀጥታ መቆጣጠሪያ",
    languageSwitchLabel = "English",
    loginTitle = "የማደያ አስተባባሪ መግቢያ",
    loginSubtitle = "የቀጥታ Supabase ሰልፍን ለማስተዳደር የማደያ መለያ እና ባለ 4 ወይም 6 አሃዝ ሚስጥር ቁጥር ያስገቡ።",
    stationIdLabel = "የማደያ መለያ (Station ID)",
    stationIdPlaceholder = "ለምሳሌ STN-BOLE-04",
    accessPinLabel = "ሚስጥር ቁጥር (4 ወይም 6 አሃዝ)",
    accessPinHint = "ባለ 4 ወይም 6 አሃዝ ቁጥር ያስገቡ",
    signInButton = "ወደ ቀጥታ ማደያ ግባ",
    quickLiveSectionTitle = "ፈጣን ቀጥታ ግንኙነት",
    quickLiveSectionSubtitle = "በቀጥታ ከSupabase public.queues ጋር በSTN-BOLE-04 ይገናኙ።",
    quickLiveButton = "ቀጥታ ማደያ ክፈት (STN-BOLE-04)",
    presetHint = "ነባሪ ማደያ: STN-BOLE-04  •  PIN: 1234",
    errorEmptyStation = "እባክዎ የማደያ መለያ ያስገቡ።",
    errorPinFormat = "ሚስጥር ቁጥር ባለ 4 ወይም 6 አሃዝ መሆን አለበት።",
    errorInvalidCredentials = "የገባው ሚስጥር ቁጥር ለዚህ ማደያ ትክክል አይደለም።",
    syncBadgeLocalReady = "Supabase ዋና ዳታቤዝ • public.queues",
    syncConnectedBadge = "ቀጥታ ሱፓቤዝ",
    syncConnectingBadge = "በመገናኘት ላይ...",
    syncMissingKeyBadge = "ቁልፍ ይጨምሩ",
    syncErrorBadge = "የግንኙነት ስህተት",
    liveSyncBadge = "ቀጥታ ሰልፍ",
    voiceOnLabel = "ድምፅ በርቷል",
    voiceOffLabel = "ድምፅ ጠፍቷል",
    logoutLabel = "ውጣ",
    refreshQueuesLabel = "ሰልፉን አድስ",
    retryButton = "እንደገና ሞክር",
    stationOpenLabel = "ነዳጅ አለ",
    stationOutOfStockLabel = "ነዳጅ አልቋል",
    benzeneAvailableLabel = "ቤንዚን",
    dieselAvailableLabel = "ናፍታ",
    outOfStockBanner = "ነዳጅ አልቋል — ቦቴ እስኪገባ አዲስ ጥሪን ያቁሙ",
    summaryWaiting = "በመጠባበቅ ላይ",
    summaryCalled = "የተጠሩ",
    summaryFueling = "ነዳጅ እየቀዱ",
    summaryCompleted = "የተጠናቀቁ",
    addWalkInButton = "ተሽከርካሪ ጨምር",
    searchPlaceholder = "ታርጋ ወይም ተራ ቁጥር ፈልግ...",
    filterAllStatus = "ሁሉም ንቁ",
    filterAllFuels = "ሁሉም ነዳጅ",
    filterAllStations = "ሁሉም public.queues",
    filterThisStationOnly = "ይህ ማደያ ብቻ",
    queueListTitle = "የቀጥታ ተሽከርካሪ ሰልፍ",
    emptyQueueTitle = "በSupabase public.queues ውስጥ ተሽከርካሪ የለም",
    emptyQueueSubtitle = "አዲስ ተሽከርካሪ ወደ Supabase ያስገቡ ወይም ማጣሪያውን ያጥፉ።",
    waitingMinutesFormat = "%d ደቂቃ",
    justArrived = "አሁን የገባ",
    callNextButton = "ጥራ",
    startFuelingButton = "ጀምሯል",
    recallButton = "ድጋሚ ጥራ",
    completeButton = "ጨርሷል",
    cancelButton = "ሰርዝ",
    calledHighlightBadge = "ወደ ፓምፕ ይቅረቡ",
    cancelDialogTitle = "ተሽከርካሪውን ከሰልፍ ይሰርዙ?",
    cancelDialogMessage = "ታርጋ %s (#%d) በSupabase ላይ እንደተሰረዘ ይመዝገብ?",
    cancelDialogConfirm = "አዎ፣ ሰርዝ",
    cancelDialogDismiss = "በሰልፍ ይቆይ",
    addSheetTitle = "አዲስ ተሽከርካሪ መዝግብ",
    addSheetSubtitle = "በቀጥታ ወደ Supabase public.queues ያስገባል።",
    nextQueuePreviewLabel = "ቀጣይ ተራ ቁጥር",
    plateNumberLabel = "የታርጋ ቁጥር",
    plateNumberPlaceholder = "AA-2-B12345",
    plateRequiredError = "እባክዎ የታርጋ ቁጥር ያስገቡ።",
    vehicleTypeLabel = "የተሽከርካሪ ዓይነት",
    fuelTypeLabel = "የነዳጅ ዓይነት",
    phoneOptionalLabel = "የሾፌር ስልክ (አማራጭ)",
    phonePlaceholder = "09XXXXXXXX",
    submitVehicleButton = "ወደ Supabase አስገባ",
    submittingButton = "በመላክ ላይ...",
    cancelSheetButton = "ዝጋ",
    calledToastFormat = "ተራ #%d • %s ተጠርቷል",
    addedToastFormat = "ተራ #%d • %s ወደ Supabase ገብቷል",
  )

fun stringsFor(language: AppLanguage): AppStrings =
  when (language) {
    AppLanguage.AMHARIC -> AmharicStrings
    AppLanguage.ENGLISH -> EnglishStrings
  }
