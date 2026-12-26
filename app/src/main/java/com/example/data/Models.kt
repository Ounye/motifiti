package com.example.data

import androidx.compose.runtime.Immutable

object MotifitiConstants {
    const val HOME_URL = "https://www.motifiti.co.ke"
    const val DISPLAY_DOMAIN = "motifiti.co.ke"
    const val MAX_HISTORY_ITEMS = 20

    val ALLOWED_HOSTS = setOf(
        "motifiti.co.ke",
        "www.motifiti.co.ke",
        "motiifiti.co.ke",
        "www.motiifiti.co.ke",
    )

    fun isAllowedInternalHost(host: String?): Boolean {
        if (host.isNullOrBlank()) return false
        val normalized = host.lowercase()
        return ALLOWED_HOSTS.any { normalized == it || normalized.endsWith(".$it") }
    }

    fun defaultChecklist(): List<ChecklistItem> = listOf(
        ChecklistItem("doc_logbook", "Documents", "Verify original logbook matches seller ID", false),
        ChecklistItem("doc_ntsa", "Documents", "Confirm vehicle details via NTSA records", false),
        ChecklistItem("doc_chassis", "Documents", "Match chassis & engine numbers to logbook", false),
        ChecklistItem("doc_service", "Documents", "Review service history & auction sheet (imports)", false),
        ChecklistItem("doc_duty", "Documents", "Check KRA import duty & clearance paperwork", false),
        ChecklistItem("ext_paint", "Exterior", "Inspect panels in daylight for repaint/body filler", false),
        ChecklistItem("ext_tyres", "Exterior", "Check tyre tread depth, spare wheel & jack", false),
        ChecklistItem("ext_glass", "Exterior", "Check windshield, mirrors & all lights", false),
        ChecklistItem("mech_engine", "Mechanical", "Listen for knocking on cold start & check smoke", false),
        ChecklistItem("mech_fluids", "Mechanical", "Inspect oil, coolant, brake & transmission fluids", false),
        ChecklistItem("mech_drive", "Mechanical", "Test drive: brakes, steering alignment & gears", false),
        ChecklistItem("mech_obd", "Mechanical", "Run diagnostic OBD scan with trusted mechanic", false),
        ChecklistItem("int_ac", "Interior", "Test air conditioning, infotainment & windows", false),
        ChecklistItem("int_odometer", "Interior", "Cross-check wear vs. stated odometer mileage", false),
    )
}

enum class MotifitiTab {
    EXPLORE,
    SAVED,
    CHECKLIST,
    MORE,
}

@Immutable
data class SavedListing(
    val id: String,
    val title: String,
    val url: String,
    val savedAtMillis: Long,
)

@Immutable
data class VisitedPage(
    val url: String,
    val title: String,
    val visitedAtMillis: Long,
)

@Immutable
data class ChecklistItem(
    val id: String,
    val category: String,
    val label: String,
    val isChecked: Boolean,
    val isCustom: Boolean = false,
)
