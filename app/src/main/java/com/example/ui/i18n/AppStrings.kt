package com.example.ui.i18n

import androidx.compose.runtime.Immutable
import com.example.data.model.AppLanguage
import com.example.data.model.FuelType
import com.example.data.model.QueueStatus
import com.example.data.model.VehicleType

@Immutable
data class AppStrings(
  val appTitle: String,
  val driverTagline: String,
  val languageSwitchLabel: String,
  val soundOnLabel: String,
  val soundOffLabel: String,
  // Station Selection Screen
  val stationsScreenTitle: String,
  val stationsScreenSubtitle: String,
  val activeTicketBannerTitle: String,
  val viewTicketButton: String,
  val searchStationsPlaceholder: String,
  val filterAllFuels: String,
  val fuelAvailableTag: String,
  val fuelOutTag: String,
  val inQueueFormat: String,
  val estWaitFormat: String,
  val selectStationButton: String,
  val stationClosedButton: String,
  val noStationsTitle: String,
  val noStationsSubtitle: String,
  // Join Queue Screen
  val joinScreenTitle: String,
  val backToStationsLabel: String,
  val plateNumberLabel: String,
  val plateNumberPlaceholder: String,
  val plateRequiredError: String,
  val vehicleTypeLabel: String,
  val fuelTypeLabel: String,
  val phoneOptionalLabel: String,
  val phonePlaceholder: String,
  val joinQueueButton: String,
  val selectedFuelOutWarning: String,
  // Live Queue Status Screen
  val liveTicketHeader: String,
  val yourQueueNumberLabel: String,
  val carsAheadTitle: String,
  val carsAheadFormat: String,
  val nextInLineLabel: String,
  val estWaitTitle: String,
  val justUnderMin: String,
  val calledAlertTitle: String,
  val calledAlertBody: String,
  val fuelingProgressTitle: String,
  val fuelingProgressBody: String,
  val completedTitle: String,
  val completedBody: String,
  val cancelledTitle: String,
  val cancelledBody: String,
  val leaveQueueButton: String,
  val joinAnotherButton: String,
  // Leave Queue Dialog
  val leaveDialogTitle: String,
  val leaveDialogMessage: String,
  val leaveDialogConfirm: String,
  val leaveDialogDismiss: String,
  // Demo / Test Controls Drawer
  val demoControlsToggle: String,
  val demoControlsSubtitle: String,
  val simAdvanceAhead: String,
  val simCallMyTurn: String,
  val simStartFueling: String,
  val simComplete: String,
  val simCancel: String,
  val syncLivePill: String,
  val syncSimPill: String,
) {
  fun statusLabel(status: QueueStatus): String =
    when (this) {
      AmharicStrings ->
        when (status) {
          QueueStatus.WAITING -> "በመጠባበቅ ላይ"
          QueueStatus.CALLED -> "ተራዎ ደርሷል"
          QueueStatus.FUELING -> "ነዳጅ እየቀዱ ነው"
          QueueStatus.COMPLETED -> "ተጠናቋል"
          QueueStatus.CANCELLED -> "ተሰርዟል"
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
    appTitle = "Foliisho Driver",
    driverTagline = "Fuel Queue & Live Turn Alerts",
    languageSwitchLabel = "አማርኛ",
    soundOnLabel = "Sound On",
    soundOffLabel = "Muted",
    stationsScreenTitle = "Nearby Fuel Stations",
    stationsScreenSubtitle = "Check live Benzene & Diesel stock before joining a queue.",
    activeTicketBannerTitle = "Active Ticket #%d • %s",
    viewTicketButton = "View Live Status",
    searchStationsPlaceholder = "Search station or landmark...",
    filterAllFuels = "All Fuels",
    fuelAvailableTag = "Available",
    fuelOutTag = "Out of Stock",
    inQueueFormat = "%d in queue",
    estWaitFormat = "~%d min wait",
    selectStationButton = "Join Queue Here",
    stationClosedButton = "Currently Out of Stock",
    noStationsTitle = "No matching stations",
    noStationsSubtitle = "Try clearing the fuel filter or searching another area.",
    joinScreenTitle = "Join Station Queue",
    backToStationsLabel = "Stations",
    plateNumberLabel = "Plate Number",
    plateNumberPlaceholder = "AA-2-B12345",
    plateRequiredError = "Please enter your vehicle plate number.",
    vehicleTypeLabel = "Vehicle Type",
    fuelTypeLabel = "Select Fuel Type",
    phoneOptionalLabel = "Phone Number (Optional)",
    phonePlaceholder = "09XXXXXXXX",
    joinQueueButton = "Join Queue (ወረፋ ያዝ)",
    selectedFuelOutWarning = "This fuel is currently out of stock at this station.",
    liveTicketHeader = "Live Queue Ticket",
    yourQueueNumberLabel = "YOUR QUEUE NUMBER",
    carsAheadTitle = "Vehicles Ahead (Same Fuel)",
    carsAheadFormat = "%d ahead",
    nextInLineLabel = "You are next!",
    estWaitTitle = "Estimated Wait",
    justUnderMin = "< 2 min",
    calledAlertTitle = "YOUR TURN HAS ARRIVED!",
    calledAlertBody = "Please drive forward to the fuel pump now and show ticket #%d.",
    fuelingProgressTitle = "Fueling in Progress",
    fuelingProgressBody = "Your vehicle is currently at the pump.",
    completedTitle = "Fueling Completed",
    completedBody = "Thank you for using Foliisho. Safe travels!",
    cancelledTitle = "Queue Ticket Cancelled",
    cancelledBody = "You have left this queue. You can join another station anytime.",
    leaveQueueButton = "Leave Queue / Cancel",
    joinAnotherButton = "Join Another / New Queue",
    leaveDialogTitle = "Leave Queue?",
    leaveDialogMessage = "Cancel ticket #%d (%s) and leave the queue?",
    leaveDialogConfirm = "Yes, Leave Queue",
    leaveDialogDismiss = "Stay in Queue",
    demoControlsToggle = "Demo / Test Controls",
    demoControlsSubtitle = "Simulate Foliisho Coordinator status updates in real time.",
    simAdvanceAhead = "Advance Queue Ahead (-1 Car)",
    simCallMyTurn = "Simulate: Call My Turn",
    simStartFueling = "Simulate: Start Fueling",
    simComplete = "Simulate: Complete",
    simCancel = "Simulate: Cancel",
    syncLivePill = "SUPABASE SYNC",
    syncSimPill = "READY (LOCAL + SYNC)",
  )

val AmharicStrings =
  AppStrings(
    appTitle = "ፎሊሾ ሾፌር",
    driverTagline = "የነዳጅ ሰልፍ እና ቀጥታ ማሳወቂያ",
    languageSwitchLabel = "English",
    soundOnLabel = "ድምፅ በርቷል",
    soundOffLabel = "ድምፅ ጠፍቷል",
    stationsScreenTitle = "በአቅራቢያ ያሉ ማደያዎች",
    stationsScreenSubtitle = "ወረፋ ከመያዝዎ በፊት የቤንዚን እና የናፍታ አቅርቦትን ይመልከቱ።",
    activeTicketBannerTitle = "ንቁ ወረፋ #%d • %s",
    viewTicketButton = "ሁኔታውን ይመልከቱ",
    searchStationsPlaceholder = "ማደያ ወይም አካባቢ ይፈልጉ...",
    filterAllFuels = "ሁሉም ነዳጅ",
    fuelAvailableTag = "አለ",
    fuelOutTag = "የለም",
    inQueueFormat = "%d በሰልፍ ላይ",
    estWaitFormat = "~%d ደቂቃ ግምት",
    selectStationButton = "እዚህ ወረፋ ያዝ",
    stationClosedButton = "በአሁኑ ጊዜ ነዳጅ የለም",
    noStationsTitle = "ተዛማጅ ማደያ አልተገኘም",
    noStationsSubtitle = "የነዳጅ ማጣሪያውን ይቀይሩ ወይም ሌላ አካባቢ ይፈልጉ።",
    joinScreenTitle = "ወረፋ ይያዙ",
    backToStationsLabel = "ማደያዎች",
    plateNumberLabel = "የታርጋ ቁጥር",
    plateNumberPlaceholder = "AA-2-B12345",
    plateRequiredError = "እባክዎ የመኪናዎን ታርጋ ቁጥር ያስገቡ።",
    vehicleTypeLabel = "የተሽከርካሪ ዓይነት",
    fuelTypeLabel = "የነዳጅ ዓይነት ይምረጡ",
    phoneOptionalLabel = "ስልክ ቁጥር (አማራጭ)",
    phonePlaceholder = "09XXXXXXXX",
    joinQueueButton = "ወረፋ ያዝ (Join Queue)",
    selectedFuelOutWarning = "ይህ የነዳጅ ዓይነት በዚህ ማደያ በአሁኑ ጊዜ አልቋል።",
    liveTicketHeader = "የቀጥታ ወረፋ ቲኬት",
    yourQueueNumberLabel = "የእርስዎ ተራ ቁጥር",
    carsAheadTitle = "ከፊት ያሉ ተሽከርካሪዎች",
    carsAheadFormat = "%d ከፊትዎ",
    nextInLineLabel = "የሚቀጥለው ተራ የእርስዎ ነው!",
    estWaitTitle = "ግምታዊ ቆይታ",
    justUnderMin = "< 2 ደቂቃ",
    calledAlertTitle = "ተራዎ ደርሷል!",
    calledAlertBody = "እባክዎ አሁኑኑ ወደ ነዳጅ ፓምፕ ይቅረቡ እና ቲኬት #%d ያሳዩ።",
    fuelingProgressTitle = "ነዳጅ እየቀዱ ነው",
    fuelingProgressBody = "ተሽከርካሪዎ በአሁኑ ጊዜ ፓምፕ ላይ ነው።",
    completedTitle = "ነዳጅ መቅዳት ተጠናቋል",
    completedBody = "ፎሊሾን ስለተጠቀሙ እናመሰግናለን! መልካም ጉዞ!",
    cancelledTitle = "ወረፋው ተሰርዟል",
    cancelledBody = "ከሰልፉ ወጥተዋል። በማንኛውም ጊዜ ሌላ ማደያ መምረጥ ይችላሉ።",
    leaveQueueButton = "ወረፋ ለቅቀው ውጣ",
    joinAnotherButton = "አዲስ ወረፋ ያዝ",
    leaveDialogTitle = "ከወረፋው መውጣት ይፈልጋሉ?",
    leaveDialogMessage = "ቲኬት #%d (%s) ተሰርዞ ከሰልፍ ይውጡ?",
    leaveDialogConfirm = "አዎ፣ ውጣ",
    leaveDialogDismiss = "በሰልፍ ልቆይ",
    demoControlsToggle = "የሙከራ መቆጣጠሪያ (Demo Controls)",
    demoControlsSubtitle = "የማደያ አስተባባሪውን ለውጦች በቀጥታ ይሞክሩ።",
    simAdvanceAhead = "ከፊት ያለውን ሰልፍ አሳልፍ (-1)",
    simCallMyTurn = "ሙከራ: ተራዬን ጥራ (Called)",
    simStartFueling = "ሙከራ: መቅዳት ጀምር (Fueling)",
    simComplete = "ሙከራ: ጨርስ (Completed)",
    simCancel = "ሙከራ: ሰርዝ (Cancelled)",
    syncLivePill = "SUPABASE ቀጥታ",
    syncSimPill = "ዝግጁ (አካባቢያዊ + ሲንክ)",
  )

fun stringsFor(language: AppLanguage): AppStrings =
  when (language) {
    AppLanguage.AMHARIC -> AmharicStrings
    AppLanguage.ENGLISH -> EnglishStrings
  }
