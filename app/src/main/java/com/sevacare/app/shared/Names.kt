// Made by tools/android.ts. Change the source there, then run: npm run android:shared
package com.sevacare.app.shared

val ROOM_NAME: Map<String, String> = mapOf(
    "general" to "General ward",
    "twin" to "Twin sharing",
    "private" to "Private room",
    "icu" to "Intensive care",
    "deluxe" to "Deluxe room",
    "nicu" to "Newborn intensive care",
    "maternity" to "Maternity",
    "emergency" to "Emergency",
    "daycare" to "Day care",
)

val ROLE_NAME: Map<String, String> = mapOf(
    "chairman" to "Chairman",
    "board" to "Board member",
    "admin" to "Administrator",
    "doctor" to "Doctor",
    "nurse" to "Nurse",
    "reception" to "Front desk",
    "billing" to "Billing desk",
    "insurance" to "Insurance desk",
    "pharmacy" to "Pharmacy",
    "lab" to "Lab",
    "imaging" to "X-ray and scan",
    "driver" to "Ambulance driver",
    "support" to "Ward support",
    "insurer" to "Insurance company",
)

/** What each kind of staff should know on the first day. */
val STAFF_GUIDE: Map<String, List<String>> = mapOf(
    "doctor" to listOf("Patients shows today’s tokens and your ward patients. Choose one to open the chart.", "Order medicines, blood tests and scans from the chart. An allergy stops the order until you decide.", "Reports has new results, dangerous ones first. If you sign reports, they wait there too.", "When an outpatient is done, choose Finish visit. For a ward patient, choose Fit to go home, and every other desk is told at once.", "My work has your hours and leave. Patients can only book inside your hours."),
    "nurse" to listOf("Patients lists your wards. A red mark means a dose is due.", "Open a patient to add readings, notes and doses. This also works when the internet is down.", "Samples lists the blood and urine to collect in the wards.", "Tasks has calls from patients. Choose “I will do it” so nobody else walks there too."),
    "support" to listOf(),
    "driver" to listOf(),
    "reception" to listOf("Type a name or phone number to find someone, or choose New patient.", "Check in people as they arrive. Their phone then shows their place in the queue.", "For someone who cannot tell you their name, choose Emergency. They get a bed first and a name later.", "Bookings shows the coming days. Move a booking there when a doctor is away.", "Ambulance has emergency requests at the top. Choose the ambulance and the driver, and the family follows it on their phone."),
    "billing" to listOf("Bills that need you are at the top.", "Open a bill to add charges, take a payment or close the final bill.", "Print or save any bill from the button at the top of it."),
    "insurance" to listOf("Claims has three groups: for you to send, with the insurer, and answered.", "Open a claim to see which papers are missing. Ask the family for them with one tap.", "Send the request on the insurer’s site, then record it here. A connected company gets it with one press and answers by itself."),
    "insurer" to listOf("Claims has what the hospital has sent you, the one closest to its time limit on top.", "Open a claim for the bill and the papers. Approve it, ask a question or refuse it, and the hospital and the family see it at once.", "Payments has the approved claims. Pay one or all of them, and the hospital’s claims are marked as paid by themselves. No real money moves."),
    "pharmacy" to listOf("New orders appear here by themselves, the oldest first.", "Choose Given out when you hand over a medicine. The bill and the stock change by themselves.", "Stock shows what to order at the top."),
    "lab" to listOf("New tests appear here by themselves, urgent ones first.", "Choose Sample taken and write the number on the tube. If a sample cannot be used, choose Cannot use it and say why.", "Enter the values. High and low are marked for you, and a dangerous value reaches the doctor at once.", "The report goes to the doctor who signs, then to the patient’s phone. Test ranges has the usual values of your machines."),
    "imaging" to listOf("New scans appear here by themselves, urgent ones first.", "Give each scan a time. The patient’s phone shows it, with how to prepare.", "Choose Start and answer the safety questions. Then add the pictures and choose Send to radiologist."),
    "admin" to listOf("Today shows who is waiting too long, and where.", "Setup has your wards, prices, medicines and staff. Change them at any time.", "Approvals has requests that need a decision. Salaries works out PF, ESI and tax. Spending keeps the other costs."),
    "chairman" to listOf("Today shows beds, waiting times and money as they are right now.", "Approvals has everything above your limit, and the monthly salaries.", "Votes sends a proposal to the board and counts the answers."),
    "board" to listOf("Today and Reports show the hospital in totals. No patient is named.", "Votes has proposals. You see the count after you vote."),
)

/** Small bedside work that can wait for the internet. The server checks this list as well. */
val CAN_WAIT: List<String> = listOf("vitals.add", "note.add", "dose.give", "task.done")
