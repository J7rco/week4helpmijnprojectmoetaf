// Contacten van een patiënt: ophalen, toevoegen, wijzigen en verwijderen
// Praat met ContactController.java (/contact/...)

// Codelijsten uit de zib Contact v7.0 (https://www.zibs.nl/wiki/Contact-v7.0(2024NL))
// In de database komt de code, op het scherm de naam. Verouderde (DEPRECATED) codes zijn weggelaten.
const CONTACT_CODELIJSTEN = {
    inputContactType: {
        "225390008": "Triage",
        "105251000146109": "1e poliklinisch consult",
        "93881000146109": "Poliklinisch vervolgconsult",
        "180191000146100": "Poliklinisch intercollegiaal consult",
        "86181006": "Klinische contact",
        "24882007": "Klinisch intercollegiaal consult",
        "180211000146101": "Meekijkconsult",
        "182770003": "Preoperatieve screening",
        "439708006": "Huisbezoek",
        "4525004": "SEH bezoek",
        "715537001": "Ambulance contact",
        "715540001": "Traumaheli contact",
        "180221000146106": "Praktijkbezoek",
        "OTH": "Anders"
    },
    inputContactVorm: {
        "180231000146108": "Fysiek",
        "185316007": "Op afstand",
        "185317003": "Telefonisch",
        "719410009": "Video",
        "448337001": "Digitaal tekstueel",
        "OTH": "Anders"
    },
    inputAanleiding: {
        "185349003": "Controle",
        "185387006": "Intake",
        "20135006": "Screening",
        "409063005": "Adviesgesprek",
        "77406008": "Second opinion",
        "223487003": "Bespreken beleid",
        "185346005": "Verandering klachten",
        "281036007": "Follow-up",
        "409073007": "Voorlichting/Instructie",
        "110465008": "Wetenschappelijk onderzoek",
        "410140003": "Nagesprek",
        "180201000146103": "Acuut probleem",
        "225351009": "Verzorging/verpleging",
        "180311000146105": "Waken",
        "370851004": "Bespreken uitslagen/metingen",
        "OTH": "Anders"
    }
}

let geselecteerdContactID = null   // welk contact staat in het formulier (null = nieuw)


// Het patiëntnummer staat in de URL: contact.html?patientID=1
function getContactPatientID() {
    return getParamFromURL("patientID")
}


// Wordt aangeroepen als de pagina geladen is (onload in contact.html)
function laadContactPagina() {
    const patientID = getContactPatientID()
    if (!patientID) {
        displayAlert("contact_alert", "Geen patiëntnummer gevonden. Open deze pagina via de patiënt.", "danger")
        return
    }

    // knop "Terug naar patiënt" naar de juiste patiënt laten gaan
    document.getElementById("terugNaarPatient").href = "/html/patient.html?patientID=" + encodeURIComponent(patientID)

    vulContactKeuzelijsten()
    laadZorgverleners()
    laadContacten()
    nieuwContact()
}


// Vult de keuzelijst met zorgverleners (voor zorgverlener_persoon_id)
function laadZorgverleners() {
    $.getJSON("/zorgverlener/all", function (result) {
        const zorgverleners = Object.values(result)[0] || []
        const select = document.getElementById("inputZorgverlener")

        select.innerHTML = ""
        select.add(new Option("Kies een zorgverlener", ""))
        select.options[0].disabled = true
        select.options[0].selected = true

        zorgverleners.forEach(function (z) {
            select.add(new Option(zorgverlenerNaam(z), z.persoon_id))
        })
    }).fail(function () {
        displayAlert("contact_alert", "Zorgverleners konden niet worden geladen", "danger")
    })
}


// Maakt een leesbare naam van een zorgverlener
function zorgverlenerNaam(z) {
    const persoon = z.public_persoon || z      // naam staat in public_persoon, of direct in het object
    const naam = [persoon.roepnaam || persoon.voornamen, persoon.voorvoegsels, persoon.achternaam]
        .filter(Boolean)
        .join(" ")
    if (naam === "") {
        return "Zorgverlener " + z.persoon_id
    }
    return naam
}


// Haalt alle contacten van de patiënt op en zet ze in de lijst
function laadContacten() {
    $.getJSON("/contact/patient/" + encodeURIComponent(getContactPatientID()), function (result) {
        const contacten = Object.values(result)[0] || []
        toonContacten(contacten)
    }).fail(function () {
        displayAlert("contact_alert", "Contacten konden niet worden geladen", "danger")
    })
}


// Zet alle contacten in de lijst
function toonContacten(contacten) {
    const lijst = document.getElementById("patientContact")
    lijst.innerHTML = ""

    if (contacten.length === 0) {
        lijst.innerHTML = "<li class='list-group-item text-muted'>Nog geen contacten</li>"
        return
    }

    // nieuwste bovenaan
    contacten.sort(function (a, b) {
        return String(b.datum_tijd).localeCompare(String(a.datum_tijd))
    })

    contacten.forEach(function (c) {
        const li = document.createElement("li")
        li.className = "list-group-item d-flex justify-content-between align-items-center"

        const tekst = document.createElement("div")
        const titel = document.createElement("b")
        titel.textContent = datumTijdNL(c.datum_tijd) + " · " + contactCodeNaarTekst("inputContactType", c.contact_type) + " · " + contactCodeNaarTekst("inputContactVorm", c.contact_vorm)
        const uitleg = document.createElement("div")
        uitleg.className = "small text-muted"
        uitleg.textContent = contactCodeNaarTekst("inputAanleiding", c.aanleiding_contact)
        tekst.append(titel, uitleg)

        const bewerkKnop = document.createElement("button")
        bewerkKnop.type = "button"
        bewerkKnop.className = "btn btn-sm"
        bewerkKnop.textContent = "Bewerken"
        bewerkKnop.addEventListener("click", function () {
            bewerkContact(c)
        })

        const verwijderKnop = document.createElement("button")
        verwijderKnop.type = "button"
        verwijderKnop.className = "btn btn-danger btn-sm ms-1"
        verwijderKnop.textContent = "Verwijderen"
        verwijderKnop.addEventListener("click", function () {
            verwijderContact(c.contact_id)
        })

        const knoppen = document.createElement("div")
        knoppen.append(bewerkKnop, verwijderKnop)

        li.append(tekst, knoppen)
        lijst.append(li)
    })
}


// Leest het formulier uit. Hier gaan patiënt-ID en zorgverlener-ID mee naar de database.
function leesContactFormulier() {
    return {
        datum_tijd: replaceEmptyStrWithNull(document.getElementById("inputDatumTijd").value),
        contact_type: replaceEmptyStrWithNull(document.getElementById("inputContactType").value),
        contact_vorm: replaceEmptyStrWithNull(document.getElementById("inputContactVorm").value),
        aanleiding_contact: replaceEmptyStrWithNull(document.getElementById("inputAanleiding").value),
        toelichting_reden_contact: replaceEmptyStrWithNull(document.getElementById("inputToelichtingReden").value),
        soep_verslag: replaceEmptyStrWithNull(document.getElementById("inputSoep").value),
        patient_persoon_id: parseInt(getContactPatientID()),                                        // uit de URL
        zorgverlener_persoon_id: parseInt(document.getElementById("inputZorgverlener").value) || null // uit de keuzelijst
    }
}


// Knop "Contact opslaan": nieuw toevoegen of bestaand wijzigen
function contactOpslaan() {
    const contact = leesContactFormulier()

    if (!contact.datum_tijd) {
        displayAlert("contact_alert", "Vul een datum en tijd in", "warning")
        return
    }
    if (!contact.zorgverlener_persoon_id) {
        displayAlert("contact_alert", "Kies een zorgverlener", "warning")
        return
    }

    let url = "/contact/insert"
    if (geselecteerdContactID !== null) {
        url = "/contact/update"
        contact.contact_id = geselecteerdContactID
    }

    $.ajax({
        url: url,
        type: "POST",
        contentType: "application/json",
        dataType: "json",
        data: JSON.stringify(contact)
    }).done(function () {
        displayAlert("contact_alert", "Contact opgeslagen!", "success")
        nieuwContact()
        laadContacten()
    }).fail(function () {
        displayAlert("contact_alert", "Contact kon niet worden opgeslagen", "danger")
    })
}


// Knop "Verwijderen" bij een contact
function verwijderContact(contactID) {
    if (!confirm("Weet je zeker dat je dit contact wilt verwijderen?")) return

    $.ajax({
        url: "/contact/delete/" + encodeURIComponent(contactID),
        type: "DELETE"
    }).done(function () {
        displayAlert("contact_alert", "Contact verwijderd", "success")
        if (geselecteerdContactID === contactID) nieuwContact()
        laadContacten()
    }).fail(function () {
        displayAlert("contact_alert", "Contact kon niet worden verwijderd", "danger")
    })
}


// Knop "Bewerken": zet het contact in het formulier
function bewerkContact(c) {
    geselecteerdContactID = c.contact_id

    // datetime-local verwacht "2026-12-15T10:30", de database geeft "2026-12-15T10:30:00"
    document.getElementById("inputDatumTijd").value = c.datum_tijd ? String(c.datum_tijd).substring(0, 16) : ""
    document.getElementById("inputContactType").value = c.contact_type ? String(c.contact_type).trim() : ""
    document.getElementById("inputContactVorm").value = c.contact_vorm ? String(c.contact_vorm).trim() : ""
    document.getElementById("inputAanleiding").value = c.aanleiding_contact ? String(c.aanleiding_contact).trim() : ""
    document.getElementById("inputToelichtingReden").value = c.toelichting_reden_contact || ""
    document.getElementById("inputSoep").value = c.soep_verslag || ""
    document.getElementById("inputZorgverlener").value = c.zorgverlener_persoon_id || ""

    document.getElementById("contactModus").textContent = "Je bewerkt het contact van " + datumTijdNL(c.datum_tijd)
}


// Knop "Nieuw contact": maakt het formulier leeg
function nieuwContact() {
    geselecteerdContactID = null

    document.getElementById("inputDatumTijd").value = ""
    document.getElementById("inputContactType").value = ""
    document.getElementById("inputContactVorm").value = ""
    document.getElementById("inputAanleiding").value = ""
    document.getElementById("inputToelichtingReden").value = ""
    document.getElementById("inputSoep").value = ""
    document.getElementById("inputZorgverlener").value = ""

    document.getElementById("contactModus").textContent = "Nieuw contact"
}


// 2026-12-15T10:30:00 -> 15-12-2026 10:30
function datumTijdNL(datumTijd) {
    if (!datumTijd) return ""
    return new Date(datumTijd).toLocaleString("nl-NL", { dateStyle: "short", timeStyle: "short" })
}


// Vult de drie keuzelijsten met de codes uit CONTACT_CODELIJSTEN
function vulContactKeuzelijsten() {
    for (const [id, opties] of Object.entries(CONTACT_CODELIJSTEN)) {
        const select = document.getElementById(id)
        select.innerHTML = ""
        select.add(new Option(select.dataset.placeholder || "Maak een keuze", ""))
        select.options[0].disabled = true
        select.options[0].selected = true
        for (const [code, naam] of Object.entries(opties)) {
            select.add(new Option(naam, code))
        }
    }
}


// Code uit de database (bijv. "185317003") -> naam (bijv. "Telefonisch")
function contactCodeNaarTekst(lijstID, code) {
    if (!code) return ""
    const schoneCode = String(code).trim()
    const lijst = CONTACT_CODELIJSTEN[lijstID]
    if (lijst[schoneCode]) {
        return lijst[schoneCode]
    }
    return schoneCode     // onbekende of oude code: laat de code zelf zien
}
