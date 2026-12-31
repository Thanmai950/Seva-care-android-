package com.sevacare.app.core

data class Hat(val key: String, val type: String, val role: String?, val name: String, val patientId: String?, val relation: String?, val canMedical: Boolean, val canPay: Boolean, val signs: Boolean = false, /** The insurance company this person works for, in the sample. */ val company: String? = null) {
    constructor(r: Row) : this(r.s("key"), r.s("type"), r["role"], r.s("name"), r["patientId"], r["relation"], r.yes("canMedical"), r.yes("canPay"), r.texts("signs").isNotEmpty(), r["company"])
    val isStaff get() = type == "staff"
}
data class Tab(val key: String, val label: String, val icon: String, val group: String)
val GROUPS = listOf("Hospital", "Money", "People", "You")

/** Words that patients and ward support see are translated. The desks are in English. */
private val TABS = listOf(
    Tab("home", "t:home", "home", "You"), Tab("book", "t:bookVisit", "calendar", "You"), Tab("emergency", "t:ambulance", "ambulance", "You"), Tab("profile", "t:profile", "user", "You"), Tab("bill", "t:bill", "bill", "You"), Tab("care", "t:records", "file", "You"), Tab("help", "t:help", "question", "You"), Tab("family", "t:family", "family", "You"),
    Tab("tasks", "t:tasks", "tasks", "Hospital"), Tab("ambulance", "Ambulance", "ambulance", "Hospital"), Tab("trips", "t:trips", "ambulance", "Hospital"), Tab("work", "t:myWork", "work", "You"), Tab("patients", "Patients", "family", "Hospital"), Tab("beds", "Beds", "bed", "Hospital"), Tab("theatre", "Theatre", "theatre", "Hospital"),
    Tab("desk", "Front desk", "staff", "Hospital"), Tab("bookings", "Bookings", "calendar", "Hospital"), Tab("bills", "Bills", "bill", "Money"), Tab("claims", "Claims", "shield", "Money"), Tab("insurers", "Insurers", "staff", "Money"), Tab("company", "Claims", "shield", "Money"), Tab("payouts", "Payments", "wallet", "Money"),
    Tab("results", "Reports", "file", "Hospital"), Tab("samples", "Samples", "lab", "Hospital"), Tab("ranges", "Test ranges", "setup", "Hospital"),
    Tab("orders", "Medicines", "pill", "Hospital"), Tab("stock", "Stock", "box", "Hospital"), Tab("blood", "Blood bank", "blood", "Hospital"), Tab("today", "Today", "home", "Hospital"), Tab("reports", "Reports", "chart", "Hospital"), Tab("votes", "Votes", "vote", "Hospital"),
    Tab("approvals", "Approvals", "check", "Money"), Tab("salaries", "Salaries", "wallet", "Money"), Tab("spending", "Spending", "price", "Money"), Tab("staff", "Staff", "staff", "People"), Tab("rota", "Rota", "clock", "People"), Tab("activity", "Activity", "log", "People"), Tab("setup", "Setup", "setup", "Hospital"),
).associateBy { it.key }

private val ROLE = mapOf(
    "doctor" to "patients results theatre tasks ambulance work", "nurse" to "patients samples tasks beds ambulance theatre rota work", "support" to "tasks beds work", "driver" to "trips work",
    "reception" to "desk ambulance bookings beds bills tasks work", "billing" to "bills tasks work", "insurance" to "claims insurers tasks work", "insurer" to "company payouts",
    "pharmacy" to "orders stock tasks work", "lab" to "orders blood ranges tasks work", "imaging" to "orders tasks work", "board" to "today reports votes",
    "chairman" to "today approvals reports votes staff salaries spending rota activity",
    "admin" to "today setup staff approvals salaries spending reports rota theatre beds ranges activity work",
).mapValues { it.value.split(" ") }
private val NEEDS = mapOf("results" to "lab", "samples" to "lab", "ranges" to "lab", "blood" to "blood", "beds" to "wards", "theatre" to "theatre", "ambulance" to "ambulance")

fun keysFor(hat: Hat?, info: Row?): List<String> {
    if (hat == null) return emptyList()
    val self = hat.type == "patient"
    if (!hat.isStaff) return listOfNotNull("home", "book", "emergency", "care".takeIf { self || hat.canMedical }, "bill".takeIf { self || hat.canPay }, "help", "family", "profile")
    val parts = info?.texts("parts"); val mine = (ROLE[hat.role] ?: emptyList()).filter { k -> NEEDS[k]?.let { parts == null || it in parts } ?: true }
    // A hospital that is not set up yet starts at Setup.
    // A radiologist or pathologist starts at the reports to sign.
    if (hat.signs && "results" in mine) return listOf("results") + mine.filter { it != "results" }
    return if (hat.role == "admin" && info != null && !info.yes("ready")) listOf("setup") + mine.filter { it != "setup" } else mine
}
/** Each person gets a short menu made for their job, never the whole hospital. */
fun tabsFor(hat: Hat?, info: Row?, t: (String) -> String): List<Tab> = keysFor(hat, info).map { k ->
    val x = TABS.getValue(k)
    when {
        k == "orders" && hat?.role == "lab" -> x.copy(label = "Tests", icon = "lab")
        k == "orders" && hat?.role == "imaging" -> x.copy(label = "Scans", icon = "scan")
        k == "staff" && hat?.role == "chairman" -> x.copy(label = "People")
        x.label.startsWith("t:") -> x.copy(label = t(x.label.drop(2)))
        else -> x
    }
}
/** The few that fit along the bottom of a phone. A family reaches the others from Home and Profile, staff from More. */
fun barOf(tabs: List<Tab>, hat: Hat?, t: (String) -> String): List<Tab> {
    if (hat?.isStaff == true) return if (tabs.size > 5) tabs.take(4) else tabs
    fun has(k: String) = tabs.find { it.key == k }
    return listOfNotNull(has("home"), has("book")?.copy(label = t("book")), has("care") ?: has("bill"), has("profile"))
}
