package com.sevacare.app.core

data class Hat(val key: String, val type: String, val role: String?, val name: String, val patientId: String?, val relation: String?, val canMedical: Boolean, val canPay: Boolean) {
    constructor(r: Row) : this(r.s("key"), r.s("type"), r["role"], r.s("name"), r["patientId"], r["relation"], r.yes("canMedical"), r.yes("canPay"))
    val isStaff get() = type == "staff"
}
data class Tab(val key: String, val label: String, val icon: String, val group: String)
val GROUPS = listOf("Hospital", "Money", "People", "You")

/** Words that patients and ward support see are translated. The desks are in English. */
private val TABS = listOf(
    Tab("home", "t:home", "home", "You"), Tab("bill", "t:bill", "bill", "You"), Tab("care", "t:care", "care", "You"), Tab("help", "t:help", "help", "You"), Tab("family", "t:family", "family", "You"),
    Tab("tasks", "t:tasks", "tasks", "Hospital"), Tab("work", "t:myWork", "calendar", "You"), Tab("patients", "Patients", "doctor", "Hospital"), Tab("beds", "Beds", "bed", "Hospital"), Tab("theatre", "Theatre", "theatre", "Hospital"),
    Tab("desk", "Front desk", "staff", "Hospital"), Tab("bookings", "Bookings", "calendar", "Hospital"), Tab("bills", "Bills", "bill", "Money"), Tab("claims", "Claims", "shield", "Money"), Tab("insurers", "Insurers", "staff", "Money"),
    Tab("orders", "Medicines", "pill", "Hospital"), Tab("stock", "Stock", "box", "Hospital"), Tab("blood", "Blood bank", "blood", "Hospital"), Tab("today", "Today", "chart", "Hospital"), Tab("reports", "Reports", "price", "Hospital"), Tab("votes", "Votes", "vote", "Hospital"),
    Tab("approvals", "Approvals", "check", "Money"), Tab("salaries", "Salaries", "wallet", "Money"), Tab("spending", "Spending", "bill", "Money"), Tab("staff", "Staff", "staff", "People"), Tab("rota", "Rota", "clock", "People"), Tab("activity", "Activity", "log", "People"), Tab("setup", "Setup", "setup", "Hospital"),
).associateBy { it.key }

private val ROLE = mapOf(
    "doctor" to "patients theatre tasks work", "nurse" to "patients tasks beds theatre rota work", "support" to "tasks beds work",
    "reception" to "desk bookings beds bills tasks work", "billing" to "bills tasks work", "insurance" to "claims insurers tasks work",
    "pharmacy" to "orders stock tasks work", "lab" to "orders blood tasks work", "board" to "today reports votes",
    "chairman" to "today approvals reports votes staff salaries spending rota activity",
    "admin" to "today setup staff approvals salaries spending reports rota theatre beds activity work",
).mapValues { it.value.split(" ") }
private val NEEDS = mapOf("blood" to "blood", "beds" to "wards", "theatre" to "theatre")

fun keysFor(hat: Hat?, info: Row?): List<String> {
    if (hat == null) return emptyList()
    val self = hat.type == "patient"
    if (!hat.isStaff) return listOfNotNull("home", "bill".takeIf { self || hat.canPay }, "care".takeIf { self || hat.canMedical }, "help", "family")
    val parts = info?.texts("parts"); val mine = (ROLE[hat.role] ?: emptyList()).filter { k -> NEEDS[k]?.let { parts == null || it in parts } ?: true }
    // A hospital that is not set up yet starts at Setup.
    return if (hat.role == "admin" && info != null && !info.yes("ready")) listOf("setup") + mine.filter { it != "setup" } else mine
}
/** Each person gets a short menu made for their job, never the whole hospital. */
fun tabsFor(hat: Hat?, info: Row?, t: (String) -> String): List<Tab> = keysFor(hat, info).map { k ->
    val x = TABS.getValue(k)
    when {
        k == "orders" && hat?.role == "lab" -> x.copy(label = "Tests", icon = "lab")
        k == "staff" && hat?.role == "chairman" -> x.copy(label = "People")
        x.label.startsWith("t:") -> x.copy(label = t(x.label.drop(2)))
        else -> x
    }
}
