package com.sevacare.app

import com.sevacare.app.core.*
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.*
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Real work, done by several people at one hospital, against a demo server: BASE=http://localhost:4000. The tests share the server, so each uses its own patients. */
@RunWith(RobolectricTestRunner::class)
class JourneyTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @Before fun server() = assumeTrue("Set BASE to a demo server", BASE.isNotEmpty())

    @Test fun `a stay ends - insurer, family, payment, gate, cleaning`() { val at = People(rule); at.run {
        val arun = enter("Arun"); assertFalse(canPress("Records"))
        val divya = enter("Divya"); sees("Waiting for: Insurance company"); press("Remind them"); sees("Reminder sent")
        val neha = enter("Neha"); pressLike("Suresh Kumar"); sees("Waiting for the company’s answer"); snap("j-claim")
        enter("Farida"); sees("Sample only"); pressLike("Suresh Kumar"); fill("Approved amount", "68000"); fill("Why is it lower?", "Room rent above the policy limit"); snap("j-company"); press("Approve ₹68,000"); sees("Final approval received, ₹68,000")
        show(neha); sees("Final approval received, ₹68,000")
        show(divya); sees("Your turn: pay the bill"); snap("j-turn"); press("Home"); press("Bill"); sees("Confirmed by the insurer"); snap("j-bill"); press("Split with family"); press("Suresh Kumar"); snap("j-split"); press("Send shares"); sees("Your share is")
        for (who in listOf(divya, arun)) { show(who); if (who == arun) { press("Home"); press("Bill") }; sees("Your share is"); pressLike("Pay ₹"); sees("Pay your share"); snap("j-pay"); last(texts().last { it.startsWith("Pay ₹") }); press("Complete practice payment"); sees("Receipt R") }
        show(divya); press("Home"); sees("Ready to go home"); snap("j-gate"); val gate = texts().first { Regex("\\d \\d \\d \\d").matches(it) }.replace(" ", "")
        val nurse = enter("Lakshmi"); pressLike("P02 Suresh Kumar"); press("Patient is leaving"); fill("Gate code", gate); snap("j-leave"); press("Confirm"); sees("Bed sent for cleaning")
        val support = enter("Manju"); sees("Private rooms, P02"); snap("j-tasks"); assertEquals("support", support.first.role); neha.first.pause(); nurse.first.pause()
    } }
    @Test @Config(qualifiers = "en-rIN-w1024dp-h768dp-land-mdpi") fun `a doctor's round on a tablet - allergy stop, medicine, test, finish`() { People(rule).run {
        val doctor = enter("Dr Arjun"); press("Medicine"); pressLike("Metformin"); press("Place order"); sees("Metformin 500 mg"); gone("Units each time"); settle()
        press("Test"); pressLike("Blood sugar"); snap("j-order"); press("Place order"); gone("Place order"); press("Finish visit"); fill("What was found", "Sugar is a little high"); snap("j-finish"); press("Finish"); sees("Visit finished"); press("Prescription"); sees("Print or save as PDF"); press("Close")
        pressLike("T01 Faisal Khan"); sees("Allergic to nsaid"); snap("j-chart"); press("Medicine"); pressLike("Ibuprofen"); press("Place order"); sees("patient is allergic to nsaid"); snap("j-allergy"); press("Close"); doctor.first.pause()
        enter("Ravi"); press("Given out: Metformin 500 mg for Prakash Iyer"); sees("Added to the bill")
        enter("Anita"); press("Sample taken: Blood sugar, fasting for Prakash Iyer"); sees("Write this on the tube"); press("Done"); press("Enter values: Blood sugar, fasting for Prakash Iyer"); fill("Fasting sugar, mg/dL", "142"); sees("High"); press("Send report"); sees("Sent to the doctor")
        enter("Joseph"); pressLike("Prakash Iyer"); press("Take payment"); snap("j-take"); press("Payment received"); sees("Payment recorded")
    } }
    @Test fun `the front desk on a phone - new patient, emergency, a moved booking`() { People(rule).run {
        enter("Kavya"); press("New patient"); fill("Full name", "Test Person"); fill("Mobile number", "9876500001"); snap("j-new-patient"); press("Close")
        press("Emergency"); fill("What happened", "Fell from a ladder"); press("Female"); fill("Age, about", "40"); fill("Bed", "I01"); pressLike("I01"); pressLike("Dr Meera"); snap("j-emergency"); press("Admit now"); sees("Admitted"); sees("Unknown woman"); pressLike("Unknown woman"); sees("admitted without a name"); snap("j-unknown"); press("Close")
        tab("bookings"); press("Move booking for Imtiaz Ali"); settle(); snap("j-move"); press("Close")
    } }
    @Test fun `a nurse keeps working without internet, and it is sent once afterwards`() { People(rule).run {
        val nurse = enter("Lakshmi"); pressLike("G03 Gopal Hegde"); sees("Next doses"); snap("j-nurse"); settle()
        down = true; press("Readings"); fill("Pulse per minute", "83"); snap("j-readings"); press("Save readings"); sees("Not sent yet"); press("Note"); fill("Note", "Slept well, no pain"); press("Save for staff"); sees("No internet"); assertEquals(2, nurse.first.waiting.size); snap("j-offline")
        down = false; until { nurse.first.waiting.isEmpty() }; gone("Not sent yet"); sees("Slept well, no pain"); assertEquals(1, texts().count { it == "Slept well, no pain" })
        pressLike("Your account"); snap("j-account"); press("Larger text"); press("How this works"); snap("j-guide"); press("Got it"); snap("j-large"); pressLike("Your account"); press("Sign out"); sees("Sign in to SevaCare")
    } }
    @Test fun `board work - approve, vote, reports, salaries`() { People(rule).run {
        val admin = enter("Imran"); tab("salaries"); pressLike("Lakshmi Prasad"); fill("Unpaid days", "2"); fill("Add", "1500"); sees("Provident fund (PF)"); settle(); snap("j-salary"); press("Save"); sees("2 days unpaid"); press("Salary rules"); sees("accountant to confirm"); settle(); snap("j-rules"); last("Save"); gone("accountant to confirm"); sees("To pay on top of salaries"); snap("j-salaries"); press("Send to the chairman"); pressLike("Yes, ₹"); sees("Waiting for the chairman")
        val chair = enter("Raghunath"); tab("approvals"); sees("₹1,85,000"); press("Approve ₹1,85,000"); sees("Approved"); snap("j-approvals"); tab("votes"); pressLike("For: Buy"); sees("Vote recorded"); snap("j-votes"); tab("reports"); sees("Money received"); admin.first.pause(); chair.first.pause()
    } }
    @Test fun `insurance - a question, more money, a short payment and the rest`() { People(rule).run {
        val neha = enter("Neha"); sees("Money to collect"); pressLike("Harish Patil"); fill("Amount asked for", "60000"); press("Send claim"); sees("Waiting for the company’s answer")
        val mohit = enter("Mohit"); pressLike("Harish Patil"); press("Ask a question"); fill("Your question", "How large is the stone?"); press("Send question"); sees("Waiting for the hospital to answer")
        show(neha); sees("How large is the stone?"); fill("Reply", "9 mm"); press("Send reply"); gone("The insurer asks")
        show(mohit); sees("The hospital replied"); press("Approve ₹60,000"); sees("First approval given")
        show(neha); press("Treatment costs more"); fill("New total", "70000"); fill("Why it costs more", "A stent is needed"); snap("j-more"); press("Ask for more"); sees("More asked for, ₹70,000")
        val farida = enter("Farida"); tab("payouts"); press("Pay less: Latha Rao"); fill("Amount you allow", "5000"); fill("Why is it lower?", "Nursing charge above the agreed rate"); snap("j-pay-less"); press("Pay ₹4,500"); sees("Paid less than approved"); snap("j-payouts")
        show(neha); tab("claims"); pressLike("Latha Rao"); sees("is still missing"); press("Remind the insurer"); sees("Reminder about the money"); snap("j-short")
        show(farida); press("Pay the rest: Latha Rao"); sees("Paid in the last 30 days"); show(neha); sees("Insurer paid the rest"); farida.first.pause(); mohit.first.pause(); neha.first.pause()
    } }
    @Test fun `blood, theatre and the rota`() { People(rule).run {
        enter("Anita"); tab("blood"); sees("Requests, 1"); press("Give blood to Rukmini Bai"); press("B+"); settle(); snap("j-blood"); press("Close")
        enter("Dr Meera"); tab("theatre"); sees("Kidney stone removal"); snap("j-theatre")
        enter("Imran"); tab("rota"); pressLike("Lakshmi"); press("Night"); snap("j-rota"); press("Save"); sees("Rota saved"); tab("setup"); sees("Your hospital is open"); pressLike("Wards and beds"); settle(); snap("j-wards")
    } }
    @Test fun `signing in - OTP, a wrong password, a new password`() { People(rule).run {
        outside(); snap("j-signin"); pressLike("About Rekha"); sees("Enter as"); snap("j-welcome"); press("Continue to Sign In"); press("Choose a sample login"); snap("j-people"); pressLike("Suresh Kumar"); sees("OTP sent to 90000 00012"); snap("j-otp"); press("Verify & Enter"); sees("Suresh Kumar"); snap("j-in")
        tab("profile"); settle(); press("Set a password"); fill("New password", "Ganga-1968"); snap("j-password"); press("Save password"); sees("Password saved"); press("Sign out")
        press("Password"); fill("Mobile number", "9000000012"); fill("Password", "wrong-one"); press("Verify & Enter"); sees("not right"); fill("Password", "Ganga-1968"); press("Verify & Enter"); sees("Book a doctor")
    } }
    /** Nothing but typing: the tenth digit asks for the OTP, and the sixth digit of the OTP signs in. */
    @Test @org.robolectric.annotation.Config(qualifiers = "en-rIN-w360dp-h780dp-xxhdpi") fun `signing in by typing alone, on a phone that shows things large`() { People(rule).run {
        outside(); snap("j-typed-1"); fill("Mobile number", "900000001"); check(!has("OTP sent to")); fill("Mobile number", "9000000012"); sees("OTP sent to 9000000012"); snap("j-typed-2")
        fill("6-digit OTP sent to 9000000012", "111111"); sees("not right"); fill("6-digit OTP sent to 9000000012", "123456"); sees("Book a doctor"); settle(); snap("j-typed-3")
    } }
    @Test fun `a health record since birth - add, share, open, stop`() { People(rule).run {
        enter("Asha"); app.launch { app.go("care", "life") }; sees("Born"); snap("j-life"); press("Add an old record"); press("Vaccine"); fill("Name", "Typhoid vaccine"); snap("j-add-record"); press("Close")
        press("Bring from a hospital"); press("City Care Hospital"); fill("Code from that hospital", "11111-11111"); snap("j-bring"); press("Bring my record"); sees("5 records added"); snap("j-brought"); press("Got it"); sees("Sent by the hospital")
        press("Share with a hospital"); fill("Which hospital or doctor?", "Dr Rao, City Clinic"); snap("j-share"); press("Get a code"); settle(); snap("j-code")
        val code = texts().first { Regex("[A-Z0-9]{5}-[A-Z0-9]{5}").matches(it) }; press("Got it"); press("Close")
        tab("profile"); settle(); press("Sign out"); pressLike("About Rekha"); press("Open a record with a code"); fill("Code from the patient", code); fill("Your name and hospital", "Dr Rao, City Clinic"); press("Open the record"); sees("Shared by the patient"); snap("j-opened")
    } }
    @Test fun `a blood report - sample, a dangerous value is stopped, the patient reads it`() { People(rule).run {
        enter("Anita"); snap("j-lab"); pressLike("Sample taken: Kidney function"); snap("j-label"); press("Done"); pressLike("In the lab"); pressLike("Enter values: Kidney function"); fill("Creatinine, mg/dL", "1.9"); fill("Potassium, mEq/L", "6.6"); fill("Sodium, mEq/L", "138"); snap("j-values")
        press("Send report"); sees("This is a dangerous value"); snap("j-danger"); press("It is correct, send it now"); sees("Sent to the doctor"); tab("ranges"); pressLike("Complete blood count"); snap("j-ranges"); press("Close")
        enter("Suresh"); tab("care"); snap("j-tests"); press("Open report, Complete blood count"); sees("Haemoglobin"); snap("j-report"); press("Print or save report"); sees("Back to the report"); press("Close")
        pressLike("Open report, Ultrasound"); settle(); snap("j-scan-report"); press("Ultrasound, abdomen, open picture 1"); settle(); snap("j-viewer"); press("Larger"); press("Close picture")
    } }
    @Test fun `an X-ray - time, pictures, the radiologist signs, the doctor reads`() { People(rule).run {
        enter("Salim"); snap("j-scans"); pressLike("Give a time: Chest X-ray"); snap("j-plan"); press("Save the time"); sees("The patient can see it"); pressLike("Start: Chest X-ray for Gopal"); if (canPress("No")) { press("No"); snap("j-safety"); press("Start") }; sees("Send to radiologist"); snap("j-work"); press("Close")
        enter("Dr Kiran"); tab("results"); snap("j-to-sign"); pressLike("Read and sign"); settle(); snap("j-sign"); fill("What the scan shows", "The lungs are clear. The heart is of usual size."); fill("Conclusion", "Normal chest X-ray"); press("Sign the report"); sees("Signed")
        enter("Dr Meera"); tab("results"); snap("j-results"); pressLike("Open report: Chest X-ray for Rukmini"); settle(); snap("j-read"); press("I have read it"); sees("Marked as read")
        enter("Lakshmi"); tab("samples"); snap("j-samples")
    } }
    @Test fun `showing it to a hospital - switch person inside`() { People(rule).run {
        val a = enter("Lakshmi"); val app = a.first; pressLike("Your account"); pressLike("Switch person"); settle(); snap("j-switch"); pressLike("Dr Meera Nair"); sees("You are now Dr Meera Nair"); settle(); snap("j-switched"); assertEquals("doctor", app.role)
        pressLike("Your account"); pressLike("Switch person"); settle(); val before = app.token; rule.mainClock.autoAdvance = false; app.launch { val who = app.call("demo.people").rows().first { it.s("name") == "Raghunath Pai" }; app.swap(who.id, who.s("name")) }; until { app.token != before && app.role == "chairman" && app.ready }; rule.mainClock.autoAdvance = true; settle(); gone("Switch person"); sees("Beds in use")
    } }
    @Test fun `booking a doctor on a phone, and the code a desk scans`() { People(rule).run {
        enter("Asha"); snap("j-home"); pressLike("Book a doctor"); snap("j-book"); pressLike("Dr Vikram"); settle(); snap("j-book-day"); fill("What is the problem? (optional)", "Fever since Monday"); press("Get a token"); sees("Token"); snap("j-booked"); press("See my token")
        press("Show my code"); sees("Show this at any desk"); snap("j-mycode"); press("Close"); tab("profile"); snap("j-profile"); tab("family"); snap("j-family"); tab("help"); snap("j-help")
    } }
    @Test fun `an emergency - ask, send, drive, the team waits, the fare`() { People(rule).run {
        val family = enter("Asha"); pressLike("Emergency help"); sees("Call 108"); snap("j-sos"); press("Chest pain"); settle(); fill("Address and landmark", "12, Lake Road, near the temple"); press("Send the nearest ambulance"); snap("j-sos-sure"); press("Press again to send"); sees("has your request"); snap("j-sos-asked")
        val desk = enter("Kavya"); tab("ambulance"); sees("Waiting to be sent"); snap("j-amb-desk"); pressLike("Choose an ambulance for Asha"); snap("j-amb-send"); press("Send the ambulance"); sees("The driver has the trip")
        val driver = enter("Basava"); sees("12, Lake Road, near the temple"); snap("j-trip"); press("Start the trip"); press("I am with the patient"); press("Tell the hospital how the patient is"); press("Yes"); press("With difficulty"); fill("Oxygen % (optional)", "91"); snap("j-trip-state"); press("Send"); press("Patient is inside, go")
        val nurse = enter("Lakshmi"); tab("ambulance"); sees("breathing with difficulty"); pressLike("Team ready for Asha"); press("Emergency bed 1"); snap("j-amb-ready"); press("Team ready"); sees("Team ready at Emergency bed 1"); snap("j-amb-team")
        show(family); sees("The team is waiting at Emergency bed 1"); snap("j-sos-moving"); show(driver); fill("Km with the patient", "14"); press("We have arrived"); snap("j-trip-done"); show(desk); sees("Finished today, 1"); snap("j-amb-done"); desk.first.pause(); nurse.first.pause()
    } }
    @Test fun `an ambulance for tomorrow, a caller at the desk, and a new vehicle`() { People(rule).run {
        enter("Divya"); pressLike("Book an ambulance"); settle(); snap("j-later"); fillLast("Address and landmark", "52, 9th Main"); press("Book the ambulance"); sees("Request sent"); gone("Book the ambulance"); sees("52, 9th Main"); snap("j-later-booked")
        enter("Kavya"); tab("ambulance"); sees("allergic to penicillin"); press("Book for a caller"); fill("Phone of the caller", "9876512345"); fill("Address and landmark", "Bus stand, platform 4"); press("Accident or bleeding"); snap("j-caller"); press("Add as an emergency"); sees("Name not known, accident or bleeding"); pressLike("Cancel the trip of Name not known"); fill("Reason", "Went by car"); press("Cancel this trip"); gone("Name not known, accident or bleeding")
        enter("Imran"); tab("setup"); pressLike("Ambulances"); settle(); snap("j-fleet"); press("Add an ambulance"); fill("Number on the plate", "KA 05 ZZ 1000"); press("Save"); sees("KA 05 ZZ 1000"); outside(); pressLike("Emergency help"); sees("Call 108"); snap("j-sos-out"); settle(); sees("Hospitals near you")
    } }
    @Test fun `keeping an account safe - other devices, the lock, and no screenshots for staff`() { People(rule).run {
        val first = enter("Joseph"); val second = enter("Joseph"); pressLike("Your account"); snap("j-account"); press("Lock the app"); sees("Set a screen lock on your phone first"); press("Signed-in devices"); sees("This device"); sees("Last used"); snap("j-devices")
        assertTrue("staff screens are not in screenshots", rule.activity.window.attributes.flags and android.view.WindowManager.LayoutParams.FLAG_SECURE != 0)
        press("Sign out all other devices"); sees("Signed out"); show(first); until { app.me == null }; show(second); assertNotNull(app.me)
        org.robolectric.Shadows.shadowOf(rule.activity.getSystemService(android.app.KeyguardManager::class.java)).setIsDeviceSecure(true)
        rule.runOnUiThread { app.changeLock(true); app.away(1_000); app.here(30_000) }; assertFalse(app.locked); rule.runOnUiThread { app.away(1_000); app.here(100_000) }; sees("SevaCare is locked"); snap("j-locked"); assertFalse(has("Joseph")); rule.runOnUiThread { app.unlock() }; gone("SevaCare is locked")
        pressLike("Your account"); press("Sign out"); until { app.me == null }; assertFalse("the lock goes with the person", app.lockOn); enter("Divya"); settle(); assertEquals(0, rule.activity.window.attributes.flags and android.view.WindowManager.LayoutParams.FLAG_SECURE)
    } }
}
